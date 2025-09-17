package jf.gameserver.network.l2.s2c;

/**
 * Created by JDSoft on 03.04.2017.
 */


public class ExShowPetitionHtml extends L2GameServerPacket
{
	private final int _id;
	private final String _html;

	public ExShowPetitionHtml(final int id, final String html)
	{
		_html = html;
		_id = id;
	}

	@Override
	protected void writeImpl()
	{
		writeEx(0xB1);
		writeD(_id);
		writeS(_html);
	}
}