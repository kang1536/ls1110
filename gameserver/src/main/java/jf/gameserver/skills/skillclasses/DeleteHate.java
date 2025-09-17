package jf.gameserver.skills.skillclasses;

import java.util.List;

import jf.commons.util.Rnd;
import jf.gameserver.ai.CtrlIntention;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.templates.StatsSet;


public class DeleteHate extends Skill
{
	public DeleteHate(StatsSet set)
	{
		super(set);
	}

	@Override
	public void useSkill(Creature activeChar, List<Creature> targets)
	{
		for(Creature target : targets)
			if(target != null)
			{

				if(target.isRaid())
					continue;

				if(getActivateRate() > 0)
				{
					if(activeChar.isPlayer() && ((Player) activeChar).isGM())
						activeChar.sendMessage(new CustomMessage("jf.gameserver.skills.Formulas.Chance", (Player)activeChar).addString(getName()).addNumber(getActivateRate()));

					if(!Rnd.chance(getActivateRate()))
						return;
				}

				if(target.isNpc())
				{
					NpcInstance npc = (NpcInstance) target;
					npc.getAggroList().clear(false);
					npc.getAI().setIntention(CtrlIntention.AI_INTENTION_ACTIVE);
				}

				useInstantEffects(activeChar, target, false);
				getEffects(activeChar, target, false, false);
			}
	}
}
