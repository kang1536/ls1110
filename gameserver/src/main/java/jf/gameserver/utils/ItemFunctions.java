package jf.gameserver.utils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

import org.apache.commons.lang3.ArrayUtils;
import jf.gameserver.Config;
import jf.gameserver.cache.Msg;
import jf.gameserver.data.xml.holder.ItemHolder;
import jf.gameserver.data.xml.holder.EnchantStoneHolder;
import jf.gameserver.idfactory.IdFactory;
import jf.gameserver.instancemanager.CursedWeaponsManager;
import jf.gameserver.model.Playable;
import jf.gameserver.model.Player;
import jf.gameserver.model.base.Element;
import jf.gameserver.model.base.Race;
import jf.gameserver.model.instances.PetInstance;
import jf.gameserver.model.items.Inventory;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.items.ItemInstance.ItemLocation;
import jf.gameserver.model.items.attachment.PickableAttachment;
import jf.gameserver.model.pledge.Clan;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.ExUseSharedGroupItem;
import jf.gameserver.network.l2.s2c.L2GameServerPacket;
import jf.gameserver.network.l2.s2c.SystemMessage;
import jf.gameserver.network.l2.s2c.SystemMessage2;
import jf.gameserver.skills.TimeStamp;
import jf.gameserver.stats.Stats;
import jf.gameserver.tables.PetDataTable;
import jf.gameserver.tables.EnchantHPBonusTable;
import jf.gameserver.templates.dailymissions.MissionLevelRewardTemplate;
import jf.gameserver.templates.item.ArmorTemplate.ArmorType;
import jf.gameserver.templates.item.data.MissionLevelRewardData;
import jf.gameserver.templates.item.ItemType;
import jf.gameserver.templates.item.ItemTemplate;
import jf.gameserver.templates.item.support.EnchantStone;
import jf.gameserver.templates.item.WeaponTemplate.WeaponType;

public final class ItemFunctions
{
	private ItemFunctions()
	{
	}

	public static ItemInstance createItem(int itemId)
	{
		ItemInstance item = new ItemInstance(IdFactory.getInstance().getNextId(), itemId);
		item.setLocation(ItemLocation.VOID);
		item.setCount(1L);

		return item;
	}
		
	/**
	 * Добавляет предмет в инвентарь игрока, корректно обрабатывает нестыкуемые вещи
	 *
	 * @param playable Владелец инвентаря
	 * @param itemId   ID предмета
	 * @param count	количество
	 */
	public static void addItem(Playable playable, int itemId, long count, boolean notify)
	{
		if(playable == null || count < 1)
			return;

		Playable player;
		if(playable.isSummon())
			player = playable.getPlayer();
		else
			player = playable;

		ItemTemplate t = ItemHolder.getInstance().getTemplate(itemId);
		if(t.isStackable())
			player.getInventory().addItem(itemId, count);
		else
			for(long i = 0; i < count; i++)
				player.getInventory().addItem(itemId, 1);

		if(notify)
			player.sendPacket(SystemMessage2.obtainItems(itemId, count, 0));
	}

	/**
	 * Добавляет предмет в инвентарь игрока, корректно обрабатывает нестыкуемые вещи
	 *
	 * @param playable Владелец инвентаря
	 * @param itemId   ID предмета
	 * @param count	количество
	 */
	public static void addEnchantItem(Playable playable, int itemId, int level, long count, boolean notify)
	{
		if(playable == null || count < 1)
			return;

		Playable player;
		if(playable.isSummon())
			player = playable.getPlayer();
		else
			player = playable;

		ItemTemplate t = ItemHolder.getInstance().getTemplate(itemId);
		if(t.isStackable())
			player.getInventory().addEnchantItem(itemId, level, count);
		else
			for(long i = 0; i < count; i++)
				player.getInventory().addEnchantItem(itemId, level, count);

		if(notify)
			player.sendPacket(SystemMessage2.obtainItems(itemId, count, 0));
		
	}

	/**
	 * Возвращает количество предметов в инвентаре игрока
	 *
	 * @param playable Владелец инвентаря
	 * @param itemId   ID предмета
	 * @return количество
	 */
	public static long getItemCount(Playable playable, int itemId)
	{
		if(playable == null)
			return 0;
		Playable player = playable.getPlayer();
		return player.getInventory().getCountOf(itemId);
	}

	/**
	 * @param playable Владелец инвентаря
	 * @param itemId   ID предмета
	 * @param count	количество
	 * @return true,  если у персонажа есть необходимое количество предметов
	 */
	public static boolean haveItem(Playable playable, int itemId, long count)
	{
		return getItemCount(playable, itemId) >= count;
	}

