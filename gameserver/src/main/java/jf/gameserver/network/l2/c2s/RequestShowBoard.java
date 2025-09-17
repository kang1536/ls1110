package jf.gameserver.network.l2.c2s;

import jf.gameserver.Config;
import jf.gameserver.handler.bbs.CommunityBoardManager;
import jf.gameserver.handler.bbs.ICommunityBoardHandler;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.s2c.SystemMessage;

public class RequestShowBoard extends L2GameClientPacket
{
	@SuppressWarnings("unused")
	private int _unknown;

	/**
	 * packet type id 0x5E
	 *
	 * sample
	 *
	 * 5E
	 * 01 00 00 00
	 *
	 * format:		cd
	 */
	@Override
	public void readImpl()
	{
		_unknown = readD();
	}

	@Override
	public void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		if(activeChar == null)
			return;

		activeChar.isntAfk();

		if(!Config.BBS_ENABLED)
		{
			activeChar.sendPacket(new SystemMessage(SystemMessage.THE_COMMUNITY_SERVER_IS_CURRENTLY_OFFLINE));
			return;
		}

		if(Config.BBS_ENABLED)
		{
			ICommunityBoardHandler handler = CommunityBoardManager.getInstance().getCommunityHandler(Config.BBS_DEFAULT_PAGE);
			if(handler != null)
				handler.onBypassCommand(activeChar, Config.BBS_DEFAULT_PAGE);
		}
	}
}
