package jf.gameserver.handler.UIActions.impl;

import jf.commons.threading.RunnableImpl;
import jf.gameserver.Config;
import jf.gameserver.handler.UIActions.IUIActionHandler;
import jf.gameserver.handler.UIActions.UIActionHandler;
import jf.gameserver.model.Player;
import jf.gameserver.model.Creature;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.SocialAction;
import jf.gameserver.ThreadPoolManager;

/**
 * @author Monithly
 */
public class SocialActionHandler implements IUIActionHandler
{
	private final int[] actionList = {12, 13, 14, 24, 25, 26, 29, 30, 31, 33, 34, 35, 62, 66};

	@Override
	public boolean useUIAction(int idn, Player activeChar, boolean shift, boolean ctrl)
	{
		if(activeChar.isOutOfControl() || activeChar.getTransformation() != 0 || activeChar.isActionsDisabled() || activeChar.isSitting() || activeChar.getPrivateStoreType() != Player.STORE_PRIVATE_NONE || activeChar.isProcessingRequest())
		{
			activeChar.sendActionFailed();
			return false;
		}
		if(activeChar.isFishing())
		{
			activeChar.sendPacket(SystemMsg.YOU_CANNOT_DO_THAT_WHILE_FISHING_2);
			return false;
		}
		
		int socId = 0;

		switch(idn)
		{
			case 12:
				socId = SocialAction.GREETING;
				break;
			case 13:
				socId = SocialAction.VICTORY;
				break;
			case 14:
				socId = SocialAction.ADVANCE;
				break;
			case 24:
				socId = SocialAction.YES;
				break;
			case 25:
				socId = SocialAction.NO;
				break;
			case 26:
				socId = SocialAction.BOW;
				break;
			case 29:
				socId = SocialAction.UNAWARE;
				break;
			case 30:
				socId = SocialAction.WAITING;
				break;
			case 31:
				socId = SocialAction.LAUGH;
				break;
			case 33:
				socId = SocialAction.APPLAUD;
				break;
			case 34:
				socId = SocialAction.DANCE;
				break;
			case 35:
				socId = SocialAction.SORROW;
				break;
			case 62:
				socId = SocialAction.CHARM;
				break;
			case 66:
				socId = SocialAction.SHYNESS;
				break;
		}

        activeChar.broadcastPacket(new SocialAction(activeChar.getObjectId(), socId));
		activeChar.addValue(socId);
		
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