	/**
	 * Удаляет предметы из инвентаря игрока, корректно обрабатывает нестыкуемые предметы
	 *
	 * @param playable Владелец инвентаря
	 * @param itemId   ID предмета
	 * @param count	количество
	 * @return true, если вещь удалена
	 */
	public static boolean deleteItem(Playable playable, int itemId, long count, boolean notify)
	{
		return removeItem(playable, itemId, count, notify) == count;
	}

	public static boolean deleteItem(Playable playable, int itemId, long count)
	{
		return deleteItem(playable, itemId, count, true);
	}

	/**
	 * Удаляет предметы из инвентаря игрока, корректно обрабатывает нестыкуемые предметы
	 *
	 * @param playable Владелец инвентаря
	 * @param itemId   ID предмета
	 * @param count	количество
	 * @return количество удаленных
	 */
	public static long removeItem(Playable playable, int itemId, long count, boolean notify)
	{
		long removed = 0;
		if(playable == null || count < 1)
			return removed;

		Playable player = playable.getPlayer();

		ItemTemplate t = ItemHolder.getInstance().getTemplate(itemId);
		if(t.isStackable())
		{
			if(player.getInventory().destroyItemByItemId(itemId, count))
				removed = count;
		}
		else
			for(long i = 0; i < count; i++)
				if(player.getInventory().destroyItemByItemId(itemId, 1))
					removed++;

		if(removed > 0 && notify)
			player.sendPacket(SystemMessage2.removeItems(itemId, removed));

		return removed;
	}

	/** Удаляет все предметы у персонажа с ивентаря и банка по Item ID **/
	public static void deleteItemsEverywhere(Playable playable, int itemId)
	{
		if(playable == null)
			return;

		Player player = playable.getPlayer();

		if(itemId > 0)
		{
			player.getInventory().writeLock();
			try
			{
				ItemInstance item = player.getInventory().getItemByItemId(itemId);
				while(item != null)
				{
					player.getInventory().destroyItem(item);
					item = player.getInventory().getItemByItemId(itemId);
				}
			}
			finally
			{
				player.getInventory().writeUnlock();
			}

			player.getWarehouse().writeLock();
			try
			{
				ItemInstance item = player.getWarehouse().getItemByItemId(itemId);
				while(item != null)
				{
					player.getWarehouse().destroyItem(item);
					item = player.getWarehouse().getItemByItemId(itemId);
				}
			}
			finally
			{
				player.getWarehouse().writeUnlock();
			}

			player.getFreight().writeLock();
			try
			{
				ItemInstance item = player.getFreight().getItemByItemId(itemId);
				while(item != null)
				{
					player.getFreight().destroyItem(item);
					item = player.getFreight().getItemByItemId(itemId);
				}
			}
			finally
			{
				player.getFreight().writeUnlock();
			}

			player.getRefund().writeLock();
			try
			{
				ItemInstance item = player.getRefund().getItemByItemId(itemId);
				while(item != null)
				{
					player.getRefund().destroyItem(item);
					item = player.getRefund().getItemByItemId(itemId);
				}
			}
			finally
			{
				player.getRefund().writeUnlock();
			}
		}
	}

	public final static boolean isClanApellaItem(int itemId)
	{
		return itemId >= 7860 && itemId <= 7879 || itemId >= 9830 && itemId <= 9839;
	}

	public final static SystemMessage checkIfCanEquip(PetInstance pet, ItemInstance item)
	{
		if(!item.isEquipable())
			return Msg.ITEM_NOT_AVAILABLE_FOR_PETS;

		int petId = pet.getNpcId();

		if(item.getTemplate().isPendant() //
				|| PetDataTable.isWolf(petId) && item.getTemplate().isForWolf() //
				|| PetDataTable.isHatchling(petId) && item.getTemplate().isForHatchling() //
				|| PetDataTable.isStrider(petId) && item.getTemplate().isForStrider() //
				|| PetDataTable.isGWolf(petId) && item.getTemplate().isForGWolf() //
				|| PetDataTable.isBabyPet(petId) && item.getTemplate().isForPetBaby() //
				|| PetDataTable.isImprovedBabyPet(petId) && item.getTemplate().isForPetBaby() //
				)
			return null;

		return Msg.ITEM_NOT_AVAILABLE_FOR_PETS;
	}

