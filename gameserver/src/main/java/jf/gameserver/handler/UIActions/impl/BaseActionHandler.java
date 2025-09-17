package jf.gameserver.handler.UIActions.impl;

import jf.gameserver.cache.Msg;
import jf.gameserver.Config;
import jf.gameserver.handler.UIActions.IUIActionHandler;
import jf.gameserver.model.Creature;
import jf.gameserver.model.instances.StaticObjectInstance;
import jf.gameserver.model.Skill;
import jf.gameserver.model.Servitor;
import jf.gameserver.model.Player;
import jf.gameserver.model.GameObject;
import jf.gameserver.network.l2.s2c.ActionFail;
import jf.gameserver.network.l2.s2c.SetupGauge;
import jf.gameserver.network.l2.components.SystemMsg;

/**
 * @author Monithly Включение/выключение видимых статусов и автопоиск группы при
 *         нажатии запросов не отсылают
 */
public class BaseActionHandler implements IUIActionHandler
{
	private final int[] actionList = {2, 0, 1, 38, 65};

	protected void attack(final Player activeChar, boolean ctrl, boolean shift)
	{
		final GameObject target = activeChar.getTarget();

		if((target == null) || !target.isCreature())
		{
			return;
		}

		if(activeChar.isInOlympiadMode())
		{
			return;
		}

		if(!ctrl && target.isCreature() && !((Creature) target).isAutoAttackable(activeChar))
		{
			return;
		}

		if(ctrl && !target.isAttackable(activeChar))
		{
			activeChar.sendPacket(SystemMsg.INVALID_TARGET);
			return;
		}

		if(!target.isMonster() && (activeChar.isInZonePeace() || (target.isCreature() && ((Creature) target).isInZonePeace())))
		{
			activeChar.sendPacket(SystemMsg.YOU_MAY_NOT_ATTACK_THIS_TARGET_IN_A_PEACEFUL_ZONE);
			return;
		}
		
        activeChar.setTarget(target);
		activeChar.getAI().Attack(target, ctrl, shift);
	}

	@Override
	public boolean useUIAction(int idn, Player activeChar, boolean ctrl, boolean shift)
	{
		switch(idn)
		{
			case 0:
				if(activeChar.isMounted())
				{
					activeChar.sendActionFailed();
					break;
				}

				if(activeChar.isFakeDeath())
				{
					activeChar.breakFakeDeath();
					activeChar.updateEffectIcons();
					break;
				}

				if(activeChar.getSittingTask())
				{
					activeChar.sendActionFailed();
					break;
				}

				if(!activeChar.isSitting())
				{
					final GameObject target = activeChar.getTarget();
					if(target != null && target instanceof StaticObjectInstance && ((StaticObjectInstance) target).getType() == 1 && activeChar.checkInteractionDistance(target))
						activeChar.sitDown((StaticObjectInstance)target);
					else
						activeChar.sitDown(null);
				}
				else
					activeChar.standUp();
				break;
			case 1:
				if(activeChar.isRunning())
					activeChar.setWalking();
				else
					activeChar.setRunning();
				break;
			case 2:
                attack(activeChar, ctrl, shift);
				break;				
			case 38:
			    final Servitor servitor = activeChar.getServitor();
				if(activeChar.getTransformation() != 0)
					activeChar.sendPacket(SystemMsg.YOU_CANNOT_BOARD_BECAUSE_YOU_DO_NOT_MEET_THE_REQUIREMENTS);
				else if(servitor == null || !servitor.isMountable())
				{
					if(activeChar.isMounted())
					{
						if(activeChar.isFlying() && !activeChar.checkLandingState()) // Виверна
						{
							activeChar.sendPacket(Msg.YOU_ARE_NOT_ALLOWED_TO_DISMOUNT_AT_THIS_LOCATION, ActionFail.STATIC);
						}
						activeChar.setMount(0, 0, 0);
						if(activeChar.isRentedPet())
						{
							activeChar.stopRentPet();
						}
					}
				}
				else if(activeChar.isMounted() || activeChar.isInBoat())
					activeChar.sendPacket(Msg.YOU_CANNOT_MOUNT_BECAUSE_YOU_DO_NOT_MEET_THE_REQUIREMENTS);
				else if(activeChar.isDead())
					activeChar.sendPacket(Msg.YOU_CANNOT_MOUNT_BECAUSE_YOU_DO_NOT_MEET_THE_REQUIREMENTS);
				else if(servitor.isDead())
					activeChar.sendPacket(Msg.A_DEAD_PET_CANNOT_BE_RIDDEN);
				else if(activeChar.isInDuel())
					activeChar.sendPacket(Msg.YOU_CANNOT_MOUNT_BECAUSE_YOU_DO_NOT_MEET_THE_REQUIREMENTS);
				else if(activeChar.isInCombat() || servitor.isInCombat())
					activeChar.sendPacket(Msg.YOU_CANNOT_MOUNT_BECAUSE_YOU_DO_NOT_MEET_THE_REQUIREMENTS);
				else if(activeChar.isFishing())
					activeChar.sendPacket(Msg.YOU_CANNOT_MOUNT_BECAUSE_YOU_DO_NOT_MEET_THE_REQUIREMENTS);
				else if(activeChar.isSitting())
					activeChar.sendPacket(Msg.YOU_CANNOT_MOUNT_BECAUSE_YOU_DO_NOT_MEET_THE_REQUIREMENTS);
				else if(activeChar.isCursedWeaponEquipped())
					activeChar.sendPacket(Msg.YOU_CANNOT_MOUNT_BECAUSE_YOU_DO_NOT_MEET_THE_REQUIREMENTS);
				else if(activeChar.getActiveWeaponFlagAttachment() != null)
					activeChar.sendPacket(Msg.YOU_CANNOT_MOUNT_BECAUSE_YOU_DO_NOT_MEET_THE_REQUIREMENTS);
				else if(activeChar.isCastingNow())
					activeChar.sendPacket(Msg.YOU_CANNOT_MOUNT_BECAUSE_YOU_DO_NOT_MEET_THE_REQUIREMENTS);
				else if(activeChar.isParalyzed())
					activeChar.sendPacket(Msg.YOU_CANNOT_MOUNT_BECAUSE_YOU_DO_NOT_MEET_THE_REQUIREMENTS);
				else
				{
					activeChar.getEffectList().stopEffect(Skill.SKILL_EVENT_TIMER);
					activeChar.setMount(servitor.getTemplate().npcId, servitor.getObjectId(), servitor.getLevel());
					servitor.unSummon();
				}
				break;
			case 65:  
				if(Config.ALT_ENABLE_BOTREPORT)
				{
					if(activeChar.getTarget() == null)
						return false;
					if(activeChar.getTarget().isPlayer())
						jf.gameserver.handler.voicecommands.impl.BotReport.CaptchaHandler.tryReportPlayer(activeChar, activeChar.getTarget().getPlayer());
					else
						activeChar.sendMessage("你的目标不是玩家！"); // FIXME: CustomMessages
				}
				else
					activeChar.sendMessage("该操作已禁用.");
				break;
		}

		return true;
	}

	@Override
	public int[] getActionList()
	{
		return actionList;
	}
}
