package jf.gameserver.network.l2.c2s;

import jf.gameserver.model.Player;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.utils.ItemFunctions;

public class UseItem extends L2GameClientPacket
{
	private int _objectId;
	private boolean _ctrlPressed;

	@Override
	protected void readImpl()
	{
		_objectId = readD();
		_ctrlPressed = readD() == 1;
	}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		if(activeChar == null)
			return;

		activeChar.setActive();

		activeChar.getInventory().writeLock();
		try
		{
			ItemInstance item = activeChar.getInventory().getItemByObjectId(_objectId);
			if(item == null)
			{
				activeChar.sendActionFailed();
				return;
			}
			ItemFunctions.useItem(activeChar, item, _ctrlPressed, true);
		}
		finally
		{
			activeChar.getInventory().writeUnlock();
		}
	}
}