	/**
	 * Проверяет возможность носить эту вещь.
	 *
	 * @return null, если вещь носить можно, либо SystemMessage, который можно показать игроку
	 */
	public final static L2GameServerPacket checkIfCanEquip(Player player, ItemInstance item)
	{
		//FIXME [G1ta0] черезмерный хардкод, переделать на условия
		int itemId = item.getItemId();
		int targetSlot = item.getTemplate().getBodyPart();
		Clan clan = player.getClan();

		// Геройское оружие и Wings of Destiny Circlet
		if((item.isHeroWeapon() || item.getItemId() == 6842) && !player.isHero())
			return Msg.YOU_DO_NOT_MEET_THE_REQUIRED_CONDITION_TO_EQUIP_THAT_ITEM;

		// камаэли и хеви/робы/щиты/сигилы
		if(player.getRace() == Race.KAMAEL && (item.getItemType() == ArmorType.HEAVY || item.getItemType() == ArmorType.MAGIC || item.getItemType() == ArmorType.SIGIL || item.getItemType() == WeaponType.NONE))
			return Msg.YOU_DO_NOT_MEET_THE_REQUIRED_CONDITION_TO_EQUIP_THAT_ITEM;

		// не камаэли и рапиры/арбалеты/древние мечи
		if(player.getRace() != Race.KAMAEL && (item.getItemType() == WeaponType.CROSSBOW || item.getItemType() == WeaponType.RAPIER || item.getItemType() == WeaponType.ANCIENTSWORD))
			return Msg.YOU_DO_NOT_MEET_THE_REQUIRED_CONDITION_TO_EQUIP_THAT_ITEM;

		if(itemId >= 7850 && itemId <= 7859 && player.getLvlJoinedAcademy() == 0) // Clan Oath Armor
			return Msg.THIS_ITEM_CAN_ONLY_BE_WORN_BY_A_MEMBER_OF_THE_CLAN_ACADEMY;

		if(isClanApellaItem(itemId) && player.getPledgeClass() < Player.RANK_WISEMAN)
			return Msg.YOU_DO_NOT_MEET_THE_REQUIRED_CONDITION_TO_EQUIP_THAT_ITEM;

		if(item.getItemType() == WeaponType.DUALDAGGER && player.getSkillLevel(923) < 1)
			return Msg.YOU_DO_NOT_MEET_THE_REQUIRED_CONDITION_TO_EQUIP_THAT_ITEM;

		// Замковые короны, доступные для всех членов клана
		if(ArrayUtils.contains(ItemTemplate.ITEM_ID_CASTLE_CIRCLET, itemId) && (clan == null || itemId != ItemTemplate.ITEM_ID_CASTLE_CIRCLET[clan.getCastle()]))
			return Msg.YOU_DO_NOT_MEET_THE_REQUIRED_CONDITION_TO_EQUIP_THAT_ITEM;

		// Корона лидера клана, владеющего замком
		if(itemId == 6841 && (clan == null || !player.isClanLeader() || clan.getCastle() == 0))
			return Msg.YOU_DO_NOT_MEET_THE_REQUIRED_CONDITION_TO_EQUIP_THAT_ITEM;

		// Нельзя одевать оружие, если уже одето проклятое оружие. Проверка двумя способами, для надежности.
		if(targetSlot == ItemTemplate.SLOT_LR_HAND || targetSlot == ItemTemplate.SLOT_L_HAND || targetSlot == ItemTemplate.SLOT_R_HAND)
		{
			if(itemId != player.getInventory().getPaperdollItemId(Inventory.PAPERDOLL_RHAND) && CursedWeaponsManager.getInstance().isCursed(player.getInventory().getPaperdollItemId(Inventory.PAPERDOLL_RHAND)))
				return Msg.YOU_DO_NOT_MEET_THE_REQUIRED_CONDITION_TO_EQUIP_THAT_ITEM;
			if(player.isCursedWeaponEquipped() && itemId != player.getCursedWeaponEquippedId())
				return Msg.YOU_DO_NOT_MEET_THE_REQUIRED_CONDITION_TO_EQUIP_THAT_ITEM;
		}

		// Плащи
		if(item.getTemplate().isCloak())
		{
			// Can be worn by Knights or higher ranks who own castle
			if(item.getName().contains("Knight") && (player.getPledgeClass() < Player.RANK_KNIGHT || player.getCastle() == null))
				return Msg.YOU_DO_NOT_MEET_THE_REQUIRED_CONDITION_TO_EQUIP_THAT_ITEM;

			// Плащи для камаэлей
			if(item.getName().contains("Kamael") && player.getRace() != Race.KAMAEL)
				return Msg.YOU_DO_NOT_MEET_THE_REQUIRED_CONDITION_TO_EQUIP_THAT_ITEM;

			// Плащи можно носить только с S80 или S84 сетом
			if(!player.getOpenCloak())
				return Msg.THE_CLOAK_CANNOT_BE_EQUIPPED_BECAUSE_A_NECESSARY_ITEM_IS_NOT_EQUIPPED;
		}

		if(targetSlot == ItemTemplate.SLOT_DECO)
		{
			int count = player.getTalismanCount();
			if(count <= 0)
				return new SystemMessage2(SystemMsg.YOU_CANNOT_WEAR_S1_BECAUSE_YOU_ARE_NOT_WEARING_A_BRACELET).addItemName(itemId);

			ItemInstance deco;
			for(int slot = Inventory.PAPERDOLL_DECO1; slot <= Inventory.PAPERDOLL_DECO6; slot++)
			{
				deco = player.getInventory().getPaperdollItem(slot);
				if(deco != null)
				{
					if(deco == item)
						return null; // талисман уже одет и количество слотов больше нуля
					// Проверяем на количество слотов и одинаковые талисманы
					if(--count <= 0 || deco.getItemId() == itemId)
						return new SystemMessage2(SystemMsg.YOU_CANNOT_EQUIP_S1_BECAUSE_YOU_DO_NOT_HAVE_ANY_AVAILABLE_SLOTS).addItemName(itemId);
				}
			}
		}
		return null;
	}

