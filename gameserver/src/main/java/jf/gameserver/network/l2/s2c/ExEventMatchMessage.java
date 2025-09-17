package jf.gameserver.network.l2.s2c;

/**
 * Created by JDSoft on 03.04.2017.
 */

public class ExEventMatchMessage extends L2GameServerPacket
{
	private int _type;
	private String _message;

	/**
	 * Create an event match message.
	 * @param type 0 - gm, 1 - finish, 2 - start, 3 - game over, 4 - 1, 5 - 2, 6 - 3, 7 - 4, 8 - 5
	 * @param message to show, only when type is 0 - gm
	 */
	public ExEventMatchMessage(int type, String message)
	{
		_type = type;
		_message = message;
	}

	@Override
	protected void writeImpl()
	{
		writeEx(0x0F);
		writeC(_type);
		writeS(_message);
	}
}