package jf.gameserver.model.entity.auction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import javolution.util.FastMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jf.commons.dbutils.DbUtils;
import jf.gameserver.Config;
import jf.gameserver.dao.ItemsDAO;
import jf.gameserver.data.xml.holder.HennaHolder;
import jf.gameserver.data.xml.holder.SoulCrystalHolder;
import jf.gameserver.database.DatabaseFactory;
import jf.gameserver.idfactory.IdFactory;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Player;
import jf.gameserver.model.items.AuctionStorage;
import jf.gameserver.model.items.Inventory;
import jf.gameserver.model.items.ItemAttributes;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.items.ItemInstance.ItemLocation;
import jf.gameserver.model.items.PcInventory;
import jf.gameserver.network.l2.c2s.RequestPrivateStoreBuy;
import jf.gameserver.templates.item.ArmorTemplate.ArmorType;
import jf.gameserver.templates.item.EtcItemTemplate.EtcItemType;
import jf.gameserver.templates.item.ItemTemplate;
import jf.gameserver.templates.item.WeaponTemplate.WeaponType;
//import jf.gameserver.utils.Log;

public class AuctionManager
{
	private static AuctionManager _instance;
	private static final Logger _log = LoggerFactory.getLogger(AuctionManager.class);
	
	private final Map<Integer, Auction> _auctions = new FastMap<>();
	private final List<Integer> _deadAuctions = new ArrayList<>();
	private final Map<Integer, Long> _lastMadeAuction = new FastMap<>();
	private int _lastId = -1;
	
	private AuctionManager()
	{
		loadAuctions();
	}
	
	public Auction getAuction(int auctionId)
	{
		return _auctions.get(auctionId);
	}
	
	public Auction getAuction(ItemInstance item)
	{
		for(Auction auction : getAllAuctions())
		{
			if(auction.getItem().equals(item))
				return auction;
		}
		return null;
	}
	
	public Collection<Auction> getAllAuctions()
	{
		return _auctions.values();
	}
	
	public Collection<Auction> getMyAuctions(Player player)
	{
		return getMyAuctions(player.getObjectId());
	}
	
	public Collection<Auction> getMyAuctions(int playerObjectId)
	{
		Collection<Auction> coll = new ArrayList<>();
		for(Auction auction : getAllAuctions())
		{
			if(auction != null && auction.getSellerObjectId() == playerObjectId)
				coll.add(auction);
		}
		return coll;
	}
	
	private void loadAuctions()
	{
		AuctionStorage.getInstance();

		Connection con = null;
		PreparedStatement statement = null;
		ResultSet rset = null;
		try
		{
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("SELECT * FROM auctions");
			rset = statement.executeQuery();
			while(rset.next())
			{
				int id = rset.getInt("auction_id");
				int sellerObjectId = rset.getInt("seller_object_id");
				String sellerName = rset.getString("seller_name");
				int itemObjectId = rset.getInt("item_object_id");
				long pricePerItem = rset.getLong("price_per_item");
				ItemInstance item = AuctionStorage.getInstance().getItemByObjectId(itemObjectId);

				// Saving last Id
				if(id > _lastId)
					_lastId = id;
				
				if(item != null)
				{
					Auction auction = new Auction(id, sellerObjectId, sellerName, item, pricePerItem, item.getCount(), getItemGroup(item), false);
					_auctions.put(id, auction);
				}
				else
					_deadAuctions.add(id);
			}
		}
		catch(SQLException e)
		{
			_log.error("Error while loading Auctions", e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement, rset);
		}
	}
	
	public void addAuctionToDatabase(Auction auction)
	{
		Connection con = null;
		PreparedStatement statement = null;
		try
		{
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("INSERT INTO auctions VALUES(?,?,?,?,?)");
			statement.setInt(1, auction.getAuctionId());
			statement.setInt(2, auction.getSellerObjectId());
			statement.setString(3, auction.getSellerName());
			statement.setInt(4, auction.getItem().getObjectId());
			statement.setLong(5, auction.getPricePerItem());
			statement.execute();
		}
		catch(SQLException e)
		{
			_log.error("Error while adding auction to database:", e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement);
		}
	}
	
