package jf.gameserver.network.l2.c2s;

import jf.gameserver.model.Player;
import jf.gameserver.network.l2.s2c.ExUISetting;

public class RequestKeyMapping extends L2GameClientPacket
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
		
		activeChar.sendPacket(new ExUISetting(activeChar));
	}
}