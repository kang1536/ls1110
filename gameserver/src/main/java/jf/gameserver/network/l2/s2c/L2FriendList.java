package jf.gameserver.network.l2.s2c;

import jf.gameserver.model.Player;
import jf.gameserver.model.actor.instances.player.Friend;

/**
 * @author jfort
 */
public class L2FriendList extends L2GameServerPacket
{
	private Friend[] _friends;

	public L2FriendList(Player player)
	{
		_friends = player.getFriendList().values();
	}

	@Override
	protected final void writeImpl()
	{
		writeC(0x75);
		writeD(_friends.length);
		for(Friend f : _friends)
		{
			writeD(f.getObjectId());
			writeS(f.getName());
			writeD(f.isOnline());
			writeD(f.isOnline() ? f.getObjectId() : 0);
		}
	}
}