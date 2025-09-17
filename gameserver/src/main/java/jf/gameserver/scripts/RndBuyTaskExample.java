package jf.gameserver.scripts;

import java.util.Collection;
import java.util.Collections;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import jf.commons.util.Rnd;
import jf.gameserver.Announcements;
import jf.gameserver.Config;
import jf.gameserver.data.BuffereReaderFile;
import jf.gameserver.data.XmlReader;
import jf.gameserver.model.base.Element;
import jf.gameserver.model.entity.auction.Auction;
import jf.gameserver.model.entity.auction.AuctionManager;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.items.Inventory;
import jf.gameserver.model.Playable;
import jf.gameserver.model.Player;
import jf.gameserver.templates.item.ItemTemplate;
import jf.gameserver.templates.item.EtcItemTemplate;
import jf.gameserver.utils.ItemFunctions;


public class RndBuyTaskExample
{
    private static final List<Integer> itemIdAndCount = XmlReader.readXmlFile("data\\recipes\\recipes.xml");
    private static final List<Integer> Other = BuffereReaderFile.findItemDescription("data\\string\\itemname\\Other.list");
    private static final List<Integer> ShirtBelt = BuffereReaderFile.findItemDescription("data\\string\\itemname\\ShirtBelt.list");
    private static final List<Integer>  S80AS = BuffereReaderFile.findItemDescription("data\\string\\itemname\\S80AS.list");
    private static final List<Integer> S84AS = BuffereReaderFile.findItemDescription("data\\string\\itemname\\S84AS.list");
    private static RndBuyTaskExample _instance;
	  
    public static RndBuyTaskExample getInstance() 
	{
        if (_instance == null) 
		{			
            _instance = new RndBuyTaskExample();
        }
        return _instance;
    }
    
    public void start(final int reward, final int notReward) 
	{
        final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        final Runnable task = () -> 
		{
            final Iterable<Player> playersIterable = GameObjectsStorage.getAllPlayersForIterate();
            final List<Player> players = StreamSupport.stream(playersIterable.spliterator(), false).collect(Collectors.toList());
            Collections.shuffle(players);
            for (Player player : players)
			{
                if (player == null) 
				{
                    continue;
                }
                else if (!player.isOnline()) 
				{
                    continue;
                }
                else if (player.isInOfflineMode()) 
				{
                    continue;
                }
                else if (!player.isFakePlayer()) 
				{
                    continue;
                }
                else {
                    if (player.isFakePlayer()) 
					{
                        player.randomBuyPlayerAuctionItem();
                    }
                    if (player.getLevel() < 40) 
					{
                        continue;
                    }
                    else 
					{
                        final Collection<Auction> playerAuction = AuctionManager.getInstance().getMyAuctions(player);
                        if (!playerAuction.isEmpty()) 
						{
                            player.RandomBuyAuctionItem();
                        }
                        else 
						{
                            if (player.getLevel() >= 40 && player.getLevel() < 76) 
							{
                                final int random = Rnd.get(1, 3);
                                if (random == 1) 
								{
                                    addNewAuction0(player, RndBuyTaskExample.itemIdAndCount);
                                }
                                else if (random == 2) 
								{
                                    addNewAuction0(player, RndBuyTaskExample.Other);
                                }
                                else 
								{
                                    addNewAuction0(player, RndBuyTaskExample.ShirtBelt);
                                }
                            }
                            if (player.getLevel() >= 80 && player.getLevel() < 84) 
							{
                                addNewAuction(player, RndBuyTaskExample.S80AS);
                            }
                            if (player.getLevel() >= 84) 
							{
                                addNewAuction(player, RndBuyTaskExample.S84AS);
                                break;
                            }
                            else 
							{
                                break;
                            }
                        }
                    }
                }
            }
            return;
        };
        scheduler.scheduleAtFixedRate(task, reward, notReward, TimeUnit.SECONDS);
    }
    
