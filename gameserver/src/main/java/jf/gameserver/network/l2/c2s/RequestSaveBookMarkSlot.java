package jf.gameserver.network.l2.c2s;

import jf.gameserver.model.Player;
import jf.gameserver.network.l2.s2c.ExGetBookMarkInfo;
import jf.gameserver.network.l2.s2c.ShortCutInit;

/**
 * SdS
 */
public class RequestSaveBookMarkSlot extends L2GameClientPacket
{
	private String name, acronym;
	private int icon;

	@Override
	protected void readImpl()
	{
		name = readS(32);
		icon = readD();
		acronym = readS(4);
	}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		if(activeChar != null && activeChar.bookmarks.add(name, acronym, icon))
			activeChar.sendPacket(new ExGetBookMarkInfo(activeChar));
			activeChar.sendPacket(new ShortCutInit(activeChar));
	}
}