	public static boolean checkIfCanPickup(Playable playable, ItemInstance item)
	{
		Player player = playable.getPlayer();
		return item.getDropTimeOwner() <= System.currentTimeMillis() || item.getDropPlayers().contains(player.getObjectId());
	}

	public static boolean canAddItem(Player player, ItemInstance item)
	{
		if(!player.getInventory().validateWeight(item))
		{
			player.sendPacket(Msg.YOU_HAVE_EXCEEDED_THE_WEIGHT_LIMIT);
			return false;
		}

		if(!player.getInventory().validateCapacity(item))
		{
			player.sendPacket(Msg.YOUR_INVENTORY_IS_FULL);
			return false;
		}

		if(!item.getTemplate().getHandler().pickupItem(player, item))
			return false;

		PickableAttachment attachment = item.getAttachment() instanceof PickableAttachment ? (PickableAttachment) item.getAttachment() : null;
		if(attachment != null && !attachment.canPickUp(player))
			return false;

		return true;
	}

	/**
	 * Проверяет возможность передачи вещи
	 *
	 * @param player
	 * @param item
	 * @return
	 */
	public final static boolean checkIfCanDiscard(Player player, ItemInstance item)
	{
		if(item.isHeroWeapon())
			return false;

		if(PetDataTable.isPetControlItem(item) && player.isMounted())
			return false;

		if(player.getPetControlItem() == item)
			return false;

		if(player.getEnchantScroll() == item)
			return false;

		if(item.isCursed())
			return false;

		if(item.getTemplate().isQuest())
			return false;

		return true;
	}
	
	/**
	 * Enchant
	 * @param itemId
	 * @return
	 */
	public final static boolean isBlessedEnchantScroll(int itemId)
	{
		switch (itemId)
		{
			case 6575: // Wpn D
			case 6576: // Arm D
			case 6573: // Wpn C
			case 6574: // Arm C
			case 6571: // Wpn B
			case 6572: // Arm B
			case 6569: // Wpn A
			case 6570: // Arm A
			case 6577: // Wpn S
			case 6578: // Arm S
			case 21582: // Blessed Enchant Scroll T'Shirt
				return true;
		}
		return false;
	}

	public final static boolean isAncientEnchantScroll(int itemId)
	{
		switch (itemId)
		{
			case 22014: // Wpn B
			case 22016: // Arm B
			case 22015: // Wpn A
			case 22017: // Arm A
			case 20519: // Wpn S
			case 20520: // Arm S
				return true;
		}
		return false;
	}

	public final static boolean isDestructionWpnEnchantScroll(int itemId)
	{
		switch (itemId)
		{
			case 22221:
			case 22223:
			case 22225:
			case 22227:
			case 22229:
				return true;
		}
		return false;
	}

	public final static boolean isDestructionArmEnchantScroll(int itemId)
	{
		switch (itemId)
		{
			case 22222:
			case 22224:
			case 22226:
			case 22228:
			case 22230:
				return true;
		}
		return false;
	}

	public final static boolean isItemMallEnchantScroll(int itemId)
	{
		switch (itemId)
		{
			case 22006: // Wpn D
			case 22010: // Arm D
			case 22007: // Wpn C
			case 22011: // Arm C
			case 22008: // Wpn B
			case 22012: // Arm B
			case 22009: // Wpn A
			case 22013: // Arm A
			case 20517: // Wpn S
			case 20518: // Arm S
				return true;
			default:
				return isAncientEnchantScroll(itemId);
		}
	}

	public final static boolean isDivineEnchantScroll(int itemId)
	{
		switch (itemId)
		{
			case 22018: // Wpn B
			case 22020: // Arm B
			case 22019: // Wpn A
			case 22021: // Arm A
			case 20521: // Wpn S
			case 20522: // Arm S
				return true;
		}
		return false;
	}

	public final static boolean isCrystallEnchantScroll(int itemId)
	{
		switch (itemId)
		{
			case 957: // Wpn D
			case 958: // Arm D
			case 953: // Wpn C
			case 954: // Arm C
			case 949: // Wpn B
			case 950: // Arm B
			case 731: // Wpn A
			case 732: // Arm A
			case 961: // Wpn S
			case 962: // Arm S
				return true;
		}
		return false;
	}	

