package jf.gameserver.network.l2.c2s;

import jf.gameserver.model.Player;
import jf.gameserver.network.l2.s2c.ExGetBookMarkInfo;
import jf.gameserver.network.l2.s2c.ShortCutInit;

public class RequestBookMarkSlotInfo extends L2GameClientPacket
{
	@Override
	protected void readImpl()
	{
		//just trigger
	}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		activeChar.sendPacket(new ExGetBookMarkInfo(activeChar));
		activeChar.sendPacket(new ShortCutInit(activeChar));
	}
}