package jf.gameserver.network.l2.s2c;

/**
 * @author: Kolobrodik
 * @date: 23:37/28.02.12
 * @description: Пакет для запроса пинга к серверу ???
 */
public class NetPing extends L2GameServerPacket
{
	private int _kID;

	public NetPing(int kID)
	{
		_kID = kID;
	}

	@Override
	protected void writeImpl()
	{
		writeC(0xd9);
		writeD(_kID);
	}
}