	/**
	 * Adding adena by database
	 * @param sellerObjectId
	 * @param adena
	 */
	public void addAdenaToSeller(int sellerObjectId, long adena)
	{
		int objId = -1;

		Connection con = null;
		PreparedStatement statement = null;
		ResultSet rset = null;
		try
		{
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("SELECT object_id FROM items WHERE item_id=" + ItemTemplate.ITEM_ID_ADENA + " AND owner_id=" + sellerObjectId + " AND loc='INVENTORY'");
			rset = statement.executeQuery();
			if(rset.next())
				objId = rset.getInt("object_id");
		}
		catch(SQLException e)
		{
			_log.error("Error while selecting adena:", e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement, rset);
		}
		
		if(objId == -1)
		{
			ItemInstance item = new ItemInstance(IdFactory.getInstance().getNextId(), ItemTemplate.ITEM_ID_ADENA);
			item.setCount(adena);
			item.setOwnerId(sellerObjectId);
			item.setLocation(ItemLocation.INVENTORY);
			ItemsDAO.getInstance().save(item);
		}
		else
		{
			try
			{
				con = DatabaseFactory.getInstance().getConnection();
				statement = con.prepareStatement("UPDATE items SET count=count+" + adena + " WHERE object_id=" + objId);
				statement.execute();
			}
			catch(SQLException e)
			{
				_log.error("Error while selecting adena:", e);
			}
			finally
			{
				DbUtils.closeQuietly(con, statement);
			}
			ItemsDAO.getInstance().getCache().remove(objId);
		}
	}
	
	private void deleteAuctionFromDatabase(Auction auction)
	{
		Connection con = null;
		PreparedStatement statement = null;
		try
		{
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("DELETE FROM auctions WHERE auction_id = ?");
			statement.setInt(1, auction.getAuctionId());
			statement.execute();
		}
		catch(SQLException e)
		{
			_log.error("Error while deleting auction from database:", e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement);
		}
	}
	
	public void deleteAuction(Player seller, ItemInstance item)
	{
		Auction auction = null;
		for(Auction anyAuction : getMyAuctions(seller))
		{
			if(anyAuction.getItem().equals(item))
			{
				auction = anyAuction;
				break;
			}
		}
		deleteAuction(seller, auction);
	}
	
	public void deleteAuction(Player seller, Auction auction)
	{
		if(auction == null)
		{
			sendMessage(seller, "没有代售任何物品可以清理!");
			return;
		}
		
		ItemInstance item = auction.getItem();
		
		if(!Config.ALLOW_AUCTION_OUTSIDE_TOWN && !seller.isInPeaceZone())
			sendMessage(seller, "在野外无法清理代售物品!");

		_auctions.remove(auction.getAuctionId());
		
		PcInventory inventory = seller.getInventory();
		AuctionStorage storage = AuctionStorage.getInstance();
		inventory.writeLock();
		storage.writeLock();
		try
		{
			inventory.addItem(item);
			storage.removeItem(item);
		}
		finally
		{
			storage.writeUnlock();
			inventory.writeUnlock();
		}
		
		seller.sendChanges();
		
		deleteAuctionFromDatabase(auction);
		
		sendMessage(seller, "代售物品清除成功!");
	}
	
	public Auction addNewStore(Player seller, ItemInstance item, long salePrice, long count)
	{
		int id = getNewId();
		AuctionItemTypes type = getItemGroup(item);
		return addAuction(seller, id, item, salePrice, count, type, true);
	}
	
	public void removeStore(Player seller, int auctionId)
	{
		if(!Config.AUCTION_PRIVATE_STORE_AUTO_ADDED)
			return;
		
		if(auctionId <= 0)
			return;

		Auction a = getAuction(auctionId);
		if(a == null || !a.isPrivateStore() || a.getSellerObjectId() != seller.getObjectId())
			return;

		_auctions.remove(auctionId);
	}
	
