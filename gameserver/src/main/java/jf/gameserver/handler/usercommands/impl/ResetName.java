package jf.gameserver.handler.usercommands.impl;

import jf.gameserver.handler.usercommands.IUserCommandHandler;
import jf.gameserver.model.Player;

/**
 * Support for /resetname command
 */
public class ResetName implements IUserCommandHandler
{
	private static final int[] COMMAND_IDS = { 117 };

	public boolean useUserCommand(int id, Player activeChar)
	{
		if(COMMAND_IDS[0] != id)
			return false;

		if(activeChar.getVar("oldtitle") != null)
		{
			activeChar.setTitleColor(Player.DEFAULT_TITLE_COLOR, true);
			activeChar.setTitle(activeChar.getVar("oldtitle"));
			activeChar.broadcastUserInfo(true);
			return true;
		}
		return false;
	}

	public final int[] getUserCommandList()
	{
		return COMMAND_IDS;
	}
}