	public static final int[][] catalyst = {
			// enchant catalyst list
			{12362, 14078, 14702}, // 0 - W D
			{12363, 14079, 14703}, // 1 - W C
			{12364, 14080, 14704}, // 2 - W B
			{12365, 14081, 14705}, // 3 - W A
			{12366, 14082, 14706}, // 4 - W S
			{12367, 14083, 14707}, // 5 - A D
			{12368, 14084, 14708}, // 6 - A C
			{12369, 14085, 14709}, // 7 - A B
			{12370, 14086, 14710}, // 8 - A A
			{12371, 14087, 14711}, // 9 - A S
	};

	public final static int[] getEnchantCatalystId(ItemInstance item)
	{
		if(item.getTemplate().getType2() == ItemTemplate.TYPE2_WEAPON)
			switch(item.getCrystalType().cry)
			{
				case ItemTemplate.CRYSTAL_A:
					return catalyst[3];
				case ItemTemplate.CRYSTAL_B:
					return catalyst[2];
				case ItemTemplate.CRYSTAL_C:
					return catalyst[1];
				case ItemTemplate.CRYSTAL_D:
					return catalyst[0];
				case ItemTemplate.CRYSTAL_S:
					return catalyst[4];
			}
		else if(item.getTemplate().getType2() == ItemTemplate.TYPE2_SHIELD_ARMOR || item.getTemplate().getType2() == ItemTemplate.TYPE2_ACCESSORY)
			switch(item.getCrystalType().cry)
			{
				case ItemTemplate.CRYSTAL_A:
					return catalyst[8];
				case ItemTemplate.CRYSTAL_B:
					return catalyst[7];
				case ItemTemplate.CRYSTAL_C:
					return catalyst[6];
				case ItemTemplate.CRYSTAL_D:
					return catalyst[5];
				case ItemTemplate.CRYSTAL_S:
					return catalyst[9];
			}
		return new int[]{0, 0, 0};
	}

	public final static int getCatalystPower(int itemId)
	{
		/*
		14702	Agathion Auxiliary Stone: Enchant Weapon (D-Grade)	The Agathion Auxilary Stone raises the ability to enchant a D-Grade weapon by 20%
		14703	Agathion Auxiliary Stone: Enchant Weapon (C-Grade)	The Agathion Auxilary Stone raises the ability to enchant a C-Grade weapon by 18%
		14704	Agathion Auxiliary Stone: Enchant Weapon (B-Grade)	The Agathion Auxilary Stone raises the ability to enchant a B-Grade weapon by 15%
		14705	Agathion Auxiliary Stone: Enchant Weapon (A-Grade)	The Agathion Auxilary Stone raises the ability to enchant a A-Grade weapon by 12%
		14706	Agathion Auxiliary Stone: Enchant Weapon (S-Grade)	The Agathion Auxilary Stone raises the ability to enchant a S-Grade weapon by 10%
		14707	Agathion Auxiliary Stone: Enchant Armor (D-Grade)		The Agathion Auxilary Stone raises the ability to enchant a D-Grade armor by 35%
		14708	Agathion Auxiliary Stone: Enchant Armor (C-Grade)		The Agathion Auxilary Stone raises the ability to enchant a C-Grade armor by 27%
		14709	Agathion Auxiliary Stone: Enchant Armor (B-Grade)		The Agathion Auxilary Stone raises the ability to enchant a B-Grade armor by 23%
		14710	Agathion Auxiliary Stone: Enchant Armor (A-Grade)		The Agathion Auxilary Stone raises the ability to enchant a A-Grade armor by 18%
		14711	Agathion Auxiliary Stone: Enchant Armor (S-Grade)		The Agathion Auxilary Stone raises the ability to enchant a S-Grade armor by 15%
		 */
		for(int i = 0; i < catalyst.length; i++)
			for(int id : catalyst[i])
				if(id == itemId)
					switch(i)
					{
						case 0:
							return Config.CATALYST_POWER_W_D;
						case 1:
							return Config.CATALYST_POWER_W_C;
						case 2:
							return Config.CATALYST_POWER_W_B;
						case 3:
							return Config.CATALYST_POWER_W_A;
						case 4:
							return Config.CATALYST_POWER_W_S;
						case 5:
							return Config.CATALYST_POWER_A_D;
						case 6:
							return Config.CATALYST_POWER_A_C;
						case 7:
							return Config.CATALYST_POWER_A_B;
						case 8:
							return Config.CATALYST_POWER_A_A;
						case 9:
							return Config.CATALYST_POWER_A_S;
					}

		return 0;
	}