	public synchronized void removePlayerStores(Player player)
	{
		if(!Config.AUCTION_PRIVATE_STORE_AUTO_ADDED)
			return;

		int playerObjId = player.getObjectId();
		List<Integer> keysToRemove = new ArrayList<>();
		for(Entry<Integer, Auction> auction : _auctions.entrySet())
		{
			if(auction.getValue().getSellerObjectId() == playerObjId && auction.getValue().isPrivateStore())
				keysToRemove.add(auction.getKey());
		}

		for(Integer key : keysToRemove)
			_auctions.remove(key);
	}
	
	public void setNewCount(int auctionId, long newCount)
	{
		if(auctionId <= 0)
			return;

		_auctions.get(auctionId).setCount(newCount);
	}
	
	public void buyItem(Player buyer, ItemInstance item, long quantity)
	{
		Auction auction = getAuction(item);
		if(auction == null)
		{
			sendMessage(buyer, "没有代售任何物品!");
			return;
		}
		if(buyer.isBlocked())
		{
			sendMessage(buyer, "被锁定期间无法购买代售物品!");
			return;
		}
		if(auction.getSellerObjectId() == buyer.getObjectId())
		{
			sendMessage(buyer, "无法购买自己代售的物品!");
			return;
		}
		if(quantity <= 0)
		{
			sendMessage(buyer, "你至少得买一件物品");
			return;
		}
		if(item.getCount() < quantity)
		{
			sendMessage(buyer, "购买数量超出代售数量!");
			return;
		}
		if(auction.getPricePerItem() * quantity > buyer.getAdena())
		{
			sendMessage(buyer, "金币不足，无法购买!");
			return;
		}
		
		if(!Config.ALLOW_AUCTION_OUTSIDE_TOWN && !buyer.isInPeaceZone())
		{
			sendMessage(buyer, "野外无法购买代售物品!");
			return;
		}
		
		if(auction.isPrivateStore())
		{
			Player seller = GameObjectsStorage.getPlayer(auction.getSellerObjectId());
			if(seller == null)
			{
				sendMessage(buyer, "没有代售任何物品!");
				return;
			}
			RequestPrivateStoreBuy.buyFromStore(seller, buyer, 1, new int[]{ item.getObjectId() }, new long[]{ quantity }, new long[]{ auction.getPricePerItem() });
			return;
		}
		
		buyer.getInventory().reduceAdena(auction.getPricePerItem() * quantity);
		boolean wholeItemBought = false;
		
		PcInventory inventory = buyer.getInventory();
		AuctionStorage storage = AuctionStorage.getInstance();
		inventory.writeLock();
		storage.writeLock();
		try
		{
			if(item.getCount() == quantity)
			{
				item.setOwnerId(buyer.getObjectId());
				storage.removeItem(item);
				inventory.addItem(item);
				
				deleteAuctionFromDatabase(auction);
				_auctions.remove(auction.getAuctionId());
				wholeItemBought = true;
			}
			else
			{
				ItemInstance newItem = copyItem(item, quantity);
				newItem.setOwnerId(buyer.getObjectId());
				storage.removeItem(item, quantity);
				inventory.addItem(newItem);
				inventory.refreshEquip();
				auction.setCount(auction.getCountToSell() - quantity);
			}
		}
		finally
		{
			storage.writeUnlock();
			inventory.writeUnlock();
		}
		
		buyer.sendChanges();
		
		Player seller = GameObjectsStorage.getPlayer(auction.getSellerObjectId());
		if(seller != null)
		{
			if(wholeItemBought)
				seller.sendMessage(item.getName() + " 被玩家 " + buyer.getName() + "买走!");
			else
				seller.sendMessage(quantity + " 个" + item.getName() + (quantity > 1 ? "个" : "") + " 被玩家 " + buyer.getName() + "买走!");
			seller.addAdena(auction.getPricePerItem() * quantity, true);
		}
		else
		{
			addAdenaToSeller(auction.getSellerObjectId(), auction.getPricePerItem() * quantity);
			//Log.item(Log.AuctionSold, buyer, auction.getSellerObjectId(), item, "Sold for " + (auction.getPricePerItem() * quantity) + " adena.");
		}
		
		buyer.sendMessage("成功购买 " + quantity + "个" + item.getName() + "!");
	}
	
