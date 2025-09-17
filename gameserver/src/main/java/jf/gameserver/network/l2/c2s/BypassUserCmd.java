package jf.gameserver.network.l2.c2s;

import jf.gameserver.handler.usercommands.IUserCommandHandler;
import jf.gameserver.handler.usercommands.UserCommandHandler;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.utils.Log;

/**
 * format:  cd
 * Пример пакета по команде /loc:
 * AA 00 00 00 00
 */
public class BypassUserCmd extends L2GameClientPacket
{
	private int _command;

	@Override
	protected void readImpl()
	{
		_command = readD();
	}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		if(activeChar == null)
			return;

		IUserCommandHandler handler = UserCommandHandler.getInstance().getUserCommandHandler(_command);

		if(handler == null)
			activeChar.sendMessage(new CustomMessage("common.S1NotImplemented", activeChar).addString(String.valueOf(_command)));
		else
		{
			handler.useUserCommand(_command, activeChar);
			Log.LogEvent(activeChar.getName(), activeChar.getIP(), "UserCommands", "player used user command: "+_command+"");
		}	
	}
}