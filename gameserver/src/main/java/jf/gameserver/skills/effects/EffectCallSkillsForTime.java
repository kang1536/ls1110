package jf.gameserver.skills.effects;

import jf.gameserver.ThreadPoolManager;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Effect;
import jf.gameserver.model.Skill;
import jf.gameserver.network.l2.s2c.MagicSkillUse;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.stats.Env;

public class EffectCallSkillsForTime extends Effect
{
	public final long _period;
	
	public EffectCallSkillsForTime(Env env, EffectTemplate template)
	{
		super(env, template);
		_period = Math.min(Integer.MAX_VALUE, 1000 * (getTemplate().getParam().getInteger("time", 1) < 0 ? Integer.MAX_VALUE : getTemplate().getParam().getInteger("time", 1)));
	}

	@Override
	public void onStart()
	{
		super.onStart();
		ThreadPoolManager.getInstance().schedule(new Runnable()
		{
			@Override
			public void run()
			{
				int[] skillIds = getTemplate().getParam().getIntegerArray("skillIds");
				int[] skillLevels = getTemplate().getParam().getIntegerArray("skillLevels");
				for(int i = 0; i < skillIds.length; i++)
				{
					Skill skill = SkillTable.getInstance().getInfo(skillIds[i], skillLevels[i]);
					for(Creature cha : skill.getTargets(getEffector(), getEffected(), false))
					{
						getEffector().broadcastPacket(new MagicSkillUse(getEffector(), cha, skillIds[i], skillLevels[i], 0, 0));
					}
					getEffector().callSkill(skill, skill.getTargets(getEffector(), getEffected(), false), false);
				}
			}
		}, _period);
	}

	@Override
	public boolean onActionTime()
	{
		return false;
	}
}