	/**
	 * Проверяет соответствие уровня заточки и вообще катализатор ли это или левый итем
	 *
	 * @param item
	 * @param catalyst
	 * @return true если катализатор соответствует
	 */
	public static final boolean checkCatalyst(ItemInstance item, ItemInstance catalyst)
	{
		if(item == null || catalyst == null)
			return false;

		int current = item.getEnchantLevel();
		if(current < (item.getTemplate().getBodyPart() == ItemTemplate.SLOT_FULL_ARMOR ? 4 : 3) || current > 8)
			return false;

		for(int catalystRequired : getEnchantCatalystId(item))
			if(catalystRequired == catalyst.getItemId())
				return true;

		return false;
	}

	/**
	 * Augmentation
	 */
	public final static boolean isLifeStone(int itemId)
	{
		return itemId >= 8723 && itemId <= 8762 || itemId >= 9573 && itemId <= 9576 || itemId >= 10483 && itemId <= 10486 || itemId >= 14166 && itemId <= 14169 || itemId >= 16160 && itemId <= 16167;
	}

	public final static boolean isAccessoryLifeStone(int itemId)
	{
		return itemId >= 12754 && itemId <= 12763 || itemId >= 12840 && itemId <= 12851 || itemId == 12821 || itemId == 12822 || itemId == 14008 || itemId == 16177 || itemId == 16178;
	}

	public final static int getLifeStoneGrade(int itemId)
	{
		switch(itemId)
		{
			case 8723:
			case 8724:
			case 8725:
			case 8726:
			case 8727:
			case 8728:
			case 8729:
			case 8730:
			case 8731:
			case 8732:
			case 9573:
			case 10483:
			case 14166:
			case 16160:
			case 16164:
				return 0;
			case 8733:
			case 8734:
			case 8735:
			case 8736:
			case 8737:
			case 8738:
			case 8739:
			case 8740:
			case 8741:
			case 8742:
			case 9574:
			case 10484:
			case 14167:
			case 16161:
			case 16165:
				return 1;
			case 8743:
			case 8744:
			case 8745:
			case 8746:
			case 8747:
			case 8748:
			case 8749:
			case 8750:
			case 8751:
			case 8752:
			case 9575:
			case 10485:
			case 14168:
			case 16162:
			case 16166:
				return 2;
			case 8753:
			case 8754:
			case 8755:
			case 8756:
			case 8757:
			case 8758:
			case 8759:
			case 8760:
			case 8761:
			case 8762:
			case 9576:
			case 10486:
			case 14169:
			case 16163:
			case 16167:
				return 3;
			default:
				return 0;
		}
	}

	public final static int getLifeStoneLevel(int itemId)
	{
		switch(itemId)
		{
			case 8723:
			case 8733:
			case 8743:
			case 8753:
			case 12754:
			case 12840:
				return 1;
			case 8724:
			case 8734:
			case 8744:
			case 8754:
			case 12755:
			case 12841:
				return 2;
			case 8725:
			case 8735:
			case 8745:
			case 8755:
			case 12756:
			case 12842:
				return 3;
			case 8726:
			case 8736:
			case 8746:
			case 8756:
			case 12757:
			case 12843:
				return 4;
			case 8727:
			case 8737:
			case 8747:
			case 8757:
			case 12758:
			case 12844:
				return 5;
			case 8728:
			case 8738:
			case 8748:
			case 8758:
			case 12759:
			case 12845:
				return 6;
			case 8729:
			case 8739:
			case 8749:
			case 8759:
			case 12760:
			case 12846:
				return 7;
			case 8730:
			case 8740:
			case 8750:
			case 8760:
			case 12761:
			case 12847:
				return 8;
			case 8731:
			case 8741:
			case 8751:
			case 8761:
			case 12762:
			case 12848:
				return 9;
			case 8732:
			case 8742:
			case 8752:
			case 8762:
			case 12763:
			case 12849:
				return 10;
			case 9573:
			case 9574:
			case 9575:
			case 9576:
			case 12821:
			case 12850:
				return 11;
			case 10483:
			case 10484:
			case 10485:
			case 10486:
			case 12822:
			case 12851:
				return 12;
			case 14008:
			case 14166:
			case 14167:
			case 14168:
			case 14169:
				return 13;
			case 16160:
			case 16161:
			case 16162:
			case 16163:
			case 16177:
				return 14;
			case 16164:
			case 16165:
			case 16166:
			case 16167:
			case 16178:
				return 15;
			default:
				return 1;
		}
	}
	
	public static int getCrystallizeCrystalAdd(ItemInstance item)
	{
		int result = 0;
		int crystalsAdd = 0;
		if(item.isWeapon())
		{
			switch(item.getCrystalType())
			{
				case D:
					crystalsAdd = 90;
					break;
				case C:
					crystalsAdd = 45;
					break;
				case B:
					crystalsAdd = 67;
					break;
				case A:
					crystalsAdd = 145;
					break;
				case S:
				case S80:
				case S84:
					crystalsAdd = 250;
					break;
			}
		}
		else
		{
			switch(item.getCrystalType())
			{
				case D:
					crystalsAdd = 11;
					break;
				case C:
					crystalsAdd = 6;
					break;
				case B:
					crystalsAdd = 11;
					break;
				case A:
					crystalsAdd = 20;
					break;
				case S:
				case S80:
				case S84:
					crystalsAdd = 25;
					break;
			}
		}

		if(item.getEnchantLevel() > 3)
		{
			result = crystalsAdd * 3;
			if(item.isWeapon())
				crystalsAdd *= 2;
			else
				crystalsAdd *= 3;
			result += crystalsAdd * (item.getEnchantLevel() - 3);
		}
		else
			result = crystalsAdd * item.getEnchantLevel();

		return result;
	}
	

