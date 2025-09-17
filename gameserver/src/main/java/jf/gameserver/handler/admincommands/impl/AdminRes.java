package jf.gameserver.handler.admincommands.impl;

import jf.gameserver.cache.Msg;
import jf.gameserver.handler.admincommands.IAdminCommandHandler;
import jf.gameserver.model.Creature;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Playable;
import jf.gameserver.model.Player;
import jf.gameserver.model.World;
import jf.gameserver.model.instances.NpcInstance;

@SuppressWarnings("unused")
public class AdminRes implements IAdminCommandHandler
{
	private static enum Commands
	{
		admin_res
	}

	@Override
	public boolean useAdminCommand(Enum<?> comm, String[] wordList, String fullString, Player activeChar)
	{
		Commands command = (Commands) comm;

		if(!activeChar.getPlayerAccess().Res)
			return false;

		if(fullString.startsWith("admin_res "))
			handleRes(activeChar, wordList[1]);
		if(fullString.equals("admin_res"))
			handleRes(activeChar);

		return true;
	}

	@Override
	public Enum<?>[] getAdminCommandEnum()
	{
		return Commands.values();
	}

	private void handleRes(Player activeChar)
	{
		handleRes(activeChar, null);
	}

	private void handleRes(Player activeChar, String player)
	{
		GameObject obj = activeChar.getTarget();
		if(player != null)
		{
			Player plyr = World.getPlayer(player);
			if(plyr != null)
				obj = plyr;
			else
				try
			{
					int radius = Math.max(Integer.parseInt(player), 100);
					for(Creature character : activeChar.getAroundCharacters(radius, radius))
						handleRes(character);
					activeChar.sendMessage("Resurrected within " + radius + " unit radius.");
					return;
			}
			catch(NumberFormatException e)
			{
				activeChar.sendMessage("Enter valid player name or radius");
				return;
			}
		}

		if(obj == null)
			obj = activeChar;

		if(obj instanceof Creature)
			handleRes((Creature) obj);
		else
			activeChar.sendPacket(Msg.INVALID_TARGET);
	}

	private void handleRes(Creature target)
	{
		if(!target.isDead())
			return;

		if(target.isPlayable())
		{
			if(target.isPlayer())
				((Player)target).doRevive(100.);
			else
				((Playable)target).doRevive();
		}
		else if(target.isNpc())
			((NpcInstance)target).stopDecay();

		target.setCurrentHpMp(target.getMaxHp(), target.getMaxMp(), true);
		target.setCurrentCp(target.getMaxCp());
	}
}