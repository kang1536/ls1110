package jf.gameserver.model.items.listeners;

import java.util.ArrayList;
import java.util.List;

import jf.gameserver.Config;
import jf.gameserver.cache.Msg;
import jf.gameserver.data.xml.holder.ArmorSetsHolder;
import jf.gameserver.listener.inventory.OnEquipListener;
import jf.gameserver.model.ArmorSet;
import jf.gameserver.model.Playable;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.items.Inventory;
import jf.gameserver.model.items.ItemEquipResult;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.network.l2.s2c.SkillList;


public final class ArmorSetListener implements OnEquipListener
{
	private static final ArmorSetListener _instance = new ArmorSetListener();

	public static ArmorSetListener getInstance()
	{
		return _instance;
	}

	@Override
	public void onEquip(ItemEquipResult result, int slot, ItemInstance item, Playable actor)
	{
		if(!item.isEquipable())
			return;

		Player player = (Player) actor;

		// checks if there is armorset for chest item that player worns
		List<ArmorSet> armorSets = ArmorSetsHolder.getInstance().getArmorSets(item.getItemId());
		if(armorSets == null || armorSets.isEmpty())
			return;

		boolean update = false;
		// checks if equipped item is part of set
		for(ArmorSet armorSet : armorSets)
		{
			// checks if equipped item is part of set
			if(armorSet.containItem(slot, item.getItemId()))
			{
				List<Skill> skills = armorSet.getSkills(armorSet.getEquipedSetPartsCount(player));
				for(Skill skill : skills)
				{
					player.addSkill(skill, false);
					update = true;
				}

				if(armorSet.containAll(player))
				{
					if(armorSet.containShield(player)) // has shield from set
					{
						skills = armorSet.getShieldSkills();
						for(Skill skill : skills)
						{
							player.addSkill(skill, false);
							update = true;
						}
					}

					int enchantLevel = armorSet.getEnchantLevel(player);
					if(enchantLevel >= Config.ENCHANT_LV1) // has all parts of set enchanted to 6 or more
					{
						skills = armorSet.getEnchant6skills();
						for(Skill skill : skills)
						{
							player.addSkill(skill, false);
							update = true;
						}
					}
					if(enchantLevel >= Config.ENCHANT_LV2) // has all parts of set enchanted to 7 or more
					{
						skills = armorSet.getEnchant7skills();
						for(Skill skill : skills)
						{
							player.addSkill(skill, false);
							update = true;
						}
					}
					if(enchantLevel >= Config.ENCHANT_LV3) // has all parts of set enchanted to 8 or more
					{
						skills = armorSet.getEnchant8skills();
						for(Skill skill : skills)
						{
							player.addSkill(skill, false);
							update = true;
						}
					}
					if(enchantLevel >= Config.ENCHANT_LV4) // has all parts of set enchanted to 9 or more
					{
						skills = armorSet.getEnchant9skills();
						for(Skill skill : skills)
						{
							player.addSkill(skill, false);
							update = true;
						}
					}
					if(enchantLevel >= Config.ENCHANT_LV5) // has all parts of set enchanted to 10 or more
					{
						skills = armorSet.getEnchant10skills();
						for(Skill skill : skills)
						{
							player.addSkill(skill, false);
							update = true;
						}
					}					
					player.setArmorSetEnchant(enchantLevel);
				}
			}
			else if(armorSet.containShield(item.getItemId()) && armorSet.containAll(player))
			{
				List<Skill> skills = armorSet.getShieldSkills();
				for(Skill skill : skills)
				{
					player.addSkill(skill, false);
					update = true;
				}
			}
		}

		if(update)
		{
			result.sendSkillList = true;
			result.sendChanges = true;
		}
	}

	@Override
	public void onUnequip(ItemEquipResult result, int slot, ItemInstance item, Playable actor)
	{
		if(!item.isEquipable())
			return;

		Player player = (Player) actor;
		List<ArmorSet> armorSets = ArmorSetsHolder.getInstance().getArmorSets(item.getItemId());
		if(armorSets == null || armorSets.isEmpty())
			return;
		boolean update = false;
		for(ArmorSet armorSet : armorSets)
		{
			boolean remove = false;
			boolean setPartUneqip = false;
			List<Skill> removeSkillId1 = new ArrayList<Skill>(); // set skill
			List<Skill> removeSkillId2 = new ArrayList<Skill>(); // shield skill
			List<Skill> removeSkillId3 = new ArrayList<Skill>(); // enchant +6 skill
			List<Skill> removeSkillId4 = new ArrayList<Skill>(); // enchant +7 skill
			List<Skill> removeSkillId5 = new ArrayList<Skill>(); // enchant +8 skill
			List<Skill> removeSkillId6 = new ArrayList<Skill>(); // enchant +9 skill
			List<Skill> removeSkillId7 = new ArrayList<Skill>(); // enchant +10 skill

			if(armorSet.containItem(slot, item.getItemId())) // removed part of set
			{
				remove = true;
				setPartUneqip = true;
				removeSkillId1 = armorSet.getSkillsToRemove();
				removeSkillId2 = armorSet.getShieldSkills();
				removeSkillId3 = armorSet.getEnchant6skills();
				removeSkillId4 = armorSet.getEnchant7skills();
				removeSkillId5 = armorSet.getEnchant8skills();
				removeSkillId6 = armorSet.getEnchant9skills();
				removeSkillId7 = armorSet.getEnchant10skills();
			}
			else if(armorSet.containShield(item.getItemId())) // removed shield
			{
				remove = true;
				removeSkillId2 = armorSet.getShieldSkills();
			}

			if(remove)
			{
				for(Skill skill : removeSkillId1)
				{
					player.removeSkill(skill, false);
					update = true;
				}
				for(Skill skill : removeSkillId2)
				{
					player.removeSkill(skill);
					update = true;
				}
				for(Skill skill : removeSkillId3)
				{
					player.removeSkill(skill);
					update = true;
				}
				for(Skill skill : removeSkillId4)
				{
					player.removeSkill(skill);
					update = true;
				}
				for(Skill skill : removeSkillId5)
				{
					player.removeSkill(skill);
					update = true;
				}
				for(Skill skill : removeSkillId6)
				{
					player.removeSkill(skill);
					update = true;
				}
				for(Skill skill : removeSkillId7)
				{
					player.removeSkill(skill);
					update = true;
				}				
				player.setArmorSetEnchant(0);
			}

			List<Skill> skills = armorSet.getSkills(armorSet.getEquipedSetPartsCount(player));
			for(Skill skill : skills)
			{
				player.addSkill(skill, false);
				update = true;
			}
		}

		if(update)
		{
			if(!player.getInventory().isRefresh)
			{
				// При снятии вещей из состава S80 или S84 сета снимаем плащ
				if(!player.getOpenCloak() && player.getInventory().setPaperdollItem(Inventory.PAPERDOLL_BACK, null) != null)
					player.sendPacket(Msg.THE_CLOAK_EQUIP_HAS_BEEN_REMOVED_BECAUSE_THE_ARMOR_SET_EQUIP_HAS_BEEN_REMOVED);
			}

			result.sendSkillList = true;
			result.sendChanges = true;
			result.refreshEquip = true;
		}
	}
}