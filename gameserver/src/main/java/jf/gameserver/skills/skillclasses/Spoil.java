package jf.gameserver.skills.skillclasses;

import java.util.List;

import jf.commons.util.Rnd;
import jf.gameserver.Config;
import jf.gameserver.ai.CtrlEvent;
import jf.gameserver.cache.Msg;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.instances.MonsterInstance;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.SystemMessage;
import jf.gameserver.stats.Formulas;
import jf.gameserver.stats.Formulas.AttackInfo;
import jf.gameserver.templates.StatsSet;


public class Spoil extends Skill
{
	private final boolean _onCrit;
	public Spoil(StatsSet set)
	{
		super(set);
		_onCrit = set.getBool("onCrit", false);
	}

	@Override
	public void useSkill(Creature activeChar, List<Creature> targets)
	{
		if(!activeChar.isPlayer())
			return;

		int ss = isSSPossible() ? (isMagic() ? activeChar.getChargedSpiritShot() : activeChar.getChargedSoulShot() ? 2 : 0) : 0;
		if(ss > 0 && getPower() > 0)
			activeChar.unChargeShots(false);

		for(Creature target : targets)
			if(target != null && !target.isDead())
			{
				if(target.isMonster())
				{
					if(isSpoilUse(target))
					{
						if(((MonsterInstance) target).isSpoiled())
							activeChar.sendPacket(Msg.ALREADY_SPOILED);
						else
						{
							MonsterInstance monster = (MonsterInstance) target;
							boolean success;
							if(!Config.ALT_SPOIL_FORMULA)
							{
								int monsterLevel = monster.getLevel();
								int modifier = Math.abs(monsterLevel - activeChar.getLevel());
								double rateOfSpoil = Config.BASE_SPOIL_RATE;
	
								if(modifier > 8)
									rateOfSpoil = rateOfSpoil - rateOfSpoil * (modifier - 8) * 9 / 100;

								rateOfSpoil = rateOfSpoil * getMagicLevel() / monsterLevel;

								if(rateOfSpoil < Config.MINIMUM_SPOIL_RATE)
									rateOfSpoil = Config.MINIMUM_SPOIL_RATE;
								else if(rateOfSpoil > 99.)
									rateOfSpoil = 99.;

								if(((Player) activeChar).isGM())
									activeChar.sendMessage(new CustomMessage("jf.gameserver.skills.skillclasses.Spoil.Chance", (Player)activeChar).addNumber((long) rateOfSpoil));
								success = Rnd.chance(rateOfSpoil);
							}
							else
								success = Formulas.calcSkillSuccess(activeChar, target, this, 80);
	
								if(success && monster.setSpoiled(activeChar.getPlayer()))
									activeChar.sendPacket(Msg.THE_SPOIL_CONDITION_HAS_BEEN_ACTIVATED);
								else
									activeChar.sendPacket(new SystemMessage(SystemMsg.S1_HAS_FAILED).addSkillName(_id, getDisplayLevel()));
						}
					}
					else
						activeChar.sendPacket(new SystemMessage(SystemMsg.S1_HAS_FAILED).addSkillName(_id, getDisplayLevel()));
				}

				if(getPower() > 0)
				{
					double damage;
					if (isMagic())
						damage = Formulas.calcMagicDam(activeChar, target, this, ss);
					else
					{
						AttackInfo info = Formulas.calcPhysDam(activeChar, target, this, false, false, ss > 0, false, false);
						damage = info.damage;

						if (info.lethal_dmg > 0)
							target.reduceCurrentHp(info.lethal_dmg, activeChar, this, true, true, false, false, false, false, false);
					}

					target.reduceCurrentHp(damage, activeChar, this, true, true, false, true, false, false, true);
					target.doCounterAttack(this, activeChar, false);
				}

				useInstantEffects(activeChar, target, false);
				getEffects(activeChar, target, false, false);

				target.getAI().notifyEvent(CtrlEvent.EVT_AGGRESSION, activeChar, Math.max(_effectPoint, 1));
			}
	}

	private boolean isSpoilUse(Creature target)
	{
		if(getLevel() == 1 && target.getLevel() > 22 && getId() == 254)
			return false;
		return true;
	}
}