	public void checkAndAddNewAuction(Player seller, ItemInstance item, long quantity, long salePrice)
	{
		if(!checkIfItsOk(seller, item, quantity, salePrice))
			return;
		
		int id = getNewId();
		if(id < 0)
		{
			sendMessage(seller, "代售物品太多!");
			return;
		}
		
		AuctionItemTypes type = getItemGroup(item);
		
		PcInventory inventory = seller.getInventory();
		AuctionStorage storage = AuctionStorage.getInstance();
		Auction auction = null;
		
		inventory.writeLock();
		storage.writeLock();
		try
		{
			if(item.getCount() > quantity)
			{
				ItemInstance newItem = copyItem(item, quantity);
				seller.getInventory().removeItem(item, quantity);
				inventory.refreshEquip();
				storage.addItem(newItem);
				auction = addAuction(seller, id, newItem, salePrice, quantity, type, false);
			}
			else
			{
				inventory.removeItem(item);
				item.setCount(quantity);
				storage.addFullItem(item);
				auction = addAuction(seller, id, item, salePrice, quantity, type, false);
			}
		}
		finally
		{
			storage.writeUnlock();
			inventory.writeUnlock();
		}
		
		seller.sendChanges();
		_lastMadeAuction.put(seller.getObjectId(), System.currentTimeMillis() + (Config.SECONDS_BETWEEN_ADDING_AUCTIONS * 1000));
		
		seller.getInventory().reduceAdena(Config.AUCTION_FEE);
		addAuctionToDatabase(auction);
		sendMessage(seller, "物品代售成功!");
	}
	
	private Auction addAuction(Player seller, int auctionId, ItemInstance item, long salePrice, long sellCount, AuctionItemTypes itemType, boolean privateStore)
	{
		Auction newAuction = new Auction(auctionId, seller.getObjectId(), seller.getName(), item, salePrice, sellCount, itemType, privateStore);
		_auctions.put(auctionId, newAuction);
		return newAuction;
	}
	
	public void sendMessage(Player player, String message)
	{
		player.sendMessage(message);
	}
	
	private ItemInstance copyItem(ItemInstance oldItem, long quantity)
	{
		ItemInstance item = new ItemInstance(IdFactory.getInstance().getNextId(), oldItem.getItemId());
		item.setOwnerId(oldItem.getOwnerId());
		item.setCount(quantity);
		item.setEnchantLevel(oldItem.getEnchantLevel());
		item.setLocation(ItemLocation.VOID);
		item.setLocData(-1);
		item.setCustomType1(oldItem.getCustomType1());
		item.setCustomType2(oldItem.getCustomType2());
		item.setLifeTime(oldItem.getLifeTime());
		item.setCustomFlags(oldItem.getCustomFlags());
		item.setVariation1Id(oldItem.getVariation1Id());
		item.setVariation2Id(oldItem.getVariation2Id());
		
		ItemAttributes oldAtt = oldItem.getAttributes();
		ItemAttributes att = new ItemAttributes(oldAtt.getFire(), oldAtt.getWater(), oldAtt.getWind(), oldAtt.getEarth(), oldAtt.getHoly(), oldAtt.getUnholy());
		item.setAttributes(att);
		
		item.setAgathionEnergy(oldItem.getAgathionEnergy());
		item.setLocation(ItemLocation.VOID);
		
		return item;
	}
	
	private synchronized int getNewId()
	{
		return ++_lastId;
	}
	