    private void addNewAuction0(final Player player, final List<Integer> items) 
	{
		
        if (items != null && !items.isEmpty()) 
		{
            final int itemId = items.get(0);
            ItemFunctions.addItem(player, itemId, 1L, false);
            final Inventory inventory = player.getInventory();
            final ItemInstance[] items2 = inventory.getItems();
            final int length = items2.length;
            int j = 0;
            while (j < length) 
			{
                final ItemInstance item = items2[j];
                if (item.getItemId() == itemId && !player.checkItemInAuctions(item)) 
				{
                    long Price = (long)(item.getReferencePrice() * Math.max(0.5, 1.5));
                    if (Price <= 0L || !item.getTemplate().isSellable() || !item.getTemplate().isTradeable()) 
					{
                        break;
                    }
                    if (item.getItemType() == EtcItemTemplate.EtcItemType.POTION) 
					{
                        item.setCount(Rnd.get(10, 100));
                    }
                    if (item.getItemClass() == ItemTemplate.ItemClass.MISC) 
					{
                        item.setCount(Rnd.get(5, 20));
                    }
                    if (item.getItemType() == EtcItemTemplate.EtcItemType.MATERIAL || item.getItemClass() == ItemTemplate.ItemClass.CONSUMABLE) 
					{
                        if (items.get(1) < 10) 
						{
                            item.setCount(Rnd.get(10, 50));
                        }
                        else 
						{
                            item.setCount(items.get(1));
                        }
                    }
                    if (player.getLevel() >= getItemLevel(item)) 
					{
                        if ((item.isWeapon() || item.isArmor() || item.isAccessory()) && !item.getName().contains("封印")) 
						{
                            int enchant = 0;
                            Price = item.getReferencePrice();
                            for (int i = 0; i <= Config.FakePcItemsEnchantMax; i++) 
							{
                                if (Rnd.chance(Config.FakePcItemsEnchantChance)) 
								{
                                    enchant++;
                                }
                            }
                            if (enchant < Config.FakePcItemsEnchantMin) 
							{
                                enchant = Config.FakePcItemsEnchantMin;
                            }
                            item.setEnchantLevel(enchant);
                            Price += Price * enchant / 16L;
                            if (getItemLevel(item) >= 76) 
							{
                                if (item.isArmor()) {
                                    for (int i = 0; i < 3; i++) 
									{
                                        enchant = Rnd.get(60, 120);
                                        if (Rnd.chance(80)) {
                                            item.setAttributeElement(setEnchant(Rnd.get(0, 5)), enchant);
                                            Price += Price * enchant / 180L;
                                        }
                                    }
                                }
                                if (item.isWeapon()) 
								{
                                    enchant = Rnd.get(120, 300);
                                    if (Rnd.chance(80)) 
									{
                                        item.setAttributeElement(setEnchant(Rnd.get(0, 5)), enchant);
                                        Price += Price * enchant / 420L;
                                        if (getItemLevel(item) >= 80 && Price < 100000000L) 
										{
                                            Price *= 10L;
                                        }
                                    }
                                }
                            }
                        }
                        Price *= Rnd.get(5, 10);
                        if (Price > 10000000000L) 
						{
                            Price /= 10L;
                        }
                        AuctionManager.getInstance().checkAndAddNewAuction(player, item, item.getCount(), Price);
                        Announcements.getInstance().announceToAll("玩家 " + player.getName() + ",在世界交易平台出售 " + item.getName() + " 价格为" + Price + "金币.");
                        break;
                    }
                    break;
                }
                else 
				{
                    j++;
                }
            }
        }
    }
    
    private Element setEnchant(final int element) 
	{
        switch (element) 
		{
            case 0: 
			{
                return Element.FIRE;
            }
            case 1: 
			{
                return Element.WATER;
            }
            case 2: 
			{
                return Element.WIND;
            }
            case 3: 
			{
                return Element.EARTH;
            }
            case 4: 
			{
                return Element.HOLY;
            }
            case 5: 
			{
                return Element.UNHOLY;
            }
            default: 
			{
                return Element.NONE;
            }
        }
    }
    
