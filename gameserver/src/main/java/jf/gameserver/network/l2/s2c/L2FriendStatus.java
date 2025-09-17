package jf.gameserver.network.l2.s2c;

import jf.gameserver.model.actor.instances.player.Friend;

/**
 * @author jfort
**/
public class L2FriendStatus extends L2GameServerPacket
{
	private final Friend _friend;
	private final boolean _login;

	public L2FriendStatus(Friend friend, boolean login)
	{
		_friend = friend;
		_login = login;
	}

	@Override
	protected final void writeImpl()
	{
		writeC(0x77);
		writeD(_login);
		writeS(_friend.getName());
		if(!_login)
			writeD(_friend.getObjectId());
	}
}