package jf.gameserver.handler.admincommands.impl;

import jf.gameserver.cache.Msg;
import jf.gameserver.handler.admincommands.IAdminCommandHandler;
import jf.gameserver.model.Creature;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.model.World;

public class AdminCancel implements IAdminCommandHandler
{
	private static enum Commands
	{
		admin_cancel
	}

	@Override
	public boolean useAdminCommand(Enum<?> comm, String[] wordList, String fullString, Player activeChar)
	{
		Commands command = (Commands) comm;

		if(!activeChar.getPlayerAccess().CanEditChar)
			return false;

		switch(command)
		{
			case admin_cancel:
				handleCancel(activeChar, wordList.length > 1 ? wordList[1] : null);
				break;
		}

		return true;
	}

	@Override
	public Enum<?>[] getAdminCommandEnum()
	{
		return Commands.values();
	}

	private void handleCancel(Player activeChar, String targetName)
	{
		GameObject obj = activeChar.getTarget();
		if(targetName != null)
		{
			Player plyr = World.getPlayer(targetName);
			if(plyr != null)
				obj = plyr;
			else
				try
			{
					int radius = Math.max(Integer.parseInt(targetName), 100);
					for(Creature character : activeChar.getAroundCharacters(radius, 200))
						character.getEffectList().stopAllEffects();
					activeChar.sendMessage(new CustomMessage("common.Admin.Cancel.CancelMessage", activeChar).addNumber(radius));	
					return;
			}
			catch(NumberFormatException e)
			{
				activeChar.sendMessage(new CustomMessage("common.Admin.Cancel.CancelUssage", activeChar));
				return;
			}
		}

		if(obj == null)
			obj = activeChar;
		if(obj.isCreature())
			((Creature) obj).getEffectList().stopAllEffects();
		else
			activeChar.sendPacket(Msg.INVALID_TARGET);
	}
}