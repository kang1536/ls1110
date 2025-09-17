package jf.gameserver.handler.UIActions.impl;

import jf.gameserver.ai.CtrlIntention;
import jf.gameserver.Config;
import jf.gameserver.handler.UIActions.IUIActionHandler;
import jf.gameserver.model.Skill;
import jf.gameserver.model.Creature;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Player;
import jf.gameserver.model.Servitor;
import jf.gameserver.model.instances.StaticObjectInstance;
import jf.gameserver.model.instances.residences.SiegeFlagInstance;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.ActionFail;
import jf.gameserver.tables.PetSkillsTable;
import jf.gameserver.tables.SkillTable;

/**
 * @author Monithly
 */
public abstract class AbstractSummonActionHandler implements IUIActionHandler
{
	protected void attack(final Player activeChar, final Servitor summon, boolean ctrl, boolean shift)
	{
		summon.setFollowMode(!summon.isFollowMode());

		final GameObject target = activeChar.getTarget();

		if((target == null) || !target.isCreature())
		{
			return;
		}

		if(activeChar.isInOlympiadMode() && !activeChar.isOlympiadCompStart())
		{
			return;
		}

		if(!ctrl && target.isCreature() && !((Creature) target).isAutoAttackable(summon))
		{
			return;
		}

		if(ctrl && !target.isAttackable(summon))
		{

            activeChar.sendPacket(SystemMsg.INVALID_TARGET);
			return;
		}

		if(!target.isMonster() && (summon.isInZonePeace() || (target.isCreature() && ((Creature) target).isInZonePeace())))
		{
			activeChar.sendPacket(SystemMsg.YOU_MAY_NOT_ATTACK_THIS_TARGET_IN_A_PEACEFUL_ZONE);
			return;
		}
		
		if(activeChar.getLevel() + 20 <= summon.getLevel())
		{
			activeChar.sendPacket(SystemMsg.YOUR_PET_IS_TOO_HIGH_LEVEL_TO_CONTROL);
			return;
		}
		if(!ctrl && target == activeChar)
			return;
					
		if(!Config.ALLOW_PET_ATTACK_MASTER && target == activeChar)
			return;
		if(Config.DISALLOW_PET_ACTIONS_IF_MASTER_DEAD && activeChar.isDead())
		{
			return;		
		}		

		summon.getAI().Attack(target, ctrl, shift);
	}

	protected void unSummon(final Player player, final Servitor servitor)
	{
		if(servitor.isInCombat())
		{
			player.sendPacket(SystemMsg.A_PET_CANNOT_BE_UNSUMMONED_DURING_BATTLE);
		}
		else if(servitor.isDead())
		{
			player.sendPacket(SystemMsg.DEAD_PETS_CANNOT_BE_RETURNED_TO_THEIR_SUMMONING_ITEM);				
		}
		else
		{
			servitor.saveEffects();
			servitor.unSummon();
		}
	}

	protected void moveToTarget(final Player player, final Servitor servitor)
	{
		final GameObject target = player.getTarget();
		if(Config.DISALLOW_PET_ACTIONS_IF_MASTER_DEAD && player.isDead())
		{
			player.sendActionFailed();
			return;		
		}			
		else if(target != null && servitor != target && !servitor.isMovementDisabled() && !servitor.isAfraid())
		{
			servitor.setFollowMode(false);
			servitor.moveToLocation(target.getLoc(), 100, true);
		}
	}

	protected void cancelAction(final Servitor servitor)
	{
		if(servitor != null)
		{
			servitor.getAI().setIntention(CtrlIntention.AI_INTENTION_ACTIVE);
		}
	}

	protected void useSkill(final Player player, Servitor summon, final int id, final boolean ctrl, final boolean shift)
	{
		final int skillLevel = PetSkillsTable.getInstance().getAvailableLevel(summon, id);

		if(skillLevel == 0)
		{
			return;
		}

        final Skill skill = SkillTable.getInstance().getInfo(id, skillLevel);
		if(skill == null)
		{
			return;
		}
		
		if(player.getLevel() + 20 <= summon.getLevel())
		{
			player.sendPacket(SystemMsg.YOUR_PET_IS_TOO_HIGH_LEVEL_TO_CONTROL);
			return;
		}		

		final GameObject target = player.getTarget();

		if(target == null)
		{
			return;
		}

		// TODO перенести эти условия в скиллы
		if((id == 1000) && (target != null) && !target.isDoor())    // Siege Golem - Siege Hammer
		{
			return;
		}

		if(((id == 1039) || (id == 1040)) && (target.isDoor() || (target instanceof SiegeFlagInstance)))    // Swoop Cannon (не может атаковать двери и флаги)
		{
			return;
		}

		final Creature aimingTarget = skill.getAimingTarget(summon, target);

		if(skill.checkCondition(summon, aimingTarget, ctrl, shift, true))
		{
			summon.getAI().Cast(skill, aimingTarget, ctrl, shift);
		}
	}

	protected void changeFollow(final Servitor summon)
	{
		summon.setFollowMode(!summon.isFollowMode());
	}
}
