package jf.gameserver.skills.effects;

import jf.gameserver.model.Effect;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.SystemMessage2;
import jf.gameserver.stats.Env;
import jf.gameserver.stats.Stats;

/**
 * @author Anonymous 
 * @date 23:52:16 14 мая 2017 г.
 */

public class EffectSummonHealPercent extends Effect
{
	private final boolean _ignoreHpEff;

	public EffectSummonHealPercent(Env env, EffectTemplate template)
	{
		super(env, template);
		_ignoreHpEff = template.getParam().getBool("ignoreHpEff", true);
	}
	
	@Override
	public void onStart()
	{
		super.onStart();

		if(_effected.isHealBlocked())
			return;

		double hp = calc() * _effected.getMaxHp() / 100.;
		double newHp = hp * (!_ignoreHpEff ? _effected.calcStat(Stats.HEAL_EFFECTIVNESS, 100., _effector, getSkill()) : 100.) / 100.;
		double addToHp = Math.max(0, Math.min(newHp, _effected.calcStat(Stats.HP_LIMIT, null, null) * _effected.getMaxHp() / 100. - _effected.getCurrentHp()));

		_effected.sendPacket(new SystemMessage2(SystemMsg.S1_HP_HAS_BEEN_RESTORED).addInteger(Math.round(addToHp)));

		if(addToHp > 0)
			_effected.setCurrentHp(addToHp + _effected.getCurrentHp(), false);
	}
	
	@Override
	public boolean onActionTime()
	{
		return false;
	}
}
