package jf.gameserver.handler.admincommands.impl;

import jf.gameserver.handler.admincommands.IAdminCommandHandler;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.components.ChatType;
import jf.gameserver.network.l2.s2c.Say2;
import jf.gameserver.tables.GmListTable;

public class AdminGmChat implements IAdminCommandHandler
{
	private static enum Commands
	{
		admin_gmchat,
		admin_snoop,
		admin_unsnoop
	}

	@Override
	public boolean useAdminCommand(Enum<?> comm, String[] wordList, String fullString, Player activeChar)
	{
		Commands command = (Commands) comm;

		if(!activeChar.getPlayerAccess().CanAnnounce)
			return false;

		switch(command)
		{
			case admin_gmchat:
				try
				{
					String text = fullString.replaceFirst(Commands.admin_gmchat.name(), "");
					Say2 cs = new Say2(0, ChatType.ALLIANCE, activeChar.getName(), text);
					GmListTable.broadcastToGMs(cs);
				}
				catch(StringIndexOutOfBoundsException e)
				{}
				break;
			case admin_snoop:
			{
				GameObject target = activeChar.getTarget();
				if(target == null)
				{
					activeChar.sendMessage("You must select a target.");
					return false;
				}
				if(!target.isPlayer())
				{
					activeChar.sendMessage("Target must be a player.");
					return false;
				}
				Player player = (Player) target;
				player.addSnooper(activeChar);
				break;
			}
			case admin_unsnoop:
			{
				GameObject target = activeChar.getTarget();
				if(target == null)
				{
					activeChar.sendMessage("You must select a target.");
					return false;
				}
				if(!target.isPlayer())
				{
					activeChar.sendMessage("Target must be a player.");
					return false;
				}
				Player player = (Player) target;
				player.removeSnooper(activeChar);
				activeChar.sendMessage("stoped snooping player: " + target.getName());
				break;
			}
		}
		return true;
	}

	@Override
	public Enum<?>[] getAdminCommandEnum()
	{
		return Commands.values();
	}
}