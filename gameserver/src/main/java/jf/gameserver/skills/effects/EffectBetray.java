package jf.gameserver.skills.effects;

import static jf.gameserver.ai.CtrlIntention.AI_INTENTION_ACTIVE;

import jf.gameserver.model.Effect;
import jf.gameserver.model.Servitor;
import jf.gameserver.stats.Env;

public class EffectBetray extends Effect
{
	public EffectBetray(Env env, EffectTemplate template)
	{
		super(env, template);
	}

	@Override
	public void onStart()
	{
		super.onStart();
		if(_effected != null && _effected.isSummon())
		{
			Servitor servitor = (Servitor) _effected;
			servitor.setDepressed(true);
			servitor.getAI().Attack(servitor.getPlayer(), true, false);
		}
	}

	@Override
	public void onExit()
	{
		super.onExit();
		if(_effected != null && _effected.isSummon())
		{
			Servitor servitor = (Servitor) _effected;
			servitor.setDepressed(false);
			servitor.getAI().setIntention(AI_INTENTION_ACTIVE);
		}
	}

	@Override
	public boolean onActionTime()
	{
		return false;
	}
}