	/**
	 * Возвращает тип элемента для камня атрибуции
	 *
	 * @return значение элемента
	 */
	public static Element getEnchantAttributeStoneElement(int itemId, boolean isArmor)
	{
		Element element = Element.NONE;
		switch(itemId)
		{
			case 9546:
			case 9552:
			case 10521:
				element = Element.FIRE;
				break;
			case 9547:
			case 9553:
			case 10522:
				element = Element.WATER;
				break;
			case 9548:
			case 9554:
			case 10523:
				element = Element.EARTH;
				break;
			case 9549:
			case 9555:
			case 10524:
				element = Element.WIND;
				break;
			case 9550:
			case 9556:
			case 10525:
				element = Element.UNHOLY;
				break;
			case 9551:
			case 9557:
			case 10526:
				element = Element.HOLY;
				break;
		}

		if(isArmor)
			return Element.getReverseElement(element);

		return element;
	}
	
	/**
	 * Проверяет соответствие уровня заточки и вообще катализатор ли это или левый итем
	 *
	 * @param item
	 * @param catalyst
	 * @return true если катализатор соответствует
	 */
	public static final EnchantStone getEnchantStone(ItemInstance item, ItemInstance catalyst)
	{
		if(item == null || catalyst == null)
			return null;

		EnchantStone enchantStone = EnchantStoneHolder.getInstance().getEnchantStone(catalyst.getItemId());
		if(enchantStone == null)
			return null;

		int current = item.getEnchantLevel();
		if(current < (item.getTemplate().getBodyPart() == ItemTemplate.SLOT_FULL_ARMOR ? enchantStone.getMinFullbodyEnchantLevel() : enchantStone.getMinEnchantLevel()))
			return null;

		if(current > enchantStone.getMaxEnchantLevel())
			return null;

		if(!enchantStone.containsGrade(item.getCrystalType()))
			return null;

		final int itemType = item.getTemplate().getType2();
		switch(enchantStone.getType())
		{
			case ARMOR:
				if(itemType == ItemTemplate.TYPE2_WEAPON || item.getTemplate().isHairAccessory())
					return null;
				break;
			case WEAPON:
				if(itemType == ItemTemplate.TYPE2_SHIELD_ARMOR || itemType == ItemTemplate.TYPE2_ACCESSORY || item.getTemplate().isHairAccessory())
					return null;
				break;
			case HAIR_ACCESSORY:
				if(!item.getTemplate().isHairAccessory())
					return null;
				break;
		}

		return enchantStone;
	}	
	
	public static int getFuncEnchant(ItemInstance item, Stats stat, int Level)
	{
		Level = item.getEnchantLevel();
		int overenchant = Math.max(0, Level - 3);
        
		int value = 0;
		switch(stat)
		{
			case SHIELD_DEFENCE:
			case MAGIC_DEFENCE:
			case POWER_DEFENCE:
			{
				return value += Level + overenchant * 2;
			}

			case MAX_HP:
			{
			    return value += EnchantHPBonusTable.getInstance().getHPBonus(item);
			}

			case MAGIC_ATTACK:
			{
				switch(item.getTemplate().getCrystalType().cry)
				{
					case ItemTemplate.CRYSTAL_S:
						value += 4 * (Level + overenchant);
						break;
					case ItemTemplate.CRYSTAL_A:
						value += 3 * (Level + overenchant);
						break;
					case ItemTemplate.CRYSTAL_B:
						value += 3 * (Level + overenchant);
						break;
					case ItemTemplate.CRYSTAL_C:
						value += 3 * (Level + overenchant);
						break;
					case ItemTemplate.CRYSTAL_D:
					case ItemTemplate.CRYSTAL_NONE:
						value += 2 * (Level + overenchant);
						break;
				}
				return value;
			}

			case POWER_ATTACK:
			{
				ItemType itemType = item.getItemType();
				boolean isBow = itemType == WeaponType.BOW || itemType == WeaponType.CROSSBOW;
				boolean isSword = (itemType == WeaponType.DUALFIST || itemType == WeaponType.DUAL || itemType == WeaponType.BIGSWORD || itemType == WeaponType.SWORD || itemType == WeaponType.RAPIER || itemType == WeaponType.ANCIENTSWORD) && item.getTemplate().getBodyPart() == ItemTemplate.SLOT_LR_HAND;
				switch(item.getTemplate().getCrystalType().cry)
				{
					case ItemTemplate.CRYSTAL_S:
						if(isBow)
							value += 10 * (Level + overenchant);
						else if(isSword)
							value += 6 * (Level + overenchant);
						else
							value += 5 * (Level + overenchant);
						break;
					case ItemTemplate.CRYSTAL_A:
						if(isBow)
							value += 8 * (Level + overenchant);
						else if(isSword)
							value += 5 * (Level + overenchant);
						else
							value += 4 * (Level + overenchant);
						break;
					case ItemTemplate.CRYSTAL_B:
					case ItemTemplate.CRYSTAL_C:
						if(isBow)
							value += 6 * (Level + overenchant);
						else if(isSword)
							value += 4 * (Level + overenchant);
						else
							value += 3 * (Level + overenchant);
						break;
					case ItemTemplate.CRYSTAL_D:
					case ItemTemplate.CRYSTAL_NONE:
						if(isBow)
							value += 4 * (Level + overenchant);
						else
							value += 2 * (Level + overenchant);
						break;
				}
				return value;
			}			
		}
		return value;
	}	
		