	private boolean checkIfItsOk(Player seller, ItemInstance item, long quantity, long salePrice)
	{
		if(seller == null)
			return false;

		if (item == null)
		{
			sendMessage(seller, "你想出售的东西，根本不存在!");
			return false;
		}

		if (item.getOwnerId() != seller.getObjectId() || seller.getInventory().getItemByObjectId(item.getObjectId()) == null)
		{
			sendMessage(seller, "没有可代售的物品!");
			return false;
		}

		if (item.isEquipped())
		{
			sendMessage(seller, "必须把装备卸下来，才能允许进行代售!");
			return false;
		}

		if (item.isAugmented())
		{
			sendMessage(seller, "禁止代售精炼武器!");
			return false;
		}

		if (item.getTemplate().isQuest())
		{
			sendMessage(seller, "禁止代售任务物品!");
			return false;
		}

		if (!item.canBeTraded(seller))
		{
			sendMessage(seller, "该物品禁止代售!");
			return false;
		}

		if (seller.getServitor() != null && item.getItemType() == EtcItemType.PET_COLLAR)
		{
			sendMessage(seller, "代售宠物专用品前，请回收宠物.");
			return false;
		}

		if (seller.getServitor() != null && item.isSummon() && item.getTemplate().isForPet())
		{
			sendMessage(seller, "代售宠物专用品前，请回收宠物.");
			return false;
		}
		if (quantity < 1)
		{
			sendMessage(seller, "至少代售1件!");
			return false;
		}
		if (item.getCount() < quantity)
		{
			sendMessage(seller, "没有做够的物品进行代售!");
			return false;
		}
		if (seller.getAdena() < Config.AUCTION_FEE)
		{
			sendMessage(seller, "代售费用不足，无法进行物品代售!");
			return false;
		}
		if (salePrice <= 0)
		{
			sendMessage(seller, "代售价格太低!");
			return false;
		}
		if (salePrice > 999999999999L)
		{
			sendMessage(seller, "代售定价太高!");
			return false;
		}
		if (seller.isBlocked())
		{
			sendMessage(seller, "锁定期间无法代售物品!");
			return false;
		}
		if (getMyAuctions(seller).size() >= 10)
		{
			sendMessage(seller, "本次只能代售10个物品!");
			return false;
		}
		if (!Config.ALLOW_AUCTION_OUTSIDE_TOWN && !seller.isInPeaceZone())
		{
			sendMessage(seller, "在野外无法代售物品!");
			return false;
		}
		if (seller.isInStoreMode())
		{
			sendMessage(seller, "进行代售前请退出商店!");
			return false;
		}
		if (_lastMadeAuction.containsKey(seller.getObjectId()))
		{
			if (_lastMadeAuction.get(seller.getObjectId()) > System.currentTimeMillis())
			{
				sendMessage(seller, "物品代售太频繁，请稍后再试!");
				return false;
			}
		}
		return true;
	}
	
