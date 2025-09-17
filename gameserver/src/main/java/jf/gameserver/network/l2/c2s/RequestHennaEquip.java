package jf.gameserver.network.l2.c2s;

import jf.gameserver.cache.Msg;
import jf.gameserver.data.xml.holder.HennaHolder;
import jf.gameserver.templates.Henna;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.utils.Log;

public class RequestHennaEquip extends L2GameClientPacket
{
	private int _symbolId;

	/**
	 * packet type id 0x6F
	 * format:		cd
	 */
	@Override
	protected void readImpl()
	{
		_symbolId = readD();
	}

	@Override
	protected void runImpl()
	{
		Player player = getClient().getActiveChar();
		if(player == null)
			return;

		Henna temp = HennaHolder.getInstance().getHenna(_symbolId);
		if(temp == null || !temp.isForThisClass(player))
		{
			player.sendPacket(Msg.THE_SYMBOL_CANNOT_BE_DRAWN);
			return;
		}

		long adena = player.getAdena();
		long countDye = player.getInventory().getCountOf(temp.getDyeId());

		if(countDye >= temp.getDrawCount() && adena >= temp.getPrice())
		{
			if (player.consumeItem(temp.getDyeId(), temp.getDrawCount()) && player.reduceAdena(temp.getPrice()))
			{
				player.sendPacket(SystemMsg.THE_SYMBOL_HAS_BEEN_ADDED);
				player.addHenna(temp);
				Log.LogEvent(player.getName(), "Henna", "AddHena", "Added hena: "+_symbolId+"");
			}
		}
		else
			player.sendPacket(SystemMsg.THE_SYMBOL_CANNOT_BE_DRAWN);
	}
}