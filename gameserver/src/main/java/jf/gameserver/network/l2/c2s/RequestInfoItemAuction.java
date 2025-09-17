package jf.gameserver.network.l2.c2s;

import jf.gameserver.instancemanager.itemauction.ItemAuction;
import jf.gameserver.instancemanager.itemauction.ItemAuctionInstance;
import jf.gameserver.instancemanager.itemauction.ItemAuctionManager;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Player;
import jf.gameserver.model.instances.ItemAuctionBrokerInstance;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.network.l2.s2c.ExItemAuctionInfo;

/**
 * @author n0nam3
 */
public final class RequestInfoItemAuction extends L2GameClientPacket
{
	private int _instanceId;

	@Override
	protected final void readImpl()
	{
		_instanceId = readD();
	}

	@Override
	protected final void runImpl()
	{
		final Player activeChar = getClient().getActiveChar();
		if(activeChar == null)
			return;

		NpcInstance npc = activeChar.getLastNpc();
		if(npc == null || !activeChar.checkInteractionDistance(npc) || !(npc instanceof ItemAuctionBrokerInstance))
			return;

		ItemAuctionBrokerInstance broker = (ItemAuctionBrokerInstance) npc;
		if(broker.getAuctionInstanceId() != _instanceId)
			return;

		activeChar.getAndSetLastItemAuctionRequest();

		final ItemAuctionInstance instance = ItemAuctionManager.getInstance().getManagerInstance(_instanceId);
		if(instance == null)
			return;

		final ItemAuction auction = instance.getCurrentAuction();
		if(auction == null)
			return;

		activeChar.sendPacket(new ExItemAuctionInfo(true, auction, instance.getNextAuction()));
	}
}