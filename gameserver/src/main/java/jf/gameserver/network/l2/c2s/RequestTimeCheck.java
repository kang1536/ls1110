package jf.gameserver.network.l2.c2s;

/**
 * Created by JDSoft on 25.03.2017.
 */

public class RequestTimeCheck extends L2GameClientPacket
{
	private int unk, unk2;

	/**
	 * format: dd
	 */
	@Override
	protected void readImpl()
	{
		System.out.println(getType() + " :: " + unk + " :: " + unk2 + " :: ");
	}

	@Override
	protected void runImpl()
	{
		unk = readD();
		unk2 = readD();
	}
}