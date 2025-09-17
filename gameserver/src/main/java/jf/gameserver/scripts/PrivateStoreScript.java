package jf.gameserver.scripts;

import java.util.ArrayList;
import java.util.List;

import jf.commons.util.Rnd;
import jf.gameserver.Config;
import jf.gameserver.data.BuffereReaderFile;
import jf.gameserver.data.xml.holder.ItemHolder;
import jf.gameserver.model.Playable;
import jf.gameserver.model.Player;
import jf.gameserver.model.base.Element;
import jf.gameserver.model.base.Race;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.items.TradeItem;
import jf.gameserver.network.l2.s2c.PrivateStoreManageListSell;
import jf.gameserver.tables.RecipeGroup;
import jf.gameserver.tables.RecipeItem;
import jf.gameserver.templates.item.EtcItemTemplate;
import jf.gameserver.templates.item.ItemTemplate;
import jf.gameserver.utils.ItemFunctions;
import jf.gameserver.utils.TradeHelper;

public class PrivateStoreScript 
{

    public void stopSeller(final Player player) 
	{
        stopStore(player);
    }

    public void startSeller(Player player) 
	{
        if (!player.isOnline() || player.isInOfflineMode() || player.isInParty()) 
		{
            return;
        }
        if (!player.isInStoreMode() && player.getLevel() >= 20 && player.isInPeaceZone()) 
		{
            startStore(player);
        }
    }

    public void startStore(final Player player) 
	{
        if (TradeHelper.checksIfCanOpenStore(player, 1)) 
		{
            if (player.isMounted()) 
			{
                player.setMount(0, 0, 0);
            }
            if (player.getTransformation() != 0) 
			{
                player.setTransformation(0);
            }
            if (!player.isInPeaceZone()) 
			{
                player.teleToClosestTown();
            }
			
            List<TradeItem> sellItems = sellerItems(player);
            if (!sellItems.isEmpty()) 
			{
                PrivateStoreManageListSell pml = new PrivateStoreManageListSell(player, false);
                pml.startPrivateSellStore(player, sellItems);
            }
        }
    }

    public void stopStore(Player player) 
	{
        TradeHelper.addPartyStopPSS(player);
    }

    private List<TradeItem> sellerItems(Player player) 
	{
        List<TradeItem> sellItems = new ArrayList<>();
        int playerLevel = player.getLevel();

        synchronized (VarPublic.sellerGroups) 
		{
            for (RecipeGroup recipeGroup : new ArrayList<>(VarPublic.sellerGroups)) 
			{
                for (RecipeItem recipeItem : recipeGroup.getItems()) 
				{
                    int itemId = recipeItem.getItem();
                    ItemTemplate item = ItemHolder.getInstance().getTemplate(itemId);
                    ItemTemplate.Grade grade = item.getItemGrade();
                    int count = recipeItem.getCount();

                    if ((item.isArmor() || item.isWeapon() || item.isAccessory()) && isValidGradeForLevel(playerLevel, grade)) 
					{
                        TradeItem sellItem = addSellItem(player, itemId, count, true);
                        if (sellItem != null) 
						{
                            sellItems.add(sellItem);
                        }
                    } else if (playerLevel >= 20) 
					{
                        TradeItem sellItem = addSellItem(player, itemId, count, true);
                        if (sellItem != null) {
                            sellItems.add(sellItem);
                        }
                    }
                }
                if (!sellItems.isEmpty()) {
                    VarPublic.sellerGroups.remove(recipeGroup);
                    player.set_MSGroups(recipeGroup);
                    return sellItems;
                }
            }
        }

        int count2 = Rnd.get(2, 6);
        if (playerLevel > 20 && playerLevel < 76) 
		{
            for (int i = 0; i < count2; i++)
			{
                List<Integer> item2 = Rnd.get(VarPublic.sellerItemIdAndCounts);
                TradeItem sellItem2 = addSellItem(player, item2.get(0), item2.get(1), false);
                if (sellItem2 != null)
				{
                    sellItems.add(sellItem2);
                }
            }
        } 
		else if (playerLevel >= 76)
		{
            for (int i = 0; i < count2; i++) 
			{
                List<Integer> item2 = Rnd.get(VarPublic.sellerItemIdAndCounts80);
                TradeItem sellItem2 = addSellItem(player, item2.get(0), item2.get(1), false);
                if (sellItem2 != null) {
                    sellItems.add(sellItem2);
                }
            }
        }
        return sellItems;
    }

