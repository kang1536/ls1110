package l2s.gameserver.skills.skillclasses;

import l2s.gameserver.model.Creature;
import l2s.gameserver.model.Skill;
import l2s.gameserver.templates.StatsSet;

public class PremiumPointsUp extends Skill
{
	public PremiumPointsUp(StatsSet set)
	{
		super(set);
	}

	@Override
	public void useSkill(Creature activeChar, Creature target, boolean reflected)
	{
		if(target != null && target.isPlayer())
		{
			target.getPlayer().addPremiumPoints((int) getPower());
		}	
	}
}