	public static boolean checkUseItem(Player player, ItemInstance item, boolean sendMsg)
	{
		if(player.isInStoreMode())
		{
			if(sendMsg)
			{
				if(PetDataTable.isPetControlItem(item))
					player.sendPacket(SystemMsg.YOU_CANNOT_SUMMON_DURING_A_TRADE_OR_WHILE_USING_A_PRIVATE_STORE);
				else
					player.sendPacket(SystemMsg.YOU_MAY_NOT_USE_ITEMS_IN_A_PRIVATE_STORE_OR_PRIVATE_WORK_SHOP);
			}
			return false;
		}

		int itemId = item.getItemId();
		if(player.isFishing() && (itemId < 6535 || itemId > 6540))
		{
			if(sendMsg)
				player.sendPacket(SystemMsg.YOU_CANNOT_DO_THAT_WHILE_FISHING_2);
			return false;
		}

		if(player.isSharedGroupDisabled(item.getTemplate().getReuseGroup()))
		{
			if(sendMsg)
				player.sendReuseMessage(item);
			return false;
		}

		if(!item.getTemplate().testCondition(player, item, sendMsg))
			return false;

		if(player.getInventory().isLockedItem(item))
			return false;

		if(item.getTemplate().isForPet())
		{
			if(sendMsg)
				player.sendPacket(SystemMsg.YOU_MAY_NOT_EQUIP_A_PET_ITEM);
			return false;
		}

		// Маги не могут вызывать Baby Buffalo Improved
		if(Config.ALT_IMPROVED_PETS_LIMITED_USE && player.isMageClass() && item.getItemId() == 10311)
		{
			if(sendMsg)
				player.sendPacket(new SystemMessage2(SystemMsg.S1_CANNOT_BE_USED_DUE_TO_UNSUITABLE_TERMS).addItemName(itemId));
			return false;
		}

		// Войны не могут вызывать Improved Baby Kookaburra
		if(Config.ALT_IMPROVED_PETS_LIMITED_USE && !player.isMageClass() && item.getItemId() == 10313)
		{
			if(sendMsg)
				player.sendPacket(new SystemMessage2(SystemMsg.S1_CANNOT_BE_USED_DUE_TO_UNSUITABLE_TERMS).addItemName(itemId));
			return false;
		}

		if(player.isUseItemDisabled())
		{
			if(sendMsg)
				player.sendPacket(new SystemMessage2(SystemMsg.S1_CANNOT_BE_USED_DUE_TO_UNSUITABLE_TERMS).addItemName(itemId));
			return false;
		}
		
		if(player.isOutOfControl())
		{
			if(sendMsg)
				player.sendActionFailed();
			return false;
		}
		return true;
	}

	public static boolean useItem(Player player, ItemInstance item, boolean ctrl, boolean sendMsg)
	{
		if(!checkUseItem(player, item, sendMsg))
			return false;

		boolean success = item.getTemplate().getHandler().useItem(player, item, ctrl);
		if(success)
		{
			long nextTimeUse = item.getTemplate().getReuseType().next(item);
			if(nextTimeUse > System.currentTimeMillis())
			{
				TimeStamp timeStamp = new TimeStamp(item.getItemId(), nextTimeUse, item.getTemplate().getReuseDelay());
				player.addSharedGroupReuse(item.getTemplate().getReuseGroup(), timeStamp);

				if(item.getTemplate().getReuseDelay() > 0)
					player.sendPacket(new ExUseSharedGroupItem(item.getTemplate().getDisplayReuseGroup(), timeStamp));
			}
			return true;
		}
		return false;
	}
}