	private AuctionItemTypes getItemGroup(ItemInstance item)
	{
		if (item.isEquipable())
		{
			if (item.getBodyPart() == (ItemTemplate.SLOT_L_EAR | ItemTemplate.SLOT_R_EAR))
				return AccessoryItemType.耳环;
			if (item.getBodyPart() == (ItemTemplate.SLOT_L_FINGER | ItemTemplate.SLOT_R_FINGER))
				return AccessoryItemType.戒指;
			if (item.getBodyPart() == ItemTemplate.SLOT_NECK)
				return AccessoryItemType.项链;
			if (item.getBodyPart() == ItemTemplate.SLOT_L_BRACELET || item.getBodyPart() == ItemTemplate.SLOT_R_BRACELET)
				return AccessoryItemType.手镯;
			if (item.getBodyPart() == ItemTemplate.SLOT_HAIR || item.getBodyPart() == ItemTemplate.SLOT_HAIRALL
					|| item.getBodyPart() == ItemTemplate.SLOT_DHAIR)
				return AccessoryItemType.头饰;
		}

		if (item.isArmor())
		{
			if (item.getBodyPart() == ItemTemplate.SLOT_HEAD)
				return ArmorItemType.头盔;
			if (item.getBodyPart() == ItemTemplate.SLOT_CHEST)
				return ArmorItemType.胸甲;
			if (item.getBodyPart() == ItemTemplate.SLOT_LEGS)
				return ArmorItemType.胫甲;
			if (item.getBodyPart() == ItemTemplate.SLOT_GLOVES)
				return ArmorItemType.手套;
			if (item.getBodyPart() == ItemTemplate.SLOT_FEET)
				return ArmorItemType.鞋子;
			if (item.getTemplate().isCloak())
				return ArmorItemType.斗篷;
			if (item.getTemplate().isUnderwear())
				return ArmorItemType.衬衫;
			if (item.getTemplate().isBelt())
				return ArmorItemType.腰带;
		}
		if (item.getTemplate().isEnchantScroll())
			return EtcAuctionItemType.强化石;
		if (item.getTemplate().isLifeStone())
			return EtcAuctionItemType.生命石;
		if (item.getTemplate().isAttributeCrystal() || item.getTemplate().isAttributeStone())
			return EtcAuctionItemType.属性类;
		if (item.getTemplate().isCodexBook())
			return EtcAuctionItemType.秘传书;
		if (item.getTemplate().isForgottenScroll())
			return EtcAuctionItemType.遗忘卷;
		if (SoulCrystalHolder.getInstance().getCrystal(item.getItemId()) != null)
			return EtcAuctionItemType.结晶体;

		if (item.isPet())
			return PetItemType.宠物;
		if (item.getItemType() == EtcItemType.PET_COLLAR)
			return PetItemType.宠物;
		if (item.getTemplate().isForPet())
			return PetItemType.高仑;
		if (isBabyFoodOrShot(item.getItemId()))
			return PetItemType.其它;

		if (item.getItemType() == EtcItemType.POTION)
			return SuppliesItemType.药水;
		if (HennaHolder.getInstance().isHenna(item.getItemId()))
			return SuppliesItemType.染料;
		if (item.getItemType() == EtcItemType.SCROLL)
			return SuppliesItemType.卷轴;
		if (item.getTemplate().isKeyMatherial())
			return SuppliesItemType.主材;
		if (item.getTemplate().isRecipe())
			return SuppliesItemType.制卷;
		if (item.getItemType() == EtcItemType.MATERIAL)
			return SuppliesItemType.材料;
		if (item.getItemType() instanceof EtcItemType)
			return SuppliesItemType.杂项;

		if (item.isWeapon())
		{
			if (item.getItemType() == WeaponType.SWORD)
				return WeaponItemType.单手剑;
			if (item.getItemType() == WeaponType.ANCIENTSWORD)
				return WeaponItemType.古代剑;
			if (item.getItemType() == WeaponType.BIGSWORD)
				return WeaponItemType.双手剑;
			if (item.getItemType() == WeaponType.BLUNT)
				return WeaponItemType.钝器;
			if (item.getItemType() == WeaponType.BIGBLUNT)
				return WeaponItemType.双手钝器;
			if (item.getItemType() == WeaponType.DAGGER)
				return WeaponItemType.匕首;
			if (item.getItemType() == WeaponType.DUALDAGGER)
				return WeaponItemType.双匕首;
			if (item.getItemType() == WeaponType.BOW)
				return WeaponItemType.长弓;
			if (item.getItemType() == WeaponType.CROSSBOW)
				return WeaponItemType.弩弓;
			if (item.getItemType() == WeaponType.POLE)
				return WeaponItemType.枪戟;
			if (item.getItemType() == WeaponType.DUALFIST)
				return WeaponItemType.拳套;
			if (item.getItemType() == WeaponType.RAPIER)
				return WeaponItemType.细剑;
			return WeaponItemType.其它;
		}

		if (item.getBodyPart() == ItemTemplate.SLOT_L_HAND)
			if (item.getItemType() == ArmorType.SIGIL)
				return ArmorItemType.符印;
			else
				return ArmorItemType.盾牌;

		return SuppliesItemType.杂项;
	}
	
	private static final int[] PET_FOOD_OR_SHOT =
	{
		6316,
		2515,
		4038,
		5168,
		5169,
		7582,
		9668,
		10425,
		6645,
		20332,
		20329,
		20326,
		10515,
		6647,
		6646,
		20334,
		20333,
		20331,
		20330,
		20329,
		20327,
		10517,
		10516
	};
	
	private boolean isBabyFoodOrShot(int id)
	{
		for(int i : PET_FOOD_OR_SHOT)
		{
			if(i == id)
				return true;
		}
		return false;
	}
	
	public static AuctionManager getInstance()
	{
		if(_instance == null)
			_instance = new AuctionManager();
		return _instance;
	}
}
