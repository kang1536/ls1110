package jf.gameserver.skills.effects;

import jf.gameserver.model.Effect;
import jf.gameserver.model.Player;
import jf.gameserver.stats.Env;

/**
 * @author PaInKiLlEr
 */
public class EffectDummy extends Effect
{
	public EffectDummy(Env env, EffectTemplate template)
	{
		super(env, template);
	}

	@Override
	public void onStart()
	{
		Player target = (Player) getEffected();
		if(target.getTransformation() == 303)
			return;

		super.onStart();
	}

	@Override
	public void onExit()
	{
		super.onExit();
	}

	@Override
	public boolean onActionTime()
	{
		return false;
	}
}