package jf.gameserver.ai;

import java.util.ArrayList;
import java.util.Collection;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import jf.commons.util.Rnd;
import jf.gameserver.Config;
import jf.gameserver.data.RecipeLoader;
import jf.gameserver.data.xml.holder.RecipeHolder;
import jf.gameserver.data.xml.holder.ItemHolder;
import jf.gameserver.model.instances.StaticObjectInstance;
import jf.gameserver.model.items.ManufactureItem;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.s2c.RecipeShopMsg;
import jf.gameserver.network.l2.s2c.L2GameServerPacket;
import jf.gameserver.scripts.VarPublic;
import jf.gameserver.tables.RecipeItem;
import jf.gameserver.tables.RecipeGroup;
import jf.gameserver.templates.item.RecipeTemplate;
import jf.gameserver.templates.item.ItemTemplate;
import jf.gameserver.utils.Location;
import jf.gameserver.utils.TradeHelper;

public class FakePCManufacturer {
    private final RecipeLoader recipeLoader = new RecipeLoader();
    private List<ManufactureItem> _manufactureItems = new ArrayList<>();

    public List<ManufactureItem> getManufactureItems() {
        return _manufactureItems;
    }

    public void setManufactureItems(final List<ManufactureItem> manufactureItems) {
        _manufactureItems = manufactureItems;
    }

    public void addManufactureItem(final ManufactureItem manufactureItem) {
        _manufactureItems.add(manufactureItem);
    }

    public void removeManufactureItem(final ManufactureItem manufactureItem) {
        _manufactureItems.remove(manufactureItem);
    }

    public void startManufacturing(final Player manufacturer) {
        if (manufacturer == null ||!canStartManufacturing(manufacturer)) {
            return;
        }

        adjustPlayerState(manufacturer);
        setRndManufactureItems(manufacturer, Config.MAX_PVTCRAFT_SLOTS);

        List<ManufactureItem> createList = new CopyOnWriteArrayList<>();
        StringBuilder sb = new StringBuilder();

        for (ManufactureItem create : _manufactureItems) {
            int recipeId = create.getRecipeId();
            Object[] result = recipeLoader.getNameAndItemId(recipeId);
            sb.append(result[0]).append(" ");
            int itemId = (int) result[1];
            ItemTemplate item = ItemHolder.getInstance().getTemplate(itemId);
            long price = (long) (item.getReferencePrice() * Math.max(0.1, 0.3));

            if (!manufacturer.findRecipe(recipeId)) {
                RecipeTemplate recipe = RecipeHolder.getInstance().getRecipeByRecipeId(recipeId);
                manufacturer.registerRecipe(recipe, false);
            }

            createList.add(new ManufactureItem(recipeId, price));
        }

        if (!createList.isEmpty()) {
            updatePlayerManufactureInfo(manufacturer, createList, sb.toString());
            handleManufactureLocation(manufacturer);
        }
    }

    private boolean canStartManufacturing(Player manufacturer) {
        return TradeHelper.checksIfCanOpenStore(manufacturer, 5)
                && manufacturer.isOnline()
                &&!manufacturer.isInOfflineMode()
                &&!manufacturer.isInParty()
                &&!manufacturer.isInStoreMode();
    }

    private void adjustPlayerState(Player manufacturer) {
        if (manufacturer.isMounted()) {
            manufacturer.setMount(0, 0, 0);
        }
        if (manufacturer.getTransformation() != 0) {
            manufacturer.setTransformation(0);
        }
        if (!manufacturer.isInPeaceZone()) {
            manufacturer.teleToClosestTown();
        }
    }

    private void updatePlayerManufactureInfo(Player manufacturer, List<ManufactureItem> createList, String manufactureName) {
        manufacturer.setCreateList(createList);
        manufacturer.setManufactureName(manufactureName);
        manufacturer.setPrivateStoreType(Player.STORE_PRIVATE_MANUFACTURE);
        if (!manufacturer.isFakePlayer()) {
            manufacturer.saveTradeList();
        }
        manufacturer.broadcastPacket(new RecipeShopMsg(manufacturer));
        manufacturer.sitDown(null);
        manufacturer.broadcastCharInfo();
    }