    private int getItemLevel(final ItemInstance item) 
	{
        switch (item.getCrystalType()) 
		{
            case NONE: 
			{
                return 0;
            }
            case D: {
                return 20;
            }
            case C: {
                return 40;
            }
            case B: {
                return 52;
            }
            case A: {
                return 61;
            }
            case S: {
                return 76;
            }
            case S80:
            case S84: {
                return 80;
            }
            default: {
                return -1;
            }
        }
    }
    
    private void addNewAuction(final Player player, final List<Integer> items)
	{
        if (items != null && !items.isEmpty()) 
		{
            final int itemId = (int)Rnd.get(items);
            ItemFunctions.addItem(player, itemId, 1L, false);
            final Inventory inventory = player.getInventory();
            final ItemInstance[] items2 = inventory.getItems();
            final int length = items2.length;
            int j = 0;
            while (j < length) 
			{
                final ItemInstance item = items2[j];
                if (item.getItemId() == itemId && !player.checkItemInAuctions(item)) 
				{
                    long Price = (long)(item.getReferencePrice() * Math.max(0.5, 1.5));
                    if (Price <= 0L || !item.getTemplate().isSellable() || !item.getTemplate().isTradeable()) 
					{
                        break;
                    }
                    if (item.getName().contains("药水")) 
					{
                        item.setCount(Rnd.get(10, 50));
                    }
                    if (item.getName().contains("生命之石") || item.getName().contains("装饰用") || item.getName().contains("染料") || item.getName().contains("武器强化") || item.getName().contains("防具强化")) 
					{
                        item.setCount(Rnd.get(5, 10));
                    }
                    if (player.getLevel() >= getItemLevel(item)) 
					{
                        if ((item.isWeapon() || item.isArmor() || item.isAccessory()) && !item.getName().contains("封印")) 
						{
                            int enchant = 0;
                            Price = item.getReferencePrice();
                            for (int i = 0; i <= Config.FakePcItemsEnchantMax; i++) 
							{
                                if (Rnd.chance(Config.FakePcItemsEnchantChance)) 
								{
                                    enchant++;
                                }
                            }
                            if (enchant < Config.FakePcItemsEnchantMin) 
							{
                                enchant = Config.FakePcItemsEnchantMin;
                            }
                            item.setEnchantLevel(enchant);
                            Price += Price * enchant / 16L;
                            if (getItemLevel(item) >= 76) 
							{
                                if (item.isArmor()) 
								{
                                    for (int i = 0; i < 3; i++) 
									{
                                        enchant = Rnd.get(60, 120);
                                        if (Rnd.chance(80)) 
										{
                                            item.setAttributeElement(setEnchant(Rnd.get(0, 5)), enchant);
                                            Price += Price * enchant / 180L;
                                        }
                                    }
                                }
                                if (item.isWeapon()) 
								{
                                    enchant = Rnd.get(120, 300);
                                    if (Rnd.chance(80)) 
									{
                                        item.setAttributeElement(setEnchant(Rnd.get(0, 5)), enchant);
                                        Price += Price * enchant / 420L;
                                        if (getItemLevel(item) >= 80 && Price < 100000000L) 
										{
                                            Price *= 10L;
                                        }
                                    }
                                }
                            }
                        }
                        Price *= Rnd.get(5, 10);
                        if (Price > 10000000000L)
						{
                            Price /= 10L;
                        }
                        AuctionManager.getInstance().checkAndAddNewAuction(player, item, item.getCount(), Price);
                        Announcements.getInstance().announceToAll("玩家 " + player.getName() + ",在世界交易平台出售 " + item.getName() + " 价格为" + Price + "金币.");
                        break;
                    }
                    break;
                }
                else 
				{
                    j++;
                }
            }
        }
    }
}
