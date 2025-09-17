package jf.gameserver.skills.effects;

import java.util.List;
import java.util.concurrent.ScheduledFuture;

import jf.commons.threading.RunnableImpl;
import jf.commons.util.Rnd;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Effect;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.skills.EffectType;
import jf.gameserver.stats.Env;
import jf.gameserver.tables.SkillTable;

/**
 * @author Mobius
 * @version $Revision: 1.0 $
 */
public class EffectGiantForceAura extends Effect
{
	private final int forceSkillId;
	private final int auraSkillId;
	private ScheduledFuture<?> startEffectTask;
	
	private static final int SIGEL_SKILL_ID = 1928;
	private static final int TYR_SKILL_ID = 1930;
	private static final int ODAL_SKILL_ID = 1932;
	private static final int AEORE_SKILL_ID = 1934;
	private static final int FEO_SKILL_ID = 1936;
	private static final int WYNN_SKILL_ID = 1938;
	private static final int ALGIZA_SKILL_ID = 1940;	
	private static final int SOLIDARITY_SKILL_ID = 1953;	
	
	public EffectGiantForceAura(Env env, EffectTemplate template)
	{
		super(env, template);
		forceSkillId = template.getParam().getInteger("forceSkillId", -1);
		auraSkillId = template.getParam().getInteger("auraSkillId", -1);
	}
	
	@Override
	public void onStart()
	{
		super.onStart();
		if (forceSkillId > 0)
		{
			startEffectTask = ThreadPoolManager.getInstance().schedule(new RunnableImpl()
			{
				@Override
				public void runImpl()
				{
					updateAura();
				}
			}, 500 + Rnd.get(4000));
		}
       checkSolidarity();		
	}
	
	/**
	 * Method onExit.
	 */
	@Override
	public void onExit()
	{
		super.onExit();
		if (startEffectTask != null)
		{
			startEffectTask.cancel(false);
		}
		checkSolidarity();
	}
	
	/**
	 * Method updateAura.
	 */
	void updateAura()
	{
		Creature effector = getEffector();
		Skill forceSkill = SkillTable.getInstance().getInfo(forceSkillId, 1);
		Skill auraSkill = getSkill();
		if ((effector == null) || (forceSkill == null) || (auraSkill == null))
		{
			return;
		}
		List<Creature> targets = forceSkill.getTargets(effector, effector, false);
		for (Creature target : targets)
		{
			if (target.getEffectList().getEffectsBySkillId(forceSkillId) == null)
			{
				forceSkill.getEffects(effector, target, false, false);
			}
		}
	}
	
	public void checkSolidarity()
	{
		int skillId = getSkill().getId();
		int solidarityLevel = 0;
		int i = 0; 
		
	    for(Effect effect : getEffected().getEffectList().getAllEffects())
	    {
			if(effect.getEffectType() != EffectType.GiantForceAura)
				continue;

			int effectSkillId = effect.getSkill().getId();
			if(effectSkillId == SIGEL_SKILL_ID || effectSkillId == TYR_SKILL_ID || effectSkillId == ODAL_SKILL_ID || effectSkillId == AEORE_SKILL_ID || effectSkillId == FEO_SKILL_ID || effectSkillId == WYNN_SKILL_ID || effectSkillId == ALGIZA_SKILL_ID)
				i++;
	     }
		
	    getEffected().getEffectList().stopEffect(SOLIDARITY_SKILL_ID); //first we stop it then compute the new one
		
	    if(i >= 0 && i <= 3)
	    {
	    	solidarityLevel = 0; //nothing
	    	return;
	    }	
    	else if(i == 4)
	    	solidarityLevel = 1;
    	else if(i == 5)
	    	solidarityLevel = 2;			
	    else if(i == 6)
	    	solidarityLevel = 3;
	    else if(i >= 7)
	    	solidarityLevel = 4;	
	 	
	    Skill PartySolidarity = SkillTable.getInstance().getInfo(SOLIDARITY_SKILL_ID, solidarityLevel);
	    PartySolidarity.getEffects(getEffected(), getEffected(), false, false);			
	}	
	
	/**
	 * Method onActionTime.
	 * @return boolean
	 */
	@Override
	public boolean onActionTime()
	{
		if (getEffected().isDead())
		{
			return false;
		}
		if (forceSkillId > 0)
		{
			updateAura();
		}
		else if (auraSkillId > 0)
		{
			Creature effector = getEffector();
			if ((effector == null) || (effector.getEffectList().getEffectsBySkillId(auraSkillId) == null))
			{
				return false;
			}
		}
		
		if (getEffected() instanceof Player)
		{
			if (!getEffected().getPlayer().isInParty() && getEffected() != getEffector())
			{
				return false;
			}
			else if (getEffected().getPlayer().getParty() != getEffector().getPlayer().getParty())
			{
				return false;
			}
		}
		
		return true;
	}
}
