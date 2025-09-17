package jf.gameserver.model.items.listeners;

import jf.gameserver.listener.inventory.OnEquipListener;
import jf.gameserver.model.Playable;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.items.ItemEquipResult;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.network.l2.s2c.SkillCoolTime;
import jf.gameserver.network.l2.s2c.SkillList;
import jf.gameserver.stats.Formulas;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.templates.item.EtcItemTemplate.EtcItemType;
import jf.gameserver.templates.item.ItemTemplate;

public final class ItemSkillsListener implements OnEquipListener
{
	private static final ItemSkillsListener _instance = new ItemSkillsListener();

	public static ItemSkillsListener getInstance()
	{
		return _instance;
	}

	@Override
	public void onUnequip(ItemEquipResult result, int slot, ItemInstance item, Playable actor)
	{
		Player player = (Player)actor;

		Skill[] itemSkills = null;
		Skill enchant4Skill = null;
		Skill enchant15Skill = null;		

		ItemTemplate it = item.getTemplate();

		itemSkills = it.getAttachedSkills();

		enchant4Skill = it.getEnchant4Skill();
		enchant15Skill = it.getEnchant15Skill();

		player.removeTriggers(it);

		if(itemSkills != null && itemSkills.length > 0)
		{
			for(Skill itemSkill : itemSkills)
			{
				if(itemSkill.getId() >= 26046 && itemSkill.getId() <= 26048)
				{
					int level = player.getSkillLevel(itemSkill.getId());
					int newlevel = level - 1;
					if(newlevel > 0)
						player.addSkill(SkillTable.getInstance().getInfo(itemSkill.getId(), newlevel), false);
					else
						player.removeSkillById(itemSkill.getId());
				}
				else
				{
					player.removeSkill(itemSkill, false);
				}
			}
		}

		if(enchant4Skill != null)
			player.removeSkill(enchant4Skill, false);
			
		if(enchant15Skill != null)
			player.removeSkill(enchant15Skill, false);			

		if(itemSkills != null && itemSkills.length > 0 || enchant4Skill != null || enchant15Skill != null)
		{
			result.sendSkillList = true;
			result.sendChanges = true;
			result.refreshEquip = true;
		}
	}

	@Override
	public void onEquip(ItemEquipResult result, int slot, ItemInstance item, Playable actor)
	{
		Player player = (Player)actor;

		Skill[] itemSkills = null;
		Skill enchant4Skill = null;
		Skill enchant15Skill = null;

		ItemTemplate it = item.getTemplate();

		itemSkills = it.getAttachedSkills();

		if(item.getEnchantLevel() >= 4)
			enchant4Skill = it.getEnchant4Skill();
			
		if(item.getEnchantLevel() >= 15)
			enchant15Skill = it.getEnchant15Skill();			

		// Для оружия при несоотвествии грейда скилы не выдаем
		if(it.getType2() == ItemTemplate.TYPE2_WEAPON && player.getWeaponsExpertisePenalty() > 0)
			return;
		
		player.addTriggers(it);
		
		if (it.getItemType() == EtcItemType.RUNE)
		{
			if(itemSkills.length > 0)
		    {
				for (Skill itemSkill : itemSkills)
				{
					int skillsCount = 1;
					for (ItemInstance ii : player.getInventory().getItems())
					{
						if (ii == item)
						{
							continue;
						}

						ItemTemplate Temp = ii.getTemplate();
						if (Temp.getItemType() == EtcItemType.RUNE)
						{
							for (Skill se : Temp.getAttachedSkills())
							{
								if (se == itemSkill)
								{
									skillsCount++;
									break;
								}
							}
						}
					}

                    int getMaxSkillLevel = SkillTable.getInstance().getMaxLevel(itemSkill.getId());
					int skillLevel = Math.min(getMaxSkillLevel, skillsCount);
					Skill skillEntry = SkillTable.getInstance().getInfo(itemSkill.getId(), skillLevel);
					if (skillEntry != null)
					{
						player.addSkill(skillEntry);
						result.sendSkillList = true;
					}
				}
			}	
	    }		

		if(itemSkills.length > 0)
		{
			for(Skill itemSkill : itemSkills)
			{				
				if(itemSkill.getId() >= 26046 && itemSkill.getId() <= 26048)
				{
					int level = player.getSkillLevel(itemSkill.getId());
					int newlevel = level;
					if(level > 0)
					{
						if(SkillTable.getInstance().getInfo(itemSkill.getId(), level + 1) != null)
							newlevel = level + 1;
					}
					else
						newlevel = 1;

					if(newlevel != level)
					{
						player.addSkill(SkillTable.getInstance().getInfo(itemSkill.getId(), newlevel), false);
						result.sendSkillList = true;
					}
				}
				else if(player.getSkillLevel(itemSkill.getId()) < itemSkill.getLevel())
				{
					player.addSkill(itemSkill, false);
					result.sendSkillList = true;

					if(itemSkill.isActive())
					{
						long reuseDelay = Formulas.calcSkillReuseDelay(player, itemSkill);
						reuseDelay = Math.min(reuseDelay, 30000);

						if(reuseDelay > 0 && !player.isSkillDisabled(itemSkill))
						{
							player.disableSkill(itemSkill, reuseDelay);
							result.sendSkillCollTime = true;
						}
					}
				}
			}
		}

		if(enchant4Skill != null)
		{
			player.addSkill(enchant4Skill, false);
			result.sendSkillList = true;
		}

		if(enchant15Skill != null && enchant4Skill != null)
		{
			player.addSkill(enchant15Skill, false);
			player.removeSkill(enchant4Skill, false);
			result.sendSkillList = true;
		}		
		result.sendChanges = true;
	}
}