package jf.gameserver.handler.UIActions.impl;

import jf.commons.threading.RunnableImpl;
import jf.gameserver.Config;
import jf.gameserver.geodata.GeoEngine;
import jf.gameserver.handler.UIActions.IUIActionHandler;
import jf.gameserver.model.Request;
import jf.gameserver.model.Request.L2RequestType;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.ExAskCoupleAction;
import jf.gameserver.network.l2.s2c.SystemMessage;
import jf.gameserver.network.l2.s2c.SocialAction;
import jf.gameserver.ThreadPoolManager;

/**
 * @author Monithly
 */
public class CoupleSocialActionHandler implements IUIActionHandler
{
	private final int[] actionList = {71, 72, 73};

	@Override
	public boolean useUIAction(int idn, Player activeChar, boolean shift, boolean ctrl)
	{
		final GameObject objectTarget = activeChar.getTarget();

		if((objectTarget == null) || (objectTarget == activeChar) || !objectTarget.isPlayer())
		{
			return false;
		}

		final Player targetPlayer = (Player) objectTarget;

		if(activeChar.isOutOfControl() || activeChar.isActionsDisabled() || activeChar.isSitting())
		{
			return false;
		}

		if(targetPlayer.isProcessingRequest() && targetPlayer.getRequest().isTypeOf(Request.L2RequestType.COUPLE_ACTION))
		{

            activeChar.sendPacket(new SystemMessage(SystemMsg.C1_IS_ALREADY_PARTICIPATING_IN_A_COUPLE_ACTION_AND_CANNOT_BE_REQUESTED_FOR_ANOTHER_COUPLE_ACTION).addName(targetPlayer));
			return false;
		}

		if(targetPlayer.isProcessingRequest())
		{

			activeChar.sendPacket(new SystemMessage(SystemMsg.C1_IS_ON_ANOTHER_TASK).addName(targetPlayer));
			return false;
		}

		if(!activeChar.isInRange(targetPlayer, 300) || activeChar.isInRange(targetPlayer, 25) || (activeChar.getTargetId() == activeChar.getObjectId()) || !GeoEngine.canSeeTarget(activeChar, targetPlayer, false))
		{

			activeChar.sendPacket(SystemMsg.THE_REQUEST_CANNOT_BE_COMPLETED_BECAUSE_THE_TARGET_DOES_NOT_MEET_LOCATION_REQUIREMENTS);
			return false;
		}

		if(!activeChar.checkCoupleAction(targetPlayer))
		{
			return false;
		}

		new Request(L2RequestType.COUPLE_ACTION, activeChar, targetPlayer).setTimeout(10000L);
		activeChar.sendPacket(new SystemMessage(SystemMsg.YOU_HAVE_REQUESTED_A_COUPLE_ACTION_WITH_C1).addName(targetPlayer));
		
		int socid = 0;

		switch(idn)
		{
			case 71:
				socid = SocialAction.COUPLE_BOW;
				break;
			case 72:
				socid = SocialAction.COUPLE_HIGH_FIVE;
				break;
			case 73:
				socid = SocialAction.COUPLE_DANCE;
				break;
		}

		targetPlayer.sendPacket(new ExAskCoupleAction(activeChar.getObjectId(), socid));
		
		if(Config.ALT_SOCIAL_ACTION_REUSE)
		{
			ThreadPoolManager.getInstance().schedule(new SocialTask(activeChar), 2600);
			activeChar.startParalyzed();
		}
		
		return true;
	}


	static class SocialTask extends RunnableImpl
	{
		Player _player;

		SocialTask(Player player)
		{
			_player = player;
		}

		@Override
		public void runImpl() throws Exception
		{
			_player.stopParalyzed();
		}
	}
	
	@Override
	public int[] getActionList()
	{
		return actionList;
	}
}