    private boolean isValidGradeForLevel(int playerLevel, ItemTemplate.Grade grade) {
        switch (grade) {
            case D:
                return playerLevel >= 20 && playerLevel <= 39;
            case C:
                return playerLevel >= 40 && playerLevel <= 51;
            case B:
                return playerLevel >= 52 && playerLevel <= 60;
            case A:
                return playerLevel >= 61 && playerLevel <= 75;
            case S:
                return playerLevel >= 76 && playerLevel <= 79;
            case S84:
            case S80:
                return playerLevel >= 80 && playerLevel <= 85;
            default:
                return false;
        }
    }

    private TradeItem addSellItem(Player seller, int itemId, int count, boolean customCount) {
        if (count < 1) {
            return null;
        }
        ItemFunctions.addItem(seller, itemId, count, false);
        ItemInstance item = seller.getInventory().getItemByItemId(itemId);
        long price = (long) (item.getReferencePrice() * Math.max(0.5, 1.5));

        if (price > 0 && item.getTemplate().isSellable() && item.getTemplate().isTradeable()) {
            setItemCount(item, count, customCount);

            if ((item.isWeapon() || item.isArmor() || item.isAccessory()) && !item.getName().contains("封印")) {
                int playerLevel = seller.getLevel();
                int itemLevel = getItemLevel(item);
                if (playerLevel >= itemLevel) {
                    int enchant = calculateEnchantment();
                    item.setEnchantLevel(enchant);
                    price += price * enchant / 16L;

                    if (itemLevel >= 76) {
                        if (item.isArmor()) {
                            for (int i = 0; i < 3; i++) {
                                int enchantValue = Rnd.get(60, 120);
                                if (Rnd.chance(80)) {
                                    item.setAttributeElement(setEnchant(Rnd.get(0, 5)), enchantValue);
                                    price += price * enchantValue / 180L;
                                }
                            }
                        }
                        if (item.isWeapon()) {
                            int enchantValue = Rnd.get(120, 300);
                            if (Rnd.chance(80)) {
                                item.setAttributeElement(setEnchant(Rnd.get(0, 5)), enchantValue);
                                price += price * enchantValue / 420L;
                                if (itemLevel >= 80 && price < 100000000L) {
                                    price *= 10L;
                                }
                            }
                        }
                    }
                }
                price *= Rnd.get(5, 10);
                if (price > 10000000000L) {
                    price /= 10L;
                }
            }

            TradeItem ti = new TradeItem(item);
            ti.setCount(item.getCount());
            ti.setOwnersPrice(price);
            ti.setReferencePrice(ti.getReferencePrice());
            return ti;
        }
        return null;
    }

    private void setItemCount(ItemInstance item, int count, boolean customCount) {
        if (item.getItemType() == EtcItemTemplate.EtcItemType.POTION) {
            item.setCount(customCount ? count : Rnd.get(100, 200));
        } else if (item.getItemClass() == ItemTemplate.ItemClass.MISC) {
            item.setCount(customCount ? count : Rnd.get(10, 20));
        } else if (item.getItemType() == EtcItemTemplate.EtcItemType.MATERIAL || item.getItemClass() == ItemTemplate.ItemClass.CONSUMABLE) {
            item.setCount(customCount ? count : (count < 10 ? Rnd.get(10, 50) : count));
        } else if (item.getName().contains("生命石") || item.getName().contains("装饰用")) {
            item.setCount(customCount ? count : Rnd.get(5, 10));
        } else if (item.getItemType() == EtcItemTemplate.EtcItemType.SHOT) {
            item.setCount(customCount ? count : Rnd.get(50000, 100000));
        } else {
            item.setCount(customCount ? count : Rnd.get(100, 150));
        }
    }

    private int calculateEnchantment() {
        int enchant = 0;
        for (int i = 0; i <= Config.FakePcItemsEnchantMax; i++) {
            if (Rnd.chance(Config.FakePcItemsEnchantChance)) {
                enchant++;
            }
        }
        return Math.max(enchant, Config.FakePcItemsEnchantMin);
    }

    private Element setEnchant(final int element) {
        switch (element) {
            case 0:
                return Element.FIRE;
            case 1:
                return Element.WATER;
            case 2:
                return Element.WIND;
            case 3:
                return Element.EARTH;
            case 4:
                return Element.HOLY;
            case 5:
                return Element.UNHOLY;
            default:
                return Element.NONE;
        }
    }

    private int getItemLevel(final ItemInstance item) {
        switch (item.getCrystalType()) {
            case NONE:
                return 0;
            case D:
                return 20;
            case C:
                return 40;
            case B:
                return 52;
            case A:
                return 61;
            case S:
                return 76;
            case S80:
            case S84:
                return 80;
            default:
                return -1;
        }
    }
}    