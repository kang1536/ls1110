package jf.gameserver.skills.skillclasses;

import java.util.List;

import jf.gameserver.model.AggroList.AggroInfo;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.World;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.templates.StatsSet;


public class ShiftAggression extends Skill
{
	public ShiftAggression(StatsSet set)
	{
		super(set);
	}

	@Override
	public void useSkill(Creature activeChar, List<Creature> targets)
	{
		if(activeChar.getPlayer() == null)
			return;
		
		for(Creature target : targets)
			if(target != null)
			{
				if(!target.isPlayer())
					continue;

				Player player = (Player) target;

				for(NpcInstance npc : World.getAroundNpc(activeChar, getSkillRadius(), getSkillRadius()))
				{
					AggroInfo ai = npc.getAggroList().get(activeChar);
					if(ai == null)
						continue;					
					npc.getAggroList().addDamageHate(player, 0, ai.hate);
					npc.getAggroList().remove(activeChar, true);
				}
			}

		if(isSSPossible())
			activeChar.unChargeShots(isMagic());
	}
}
