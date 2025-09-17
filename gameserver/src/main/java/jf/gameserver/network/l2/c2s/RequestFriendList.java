package jf.gameserver.network.l2.c2s;

import java.util.Map;

import jf.gameserver.cache.Msg;
import jf.gameserver.model.actor.instances.player.Friend;
import jf.gameserver.model.Player;
import jf.gameserver.model.World;
import jf.gameserver.network.l2.s2c.SystemMessage;

public class RequestFriendList extends L2GameClientPacket
{
	@Override
	protected void readImpl()
	{}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		if(activeChar == null)
			return;

		activeChar.sendPacket(Msg._FRIENDS_LIST_);
		for(Friend friend : activeChar.getFriendList().valueCollection())
		{
			Player player = friend.getPlayer();
			if(player != null)
				activeChar.sendPacket(new SystemMessage(SystemMessage.S1_CURRENTLY_ONLINE).addName(player));
			else
				activeChar.sendPacket(new SystemMessage(SystemMessage.S1_CURRENTLY_OFFLINE).addString(friend.getName()));
		}
		activeChar.sendPacket(Msg.__EQUALS__);
	}
}