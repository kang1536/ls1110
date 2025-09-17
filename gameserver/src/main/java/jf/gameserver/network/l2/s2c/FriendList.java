package jf.gameserver.network.l2.s2c;

import jf.gameserver.model.Player;
import jf.gameserver.model.actor.instances.player.Friend;

/**
 * @author jfort
 */
public class FriendList extends L2GameServerPacket
{
	private Friend[] _friends;

	public FriendList(Player player)
	{
		_friends = player.getFriendList().values();
	}

	@Override
	protected void writeImpl()
	{
		writeC(0x58);
		writeD(_friends.length);
		for(Friend f : _friends)
		{
			writeD(f.getObjectId());
			writeS(f.getName());
			writeD(f.isOnline());
			writeD(f.isOnline() ? f.getObjectId() : 0);
			writeD(f.getLevel());
			writeD(f.getClassId());
		}
	}
}
