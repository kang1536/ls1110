package jf.gameserver.utils;

import jf.gameserver.Config;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Player;
import jf.gameserver.model.World;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.network.l2.components.ChatType;
import jf.gameserver.network.l2.components.NpcString;
import jf.gameserver.network.l2.s2c.NpcSay;


/**
 * @author Urban 
 * @date 14:22:24 25 июл. 2017 г.
 */
public class ChatUtils
{
	@SuppressWarnings("incomplete-switch")
	public static void chat(NpcInstance activeChar, ChatType type, NpcString npcString, String... params)
	{
		switch (type)
		{
			case ALL:
			case NPC_ALL:
				say(activeChar, npcString, params);
				break;
			case SHOUT:
			case NPC_SHOUT:
				shout(activeChar, npcString, params);
				break;
		}
	}
	
	public static void say(NpcInstance activeChar, Iterable<Player> players, int range, NpcSay cs)
	{
		for(Player player : players)
		{
			GameObject obj = player.getVisibleObject(0); //FIXME
			if(obj == null)
				obj = player;

			//Персонаж находится рядом с наблюдателем или точкой наблюдения
			if(activeChar.isInRangeZ(obj, range))
				player.sendPacket(cs);
		}
	}

	public static void say(NpcInstance activeChar, NpcSay cs)
	{
		say(activeChar, World.getAroundObservers(activeChar), Config.CHAT_RANGE, cs);
	}
	
	public static void say(NpcInstance activeChar, int range, NpcSay cs)
	{
	    say(activeChar, World.getAroundObservers(activeChar), range, cs);
	}

	public static void say(NpcInstance activeChar, int range, NpcString npcString, String... params)
	{
	    say(activeChar, range, new NpcSay(activeChar, ChatType.NPC_ALL, npcString, params));
	}
	
	public static void say(NpcInstance npc, NpcString npcString, String... params)
	{
	  say(npc, Config.CHAT_RANGE, npcString, params);
	}
	

	public static void shout(NpcInstance activeChar, NpcSay cs)
	{
		int rx = MapUtils.regionX(activeChar);
		int ry = MapUtils.regionY(activeChar);

		for(Player player : GameObjectsStorage.getAllPlayers())
		{
			GameObject obj = (player.getVisibleObject(0)); //FIXME
			
			if(obj == null)
				obj = player;

			if(activeChar.getReflection() != obj.getReflection())
				continue;

			int tx = MapUtils.regionX(obj) - rx;
			int ty = MapUtils.regionY(obj) - ry;

			if (tx*tx + ty*ty <= Config.SHOUT_OFFSET || activeChar.isInRangeZ(obj, Config.CHAT_RANGE))
				player.sendPacket(cs);
		}
	}
	
	public static void shout(NpcInstance activeChar, NpcString npcString, String... params)
	{
	  shout(activeChar, new NpcSay(activeChar, ChatType.NPC_SHOUT, npcString, params));
	}
}