    private void handleManufactureLocation(Player manufacturer) {
        if (VarPublic.manufactureLoc != null &&!VarPublic.manufactureLoc.isEmpty()) {
            synchronized (VarPublic.manufactureLoc) {
                List<Location> loc = new ArrayList<>(VarPublic.manufactureLoc);
                Location location = Rnd.get(loc);
                if (location != null) {
                    manufacturer.teleToLocation(location);
                    manufacturer.setPKCLocation(location);
                    manufacturer.setInPKCZone(true);
                    VarPublic.manufactureLoc.remove(location);
                }
            }
        }
    }

    public void stopManufacturing(final Player manufacturer) {
        if (manufacturer == null) {
            return;
        }
        manufacturer.setCreateList(null);
        manufacturer.saveTradeList();
        manufacturer.setPrivateStoreType(Player.STORE_PRIVATE_NONE);
        manufacturer.broadcastPacket(new RecipeShopMsg(manufacturer));
        manufacturer.standUp();
        manufacturer.broadcastCharInfo();
    }

    public void clearManufactureItems() {
        _manufactureItems.clear();
    }

    public boolean isManufacturing() {
        return !_manufactureItems.isEmpty();
    }

    public int getManufactureItemCount() {
        return _manufactureItems.size();
    }

    public void setRndManufactureItems(Player player, int count) {
        _manufactureItems.clear();
        Set<Integer> generatedNumbers = new HashSet<>();

        synchronized (VarPublic.recipeGroups) {
            List<RecipeGroup> recipeGroups = new ArrayList<>(VarPublic.recipeGroups);
            for (RecipeGroup recipeGroup : recipeGroups) {
                List<RecipeItem> recipeItems = recipeGroup.getItems();
                for (RecipeItem recipeItem : recipeItems) {
                    int recipe = recipeItem.getRecipe();
                    int itemId = recipeItem.getItem();
                    ItemTemplate item = ItemHolder.getInstance().getTemplate(itemId);
                    ItemTemplate.Grade grade = item.getItemGrade();

                    if (isValidRecipe(player, item, grade)) {
                        generatedNumbers.add(recipe);
                    }
                }

                if (!generatedNumbers.isEmpty()) {
                    VarPublic.recipeGroups.remove(recipeGroup);
                    player.set_MSGroups(recipeGroup);
                    addManufactureItems(generatedNumbers);
                    return;
                }
            }
        }

        for (int i = 0; i < count; i++) {
            int randomNumber = Rnd.get(1, 1000);
            RecipeTemplate recipe2 = RecipeHolder.getInstance().getRecipeByRecipeId(randomNumber);
            if (recipe2 != null &&!recipe2.isCommon()) {
                Object[] result = recipeLoader.getNameAndItemId(randomNumber);
                int itemId2 = (int) result[1];
                ItemTemplate item2 = ItemHolder.getInstance().getTemplate(itemId2);
                ItemTemplate.Grade grade2 = item2.getItemGrade();

                if (isValidRecipe(player, item2, grade2)) {
                    generatedNumbers.add(randomNumber);
                }
            }
        }

        addManufactureItems(generatedNumbers);
    }

    private boolean isValidRecipe(Player player, ItemTemplate item, ItemTemplate.Grade grade) {
        return conditions(item) && grade != ItemTemplate.Grade.NONE && isValidGradeForLevel(player, grade);
    }

    private boolean isValidGradeForLevel(Player player, ItemTemplate.Grade grade) {
        int level = player.getLevel();
        switch (grade) {
            case D:
                return level >= 20 && level <= 39;
            case C:
                return level >= 40 && level <= 51;
            case B:
                return level >= 52 && level <= 60;
            case A:
                return level >= 61 && level <= 75;
            case S80:
                return level >= 76 && level <= 79;
            case S84:
                return level >= 80 && level <= 85;
            default:
                return false;
        }
    }

    private void addManufactureItems(Set<Integer> generatedNumbers) {
        for (int number : generatedNumbers) {
            _manufactureItems.add(new ManufactureItem(number, 0L));
        }
    }

    private boolean conditions(final ItemTemplate item) {
        return item.isWeapon() || item.isArmor() || item.isAccessory();
    }
}