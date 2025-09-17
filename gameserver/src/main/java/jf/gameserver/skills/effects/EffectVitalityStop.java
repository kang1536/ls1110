package jf.gameserver.skills.effects;

import jf.gameserver.model.Effect;
import jf.gameserver.model.Player;
import jf.gameserver.stats.Env;

/**
 * @author Anonymous 
 * @date 23:22:30 14 мая 2017 г.
 */

public final class EffectVitalityStop extends Effect
{
	public EffectVitalityStop(Env env, EffectTemplate template)
	{
		super(env, template);
	}

	@Override
	public void onStart()
	{
		super.onStart();
		Player player = _effected.getPlayer();
		player.VitalityStop(true);
	}

	@Override
	public void onExit()
	{
		super.onExit();
		Player player = _effected.getPlayer();
		player.VitalityStop(false);
	}

	@Override
	public boolean onActionTime()
	{
		return false;
	}
}
