package jf.gameserver.network.authcomm.as2gs;

import jf.gameserver.network.authcomm.AuthServerCommunication;
import jf.gameserver.network.authcomm.ReceivablePacket;
import jf.gameserver.network.authcomm.gs2as.PingResponse;

public class PingRequest extends ReceivablePacket
{
	@Override
	public void readImpl()
	{

	}

	@Override
	protected void runImpl()
	{
		AuthServerCommunication.getInstance().sendPacket(new PingResponse());
	}
}