package jf.gameserver.skills.effects;

import jf.gameserver.model.Effect;
import jf.gameserver.stats.Env;
import jf.gameserver.stats.Stats;
import jf.gameserver.stats.funcs.Func;
import jf.gameserver.stats.funcs.FuncTemplate;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.s2c.AbnormalStatusUpdate;
import jf.gameserver.network.l2.s2c.PartySpelled;

/**
 * @author G1ta0 rework Iqman 18.1.12
 */
public class EffectServitorShare extends Effect
{
	public class FuncShare extends Func
	{
		public FuncShare(Stats stat, int order, Object owner, double value)
		{
			super(stat, order, owner, value);
		}

		@Override
		public void calc(Env env)
		{
			double maxHp = 0;
			double maxMp = 0;
			double pAtkSpd = 0;
			double magicSpd = 0;
			if(stat == Stats.MAX_HP)
			{
				maxHp = env.character.getPlayer().getMaxHp()*0.2;
				env.value += maxHp;
			}	
			else if(stat == Stats.MAX_MP)
			{
				maxMp = env.character.getPlayer().getMaxMp()*0.2;
				env.value += maxMp;
			}
			else if(stat == Stats.POWER_ATTACK_SPEED)
			{
				pAtkSpd = env.character.getPlayer().getPAtkSpd()*0.1;
				env.value += pAtkSpd;
			}	
			else if(stat == Stats.MAGIC_ATTACK_SPEED)
			{
				magicSpd = env.character.getPlayer().getMAtkSpd()*0.03;
				env.value += magicSpd;
			}
			else	
				env.value += env.character.getPlayer().calcStat(stat, stat.getInit()) * value;
		}
	}

	public EffectServitorShare(Env env, EffectTemplate template)
	{
		super(env, template);
	}

	@Override
	public Func[] getStatFuncs()
	{
		FuncTemplate[] funcTemplates = getTemplate().getAttachedFuncs();
		Func[] funcs = new Func[funcTemplates.length];
		for(int i = 0; i < funcs.length; i++)
		{
			funcs[i] = new FuncShare(funcTemplates[i]._stat, funcTemplates[i]._order, this, funcTemplates[i]._value);
		}
		return funcs;
	}

	@Override
	protected boolean onActionTime()
	{
		if(_effected.isDead())
			return false;
		if(_effected == null)
			return false;
		return true;
	}

	@Override
	public void onStart()
	{
		super.onStart();
		
		final Player player = (Player)getEffector();
		
		player.getEffectList().addEffect(this);
		player.updateEffectIcons();
	}		
	
	@Override
	public void onExit()
	{
		super.onExit();
		
		final Player player = (Player)getEffector();
		
		player.getEffectList().stopEffect(1557);
		player.updateEffectIcons();	
	}		
}