package jf.gameserver.network.l2.c2s;

import java.util.List;

import jf.commons.dao.JdbcEntityState;
import jf.commons.util.Rnd;
import jf.gameserver.data.xml.holder.EnchantItemHolder;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.model.instances.WarehouseInstance;
import jf.gameserver.model.Player;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.items.PcInventory;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.EnchantResult;
import jf.gameserver.network.l2.s2c.InventoryUpdate;
import jf.gameserver.network.l2.s2c.MagicSkillUse;
import jf.gameserver.network.l2.s2c.SystemMessage;
import jf.gameserver.templates.item.ItemTemplate;
import jf.gameserver.templates.item.support.EnchantScroll;
import jf.gameserver.templates.item.support.EnchantStone;
import jf.gameserver.templates.item.support.EnchantVariation;
import jf.gameserver.templates.item.support.EnchantVariation.EnchantLevel;
import jf.gameserver.templates.item.support.FailResultType;
import jf.gameserver.utils.ItemFunctions;
import jf.gameserver.utils.Log;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RequestEnchantItem extends L2GameClientPacket
{
	private static final int ENCHANT_DELAY = 1500;

	private static final Logger _log = LoggerFactory.getLogger(RequestEnchantItem.class);

	private static final int SUCCESS_VISUAL_EFF_ID = 5965;
	private static final int FAIL_VISUAL_EFF_ID = 5949;

	private int _objectId, _catalystObjId;

	@Override
	protected void readImpl()
	{
		_objectId = readD();
		_catalystObjId = readD();
	}

	@Override
	protected void runImpl()
	{
		final Player player = getClient().getActiveChar();
		if(player == null)
			return;

		player.isntAfk();

		if(player.isActionsDisabled())
		{
			player.setEnchantScroll(null);
			player.sendActionFailed();
			return;
		}

		if(player.isInTrade())
		{
			player.setEnchantScroll(null);
			player.sendActionFailed();
			return;
		}

		if(System.currentTimeMillis() <= (player.getLastEnchantItemTime() + ENCHANT_DELAY))
		{
			player.setEnchantScroll(null);
			player.sendActionFailed();
			return;
		}

		if(player.isInStoreMode())
		{
			player.setEnchantScroll(null);
			player.sendPacket(EnchantResult.CANCEL);
			player.sendPacket(SystemMsg.YOU_CANNOT_ENCHANT_WHILE_OPERATING_A_PRIVATE_STORE_OR_PRIVATE_WORKSHOP);
			player.sendActionFailed();
			return;
		}
		
		final List<NpcInstance> wh = player.getAroundNpc(200, 200);

		for (NpcInstance warehouse : wh)
		{
			if (warehouse instanceof WarehouseInstance)
			{
				player.sendMessage("禁止使用仓库强化.");
				return;
			}
		}				

		final PcInventory inventory = player.getInventory();
		inventory.writeLock();
		try
		{
			final ItemInstance item = inventory.getItemByObjectId(_objectId);
			final ItemInstance scroll = player.getEnchantScroll();

			ItemInstance catalyst = _catalystObjId > 0 ? inventory.getItemByObjectId(_catalystObjId) : null;
			EnchantStone enchantStone = ItemFunctions.getEnchantStone(item, catalyst);
			if(enchantStone == null)
				catalyst = null;

			if(item == null || scroll == null)
			{
				player.sendActionFailed();
				return;
			}

			final EnchantScroll enchantScroll = EnchantItemHolder.getInstance().getEnchantScroll(scroll.getItemId());
			if(enchantScroll == null)
			{
				player.sendActionFailed();
				return;
			}

			if(item.getEnchantLevel() < enchantScroll.getMinEnchant() || enchantScroll.getMaxEnchant() != -1 && item.getEnchantLevel() >= enchantScroll.getMaxEnchant())
			{
				player.sendPacket(EnchantResult.CANCEL);
				player.sendPacket(SystemMsg.INAPPROPRIATE_ENCHANT_CONDITIONS);
				player.sendActionFailed();
				return;
			}

			if(enchantScroll.getItems().size() > 0)
			{
				if(!enchantScroll.getItems().contains(item.getItemId()))
				{
					player.sendPacket(EnchantResult.CANCEL);
					player.sendPacket(SystemMsg.DOES_NOT_FIT_STRENGTHENING_CONDITIONS_OF_THE_SCROLL);
					player.sendActionFailed();
					return;
				}
			}
			else
			{
				if(!enchantScroll.containsGrade(item.getCrystalType()))
				{
					player.sendPacket(EnchantResult.CANCEL);
					player.sendPacket(SystemMsg.DOES_NOT_FIT_STRENGTHENING_CONDITIONS_OF_THE_SCROLL);
					player.sendActionFailed();
					return;
				}

				final int itemType = item.getTemplate().getType2();
				switch(enchantScroll.getType())
				{
					case ARMOR:
						if(itemType == ItemTemplate.TYPE2_WEAPON || item.getTemplate().isHairAccessory())
						{
							player.sendPacket(EnchantResult.CANCEL);
							player.sendPacket(SystemMsg.DOES_NOT_FIT_STRENGTHENING_CONDITIONS_OF_THE_SCROLL);
							player.sendActionFailed();
							return;
						}
						break;
					case WEAPON:
						if(itemType == ItemTemplate.TYPE2_SHIELD_ARMOR || itemType == ItemTemplate.TYPE2_ACCESSORY || item.getTemplate().isHairAccessory())
						{
							player.sendPacket(EnchantResult.CANCEL);
							player.sendPacket(SystemMsg.DOES_NOT_FIT_STRENGTHENING_CONDITIONS_OF_THE_SCROLL);
							player.sendActionFailed();
							return;
						}
						break;
					case HAIR_ACCESSORY:
						if(!item.getTemplate().isHairAccessory())
						{
							player.sendPacket(EnchantResult.CANCEL);
							player.sendPacket(SystemMsg.DOES_NOT_FIT_STRENGTHENING_CONDITIONS_OF_THE_SCROLL);
							player.sendActionFailed();
							return;
						}
						break;
				}
			}

			if(!enchantScroll.getItems().contains(item.getItemId()) && !item.canBeEnchanted(false))
			{
				player.sendPacket(EnchantResult.CANCEL);
				player.sendPacket(SystemMsg.INAPPROPRIATE_ENCHANT_CONDITIONS);
				player.sendActionFailed();
				return;
			}

			final EnchantVariation variation = EnchantItemHolder.getInstance().getEnchantVariation(enchantScroll.getVariationId());
			if(variation == null)
			{
				player.sendActionFailed();
				_log.warn("RequestEnchantItem: Cannot find variation ID[" + enchantScroll.getVariationId() + "] for enchant scroll ID[" + enchantScroll.getItemId() + "]!");
				return;
			}

			int minEnchantSteep = enchantScroll.getMinEnchantStep();
			int maxEnchantSteep = enchantScroll.getMaxEnchantStep();
			if(enchantStone != null)
			{
				minEnchantSteep = Math.max(minEnchantSteep, enchantStone.getMinEnchantStep());
				maxEnchantSteep = Math.max(maxEnchantSteep, enchantStone.getMaxEnchantStep());
			}

			int newEnchantLvl = item.getEnchantLevel() + Rnd.get(minEnchantSteep, maxEnchantSteep);
			newEnchantLvl = Math.min(newEnchantLvl, enchantScroll.getMaxEnchant());
			if(newEnchantLvl < item.getEnchantLevel()) //  А вдруг?
			{
				player.sendPacket(EnchantResult.CANCEL);
				player.sendActionFailed();
				return;
			}

			final EnchantLevel enchantLevel = variation.getLevel(item.getEnchantLevel() + 1);
			if(enchantLevel == null)
			{
				player.sendActionFailed();
				_log.warn("RequestEnchantItem: Cannot find variation ID[" + enchantScroll.getVariationId() + "] enchant level[" + (item.getEnchantLevel() + 1) + "] for enchant scroll ID[" + enchantScroll.getItemId() + "]!");
				return;
			}

			if(!inventory.destroyItem(scroll, 1L) || catalyst != null && !inventory.destroyItem(catalyst, 1L))
			{
				player.sendPacket(EnchantResult.CANCEL);
				player.sendActionFailed();
				return;
			}

			double chance = enchantLevel.getBaseChance();
			if(item.getTemplate().getBodyPart() == ItemTemplate.SLOT_FULL_ARMOR)
				chance = enchantLevel.getFullBodyChance();
			else if(item.getTemplate().isMagicWeapon())
				chance = enchantLevel.getMagicWeaponChance();

			if(enchantStone != null)
				chance += enchantStone.getChance();

			chance += player.getPremiumAccount().getBonus().getEnchantChance();
			chance += player.getVIP().getTemplate().getEnchantChanceBonus();

			/*if(item.getCrystalType() != ItemTemplate.Grade.NONE)
				chance *= player.getEnchantChanceModifier();*/

			chance = Math.min(100, chance);

			boolean equipped = false;
			if(equipped = item.isEquipped())
			{
				inventory.isRefresh = true;
				inventory.unEquipItem(item);
			}

			if(Rnd.chance(chance))
			{
				boolean isBlessedScroll = ItemFunctions.isBlessedEnchantScroll(enchantScroll.getItemId());
				boolean isCrystalScroll = ItemFunctions.isCrystallEnchantScroll(enchantScroll.getItemId());

				// success
				if (isBlessedScroll)
					player.getCounters().enchantBlessedSucceeded++;
				else if (!isBlessedScroll && !isCrystalScroll)
					player.getCounters().enchantNormalSucceeded++;							
				
				item.setEnchantLevel(newEnchantLvl);
				item.setJdbcState(JdbcEntityState.UPDATED);
				item.update();

				if(equipped)
				{
					inventory.equipItem(item);
					inventory.isRefresh = false;
				}

				player.sendPacket(new InventoryUpdate().addModifiedItem(item));

				player.sendPacket(EnchantResult.SUCESS);

				if(enchantLevel.haveSuccessVisualEffect())
				{
					player.broadcastPacket(new SystemMessage(SystemMessage.C1_HAS_SUCCESSFULY_ENCHANTED_A__S2_S3).addName(player).addNumber(item.getEnchantLevel()).addItemName(item.getItemId()));
					player.broadcastPacket(new MagicSkillUse(player, player, SUCCESS_VISUAL_EFF_ID, 1, 500, 1500));
				}
				Log.LogEvent(player.getName(), player.getIP(), "EnchantItem", "Success to enchant Item:", item.getName(),"(objId: "+_objectId+")", "to +"+item.getEnchantLevel()+"");

				//player.getListeners().onEnchantItem(item, true);
			}
			else
			{
				FailResultType resultType = enchantScroll.getResultType();
				if(enchantStone != null && enchantStone.getResultType().ordinal() > resultType.ordinal())
					resultType = enchantStone.getResultType();

				switch(resultType)
				{
					case CRYSTALS:
						if(item.isEquipped())
							player.sendDisarmMessage(item);

						if(!inventory.destroyItem(item, 1L))
						{
							player.sendActionFailed();
							return;
						}

						int crystalId = item.getCrystalType().cry;
						if(crystalId > 0 && item.getCrystalCountOnEchant() > 0 && !item.isFlagNoCrystallize())
						{
							int crystalAmount = item.getCrystalCountOnEchant();

							player.sendPacket(new EnchantResult(1, crystalId, crystalAmount));
							ItemFunctions.addItem(player, crystalId, crystalAmount, true);
						}
						else
							player.sendPacket(EnchantResult.FAILED_NO_CRYSTALS);

						if(enchantScroll.showFailEffect())
							player.broadcastPacket(new MagicSkillUse(player, player, FAIL_VISUAL_EFF_ID, 1, 500, 1500));
						break;
					case DROP_ENCHANT:
						int enchantDropCount = enchantScroll.getEnchantDropCount();
						if(enchantStone != null && enchantStone.getEnchantDropCount() < enchantDropCount)
							enchantDropCount = enchantStone.getEnchantDropCount();

						item.setEnchantLevel(Math.max(item.getEnchantLevel() - enchantDropCount, 0));
						item.setJdbcState(JdbcEntityState.UPDATED);
						item.update();

						if(equipped)
						{
							inventory.equipItem(item);
							inventory.isRefresh = false;
						}

						player.sendPacket(new InventoryUpdate().addModifiedItem(item));
						player.sendPacket(SystemMsg.THE_BLESSED_ENCHANT_FAILED);
						player.sendPacket(EnchantResult.BLESSED_FAILED);
						break;
					case NOTHING:
						player.sendPacket(EnchantResult.ANCIENT_FAILED);
						break;
				}
				//player.getListeners().onEnchantItem(item, false);
			}
		}
		finally
		{
			inventory.writeUnlock();
			player.setEnchantScroll(null);
			player.updateStats();
		}

		player.setLastEnchantItemTime(System.currentTimeMillis());
	}
}