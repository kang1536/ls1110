package l2s.gameserver.network.authcomm.gs2as;

import l2s.gameserver.network.authcomm.SendablePacket;

public class AddAccountPoints extends SendablePacket
{
	private String account;
	private int count;

	public AddAccountPoints(String account, int count)
	{
		this.account = account;
		this.count = count;
	}

	protected void writeImpl()
	{
		writeC(0x13);
		writeS(account);
		writeD(count);
	}
}