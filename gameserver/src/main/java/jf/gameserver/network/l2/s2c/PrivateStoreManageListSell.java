package jf.gameserver.network.l2.s2c;

import java.util.ArrayList;
import java.util.List;

import jf.commons.util.Rnd;
import jf.gameserver.model.Player;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.items.TradeItem;
import jf.gameserver.scripts.VarPublic;
import jf.gameserver.templates.item.ItemTemplate;
import jf.gameserver.utils.ItemFunctions;
import jf.gameserver.utils.Location;

public class PrivateStoreManageListSell extends L2GameServerPacket
{
	private int _sellerId;
	private long _adena;
	private boolean _package;
	private List<TradeItem> _sellList;
	private List<TradeItem> _sellList0;

	/**
	 * Окно управления личным магазином продажи
	 * @param seller
	 */
	public PrivateStoreManageListSell(Player seller, boolean pkg)
	{
		_sellerId = seller.getObjectId();
		_adena = seller.getAdena();
		_package = pkg;
		_sellList0 = seller.getSellList(_package);
		_sellList = new ArrayList<TradeItem>();
		
        if (_sellList0 == null) 
		{
            _sellList0 = new ArrayList<TradeItem>();
        }		

		// Проверяем список вещей в инвентаре, если вещь остутствует - убираем из списка продажи
		for(TradeItem si : _sellList0)
		{
			if(si.getCount() <= 0)
			{
				_sellList0.remove(si);
				continue;
			}

			ItemInstance item = seller.getInventory().getItemByObjectId(si.getObjectId());
			if(item == null)
				//вещь недоступна, пробуем найти такую же по itemId
				item = seller.getInventory().getItemByItemId(si.getItemId());

			if(item == null || !item.canBeTraded(seller) || item.getItemId() == ItemTemplate.ITEM_ID_ADENA)
			{
				_sellList0.remove(si);
				continue;
			}

			//корректируем количество
			si.setCount(Math.min(item.getCount(), si.getCount()));
		}

		ItemInstance[] items = seller.getInventory().getItems();
		// Проверяем список вещей в инвентаре, если вещь остутствует в списке продажи, добавляем в список доступных для продажи
		loop: for(ItemInstance item : items)
			if(item.canBeTraded(seller) && item.getItemId() != ItemTemplate.ITEM_ID_ADENA)
			{				
				for(TradeItem si : _sellList0)
					if(si.getObjectId() == item.getObjectId())
					{
						if(si.getCount() == item.getCount())
							continue loop;
						// Показывает остаток вещей для продажи
						TradeItem ti = new TradeItem(item);
						ti.setCount(item.getCount() - si.getCount());
						_sellList.add(ti);
						continue loop;
					}
				_sellList.add(new TradeItem(item));
			}
	}
	
    public void stopPrivateSellerStore(Player seller) 
	{
        final List<TradeItem> sellList0 = seller.getSellList(_package);
        if (sellList0.isEmpty() && seller.isFakePlayer()) 
		{
            seller.standUp();
        }
    }
    
    public TradeItem addSellItem(Player seller, int itemId, int count) 
	{
        if (count < 1) 
		{
            return null;
        }
		
        ItemFunctions.addItem(seller, itemId, count, false);
        final ItemInstance sellItem = seller.getInventory().getItemByItemId(itemId);
        final TradeItem ti = new TradeItem(sellItem);
        ti.setCount(sellItem.getCount());
        ti.setOwnersPrice(sellItem.getReferencePrice() - sellItem.getReferencePrice() / 10);
        ti.setReferencePrice(ti.getReferencePrice());
        return ti;
    }
    
    public void startPrivateSellStore(Player seller, List<TradeItem> itemList) 
	{
        if (!itemList.isEmpty()) 
		{
            final StringBuilder storeName = new StringBuilder();
            for (TradeItem item : itemList) 
			{
                if (item != null) 
				{
                    storeName.append(item.getItem().getName()).append(".");
                }
            }
            seller.setSellStoreName(storeName.toString());
            seller.setSellList(_package, itemList);
            if (!seller.isFakePlayer()) 
			{
                seller.saveTradeList();
            }
            seller.setPrivateStoreType(_package ? Player.STORE_PRIVATE_SELL_PACKAGE : Player.STORE_PRIVATE_SELL);
            seller.broadcastPacket(new PrivateStoreMsgSell(seller));
            seller.sitDown(null);
            seller.broadcastCharInfo();
            if (VarPublic.manufactureLoc != null && !VarPublic.manufactureLoc.isEmpty()) 
			{
                synchronized (VarPublic.manufactureLoc) 
				{
                    final List<Location> loc = new ArrayList<Location>(VarPublic.manufactureLoc);
                    final Location location = Rnd.get(loc);
                    if (location != null) 
					{
                        seller.teleToLocation(location);
                        seller.setPKCLocation(location);
                        seller.setInPKCZone(true);
                        VarPublic.manufactureLoc.remove(location);
                        seller.sitDown(null);
                    }
                }
            }			
        }
    }	

	@Override
	protected final void writeImpl()
	{
		writeC(0xA0);
		//section 1
		writeD(_sellerId);
		writeD(_package ? 1 : 0);
		writeQ(_adena);

		//Список имеющихся вещей
		writeD(_sellList.size());
		for(TradeItem si : _sellList)
		{
			writeItemInfo(si);
			writeQ(si.getStorePrice());
		}

		//Список вещей уже поставленых на продажу
		writeD(_sellList0.size());
		for(TradeItem si : _sellList0)
		{
			writeItemInfo(si);
			writeQ(si.getOwnersPrice());
			writeQ(si.getStorePrice());
		}
	}
}