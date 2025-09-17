package jf.gameserver.skills.skillclasses;

import java.util.List;

import jf.gameserver.model.Creature;
import jf.gameserver.model.Servitor;
import jf.gameserver.model.Skill;
import jf.gameserver.network.l2.s2c.SystemMessage;
import jf.gameserver.stats.Formulas;
import jf.gameserver.templates.StatsSet;

public class DestroySummon extends Skill
{
	public DestroySummon(StatsSet set)
	{
		super(set);
	}

	@Override
	public void useSkill(Creature activeChar, List<Creature> targets)
	{
		for(Creature target : targets)
			if(target != null)
			{

				if(getActivateRate() > 0 && !Formulas.calcSkillSuccess(activeChar, target, this, getActivateRate()))
				{
					activeChar.sendPacket(new SystemMessage(SystemMessage.C1_HAS_RESISTED_YOUR_S2).addString(target.getName()).addSkillName(getId(), getLevel()));
					continue;
				}

				if(target.isSummon())
				{
					((Servitor) target).saveEffects();
					((Servitor) target).unSummon();
					
					useInstantEffects(activeChar, target, false);
					getEffects(activeChar, target, getActivateRate() > 0, false);
				}
			}

		if(isSSPossible())
			activeChar.unChargeShots(isMagic());
	}
}