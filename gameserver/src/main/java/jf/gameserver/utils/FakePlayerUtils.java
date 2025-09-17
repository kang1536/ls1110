package jf.gameserver.utils;

import java.io.File;
import java.io.FileReader;
import java.io.LineNumberReader;
import java.util.ArrayList;
import java.util.List;

import org.napile.primitive.lists.IntList;
import org.napile.primitive.lists.impl.ArrayIntList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jf.commons.util.Rnd;
import jf.gameserver.Config;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.ai.FakeAI;
import jf.gameserver.data.xml.holder.FakeItemHolder;
import jf.gameserver.data.xml.holder.ItemHolder;
import jf.gameserver.handler.items.IItemHandler;
import jf.gameserver.model.Player;
import jf.gameserver.model.base.ClassId;
import jf.gameserver.model.base.Element;
import jf.gameserver.model.base.Race;
import jf.gameserver.model.items.Inventory;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.Servitor;
import jf.gameserver.network.l2.s2c.Say2;
import jf.gameserver.network.l2.c2s.Say2C;
import jf.gameserver.network.l2.components.ChatType;
import jf.gameserver.templates.item.ItemTemplate;
import jf.gameserver.templates.item.ItemTemplate.Grade;
import jf.gameserver.templates.item.WeaponTemplate;

/**
 LIO 
 30.01.2016
 */
//TODO: Добавить задержку между одеванием предметов.
//TODO: Продумать одевание предметов, шанс, момент, время и т.д.
//TODO: Переписать эту дичь.
public class FakePlayerUtils
{
	private static final Logger _log = LoggerFactory.getLogger(FakePlayerUtils.class);

    private static final String[] PKC_MESSAGES;
    private static final String[] VICTORY_MESSAGES;
	private static String[] PM_MESSAGES = new String[0];
	private static String[] SHOUT_MESSAGES = new String[0];
	private static String[] TRADE_MESSAGES = new String[0];
	private static String[] PARTY_MESSAGES = new String[0];
	private static String[] SIEGEWAR_MESSAGES = new String[0];
	
    static 
	{
        SHOUT_MESSAGES = readMessagesFromFile("data/fake_players/shout_messages.txt");
        PM_MESSAGES = readMessagesFromFile("data/fake_players/private_messages.txt");
        TRADE_MESSAGES = readMessagesFromFile("data/fake_players/trade_messages.txt");
        PARTY_MESSAGES = readMessagesFromFile("data/fake_players/party_messages.txt");
        SIEGEWAR_MESSAGES = readMessagesFromFile("data/fake_players/siegeWar_message.txt");
        PKC_MESSAGES = readMessagesFromFile("data/fake_players/PKC_messages.txt");
        VICTORY_MESSAGES = readMessagesFromFile("data/fake_players/victory_messages.txt");
    }

    private static String[] readMessagesFromFile(String filePath) 
	{
        List<String> messages = new ArrayList<>();
        File file = new File(Config.DATAPACK_ROOT, filePath);
        try (LineNumberReader reader = new LineNumberReader(new FileReader(file))) 
		{
            String line;
            while ((line = reader.readLine()) != null)
			{
                messages.add(line);
            }
        } 
		catch (Exception e) 
		{
            _log.error("Error reading file: {}", filePath, e);
        }
        return messages.toArray(new String[messages.size()]);
    }	

	public static void writeInPrivateChat(FakeAI ai, String receiver, String msg)
	{
        if (Config.CHAT_BOT) 
		{
            ThreadPoolManager.getInstance().schedule(() -> Say2C.writeToChat(ai.getActor(), msg, ChatType.TELL, receiver), Rnd.get(3000, 20000));
        }
        else 
		{
            writeInPrivateChatOnChatBot(ai,receiver);
        }
	}
	
    public static void writeInPrivateChatOnChatBot(final FakeAI ai, final String receiver) 
	{
        if (Rnd.chance(80)) 
		{
            ThreadPoolManager.getInstance().schedule(() -> Say2C.writeToChat(ai.getActor(), Rnd.get(PM_MESSAGES), ChatType.TELL, receiver), Rnd.get(3000, 20000));
        }
    }	
	
    public static void writeToPartyChat(FakeAI ai) 
	{
        if (Rnd.chance(10)) 
		{
            Say2C.writeToChat(ai.getActor(), Rnd.get(PARTY_MESSAGES), ChatType.PARTY, null);
        }
    }
    
    public static void writeHelpChat(FakeAI ai) 
	{
        if (Rnd.chance(10)) 
		{
            String[] PARTY_MESSAGESs = { "我要挂了！！", "快帮我++", "要挂了，快跑吖~~~", "999999999" };
            Say2C.writeToChat(ai.getActor(), Rnd.get(PARTY_MESSAGESs), ChatType.PARTY, null);
        }
    }
    
    public static void writeCtFChat(FakeAI ai) 
	{
        if (Rnd.chance(10)) 
		{
            String[] CtF_MESSAGESs = { "我拿到旗子了！！！！！！", "我拿到旗子了!保护我！！", "我拿到旗子了!快帮我++", "我拿到旗子了!快跑吖~~~", "我拿到旗子了!哈哈哈。。。" };
			Say2C.writeToChat(ai.getActor(), Rnd.get(CtF_MESSAGESs), ChatType.ALL, null);
        }
    }
    
    public static void writeCtFOtherChat(FakeAI ai) 
	{
        if (Rnd.chance(5)) 
		{
            String[] CtF_MESSAGESs = { "对面的，你们输定了.", "注意站位，别被对面刺客切了！", "我去抢旗，兄弟们跟我冲！", "兄弟们，让对面看看我们的实力！", "哈哈哈。。。", "别让他们冲散了，集中火力打扛旗子的！", "别恋战，打扛旗子的！！", "注意敌人法师，我来吸引火力！", "抢对面旗子，快速解决战斗！", "我来吸引火力，你们趁机进攻！", "别分散，保持阵型前进！", "对面的投降吧，你们没有胜算了！", "我们的装备比你们好，你们输定了！", "不要放弃，我们还有翻盘的机会！", "我来抗伤害，你们输出！", "别让他们分散，集中火力！", "你们这水平也敢来PvP？" };
			Say2C.writeToChat(ai.getActor(), Rnd.get(CtF_MESSAGESs), ChatType.ALL, null);
        }
    }

    public static void writePKCChat(final FakeAI ai) 
	{
        if (Rnd.chance(2)) 
		{
            Say2C.writeToChat(ai.getActor(), Rnd.get(PKC_MESSAGES), ChatType.ALL, null);
        }
    }
    
    public static void writeVictoryChat(final FakeAI ai) 
	{
        if (Rnd.chance(10)) 
		{
            Say2C.writeToChat(ai.getActor(), Rnd.get(VICTORY_MESSAGES), ChatType.ALL, null);
        }
    }	

	public static void writeToShoutChat(FakeAI ai)
	{
		if(SHOUT_MESSAGES.length > 0 && Rnd.chance(10))
		{
			Say2C.writeToChat(ai.getActor(), Rnd.get(SHOUT_MESSAGES), ChatType.SHOUT, null);
		}
	}
	
    public static void writeSiegeWarChat(FakeAI ai) 
	{
        if (SIEGEWAR_MESSAGES.length > 0 && Rnd.chance(10))
		{
            Say2C.writeToChat(ai.getActor(), Rnd.get(SIEGEWAR_MESSAGES), ChatType.ALL, null);
        }
    }	

	public static boolean checkInventory(FakeAI ai)
	{
		Player player = ai.getActor();
		
        if (player.isInStoreMode()) 
		{
            return false;
        }
		
		Inventory inventory = player.getInventory();

		int equipedGrade = player.getVarInt("equiped_grade", 0);
		int expertiseIndex = player.getExpertiseIndex();

		IntList equip = new ArrayIntList();

		inventory.writeLock();
		try
		{
			boolean checkWeapon = inventory.getPaperdollItem(Inventory.PAPERDOLL_RHAND) == null;

			boolean checkHead = inventory.getPaperdollItem(Inventory.PAPERDOLL_HEAD) == null;
			boolean checkGloves = inventory.getPaperdollItem(Inventory.PAPERDOLL_GLOVES) == null;
			boolean checkChest = inventory.getPaperdollItem(Inventory.PAPERDOLL_CHEST) == null;
			boolean checkLegs = inventory.getPaperdollItem(Inventory.PAPERDOLL_LEGS) == null;
			boolean checkFeet = inventory.getPaperdollItem(Inventory.PAPERDOLL_FEET) == null;
			boolean checkArmor = /*checkHead && checkGloves && checkFeet && */checkChest && checkLegs;

			boolean checkREar = inventory.getPaperdollItem(Inventory.PAPERDOLL_REAR) == null;
			boolean checkLEar = inventory.getPaperdollItem(Inventory.PAPERDOLL_LEAR) == null;
			boolean checkNeck = inventory.getPaperdollItem(Inventory.PAPERDOLL_NECK) == null;
			boolean checkRFinger = inventory.getPaperdollItem(Inventory.PAPERDOLL_RFINGER) == null;
			boolean checkLFinger = inventory.getPaperdollItem(Inventory.PAPERDOLL_LFINGER) == null;
			boolean checkAccessory = checkREar && checkLEar && checkNeck && checkRFinger && checkLFinger;

			boolean checkHair = inventory.getPaperdollItem(Inventory.PAPERDOLL_HAIR) == null;
			boolean checkDHair = inventory.getPaperdollItem(Inventory.PAPERDOLL_DHAIR) == null;
			boolean checkHairs = player.getLevel() >= 40 && checkHair && checkDHair;

			ItemInstance CloakItem = inventory.getPaperdollItem(Inventory.PAPERDOLL_BACK);
			boolean checkCloak = CloakItem == null;

			boolean checkAllEquip = (equipedGrade == 0 || equipedGrade < expertiseIndex) && Rnd.chance(player.getLevel());

			if(checkAllEquip)
				player.setVar("equiped_grade", expertiseIndex);

			if(checkAllEquip || checkAccessory)
				equip.addAll(FakeItemHolder.getInstance().getRandomItems(player, "Accessory", expertiseIndex));

			if(checkAllEquip || checkArmor)
				equip.addAll(FakeItemHolder.getInstance().getRandomItems(player, "Armor", expertiseIndex));

			if(checkAllEquip || checkWeapon)
				equip.addAll(FakeItemHolder.getInstance().getRandomItems(player, "Weapon", expertiseIndex));

			if(checkAllEquip && (checkHairs && Rnd.chance(25) || Rnd.chance(5)))
			{
				IntList hairs = FakeItemHolder.getInstance().getHairAccessories();
				if(!hairs.isEmpty())
					equip.add(Rnd.get(hairs.toArray()));
			}

           
			if(checkCloak && Rnd.chance(10))
			{
				IntList cloaks = FakeItemHolder.getInstance().getCloaks();
				if(!cloaks.isEmpty())
					equip.add(Rnd.get(cloaks.toArray()));
			}

			for(int itemId : equip.toArray())
				addAndEquip(ai, itemId);

			ItemInstance[] items = inventory.getItems();
			for(ItemInstance item : items)
			{
                if (item.getItemId() == ItemTemplate.ITEM_ID_ADENA || item.isEquipped()) 
				{
                    continue;
                }
            
                if (item.getItemId() != 1785 && item.getItemId() != 3031 && item.getItemId() != 1461 && item.getItemId() != 1458 && item.getItemId() != 1459) 
				{
                    inventory.destroyItem(item);
                }
			}
		}
		finally
		{
			inventory.writeUnlock();
		}

		addArrow(player);
		addShot(player);

        ensureItemCount(inventory, player, 1785, 1000);
        ensureItemCount(inventory, player, 3031, 1000);
        ensureItemCount(inventory, player, 1461, 50, 200);
        if (player.getClassId().isOfRace(Race.DWARF)) 
		{
            ensureItemCount(inventory, player, 1458, 50, 200);
            ensureItemCount(inventory, player, 1459, 50, 200);
        }

        checkAutoShots(ai);
		return !equip.isEmpty();
	}
	
    private static void ensureItemCount(Inventory inventory, Player player, int itemId, int minCount) 
	{
        ensureItemCount(inventory, player, itemId, minCount, minCount);
    }

    private static void ensureItemCount(Inventory inventory, Player player, int itemId, int minCount, int addCount) 
	{
        if (inventory.getCountOf(itemId) < minCount) 
		{
            ItemFunctions.addItem(player, itemId, addCount, false);
        }
    }    	

	public static void checkAutoShots(FakeAI ai)
	{
		Player player = ai.getActor();
		for(ItemInstance item : player.getInventory().getItems())
		{
			IItemHandler handler = item.getTemplate().getHandler();
			if(handler != null && handler.isAutoUse())
			{
				player.addAutoSoulShot(item.getItemId());
				ItemFunctions.useItem(player, item, false, false);
			}
		}
	}

	public static void addAndEquip(FakeAI ai, int itemId)
	{
		ItemTemplate item = ItemHolder.getInstance().getTemplate(itemId);
		if(item == null)
			return;

		Player player = ai.getActor();

		ItemInstance itemInstance = player.getInventory().addItem(itemId, 1);
		if(ItemFunctions.checkIfCanEquip(player, itemInstance) == null)
		{
			boolean canBeEnchanted = itemInstance.canBeEnchanted(true) && itemInstance.getCrystalType() != Grade.NONE;
			if(canBeEnchanted)
			{
				int enchant = 0;
				for(int i = 0; i <= Config.FakePcItemsEnchantMax; i++)
				{
					if(Rnd.chance(Config.FakePcItemsEnchantChance))
					{
						enchant++;	
                    }						
				}
                if (enchant < Config.FakePcItemsEnchantMin) 
				{
                    enchant = Config.FakePcItemsEnchantMin;
                }				
				itemInstance.setEnchantLevel(enchant);
                if (itemInstance.isWeapon() && player.getLevel() > 40) 
				{
					int randomId = Rnd.get(8723, 16180);
                    itemInstance.setVariationStoneId(randomId);
                    itemInstance.setVariation1Id(randomId);
                    itemInstance.setVariation2Id(randomId);
                }
                if (player.getLevel() >= 76) 
				{
                    if (itemInstance.isArmor()) 
					{
                        for (int i = 0; i < 3; i++) 
						{
                            itemInstance.setAttributeElement(setEnchant(Rnd.get(0, 5)), Rnd.get(100, 120));
                        }
                    }
                    else if (itemInstance.isWeapon())
					{
                        itemInstance.setAttributeElement(setEnchant(Rnd.get(0, 5)), Rnd.get(200, 300));
                    }
                }
			}
			
            if (itemInstance.getTemplate().getItemGrade().ordinal() < player.getExpertiseIndex())
			{
			    player.getInventory().equipItem(itemInstance);
			}   						
		}
	}

	public static void addArrow(Player player)
	{
		if(player.getActiveWeaponTemplate() != null && (player.getActiveWeaponTemplate().getItemType() == WeaponTemplate.WeaponType.BOW || player.getActiveWeaponTemplate().getItemType() == WeaponTemplate.WeaponType.CROSSBOW))
		{
			int itemId = 0;
			int itemId2 = 0;
			switch(player.getActiveWeaponTemplate().getCrystalType())
			{
				case NONE:
					itemId = 17;
					itemId2 = 9632;
					break;
				case D:
					itemId = 1341;
					itemId2 = 9633;
					break;
				case C:
					itemId = 1342;
					itemId2 = 9634;
					break;
				case B:
					itemId = 1343;
					itemId2 = 9635;
					break;
				case A:
					itemId = 1344;
					itemId2 = 9636;
					break;
				case S:
				case S80:
				case S84:
					itemId = 1345;
					itemId2 = 9637;
					break;
			}
			if(player.getInventory().getCountOf(itemId) < 2000)
				ItemFunctions.addItem(player, itemId, 5000, false);
			if(player.getInventory().getCountOf(itemId2) < 2000)
				ItemFunctions.addItem(player, itemId2, 5000, false);
		}
	}

	public static void addShot(Player player)
	{
		if(player.getActiveWeaponTemplate() != null)
		{
			int itemIdSS = 0;
			int itemIdBSS = 0;
			switch(player.getActiveWeaponTemplate().getCrystalType())
			{
				case NONE:
					itemIdSS = 1835;
					itemIdBSS = 3947;
					break;
				case D:
					itemIdSS = 1463;
					itemIdBSS = 3948;
					break;
				case C:
					itemIdSS = 1464;
					itemIdBSS = 3949;
					break;
				case B:
					itemIdSS = 1465;
					itemIdBSS = 3950;
					break;
				case A:
					itemIdSS = 1466;
					itemIdBSS = 3951;
					break;
				case S:
				case S80:
				case S84:
					itemIdSS = 1467;
					itemIdBSS = 3952;
					break;
			}

			if(itemIdSS > 0)
			{
				if(player.getInventory().getCountOf(itemIdSS) < 2000)
					ItemFunctions.addItem(player, itemIdSS, 5000, false);
				player.addAutoSoulShot(itemIdSS);
			}

			if(itemIdBSS > 0)
			{
				if(player.getInventory().getCountOf(itemIdBSS) < 2000)
					ItemFunctions.addItem(player, itemIdBSS, 5000, false);
				player.addAutoSoulShot(itemIdBSS);
			}
		}
		
		final Servitor servitor = player.getServitor();
		if (servitor != null)
		{
			if(player.getInventory().getCountOf(6645) < 1000)
			{
			   ItemFunctions.addItem(player, 6645, 2000, false);
			}				
			player.addAutoSoulShot(6645);

			if(player.getInventory().getCountOf(6647) < 1000)
			{
				ItemFunctions.addItem(player, 6647, 2000, false);
			}
			player.addAutoSoulShot(6647);
		}				
	}
	
    public static void weaponIsequipped(FakeAI ai) 
	{
        Player player = ai.getActor();
        Inventory inventory = player.getInventory();
        ArrayIntList arrayIntList = new ArrayIntList();
        if (inventory.getPaperdollItem(Inventory.PAPERDOLL_RHAND) == null) 
		{
            int expertiseIndex = player.getExpertiseIndex();
            if (expertiseIndex == 7) 
			{
                expertiseIndex = 6;
            }
            arrayIntList.addAll(FakeItemHolder.getInstance().getRandomItems(player, "Weapon", expertiseIndex));
            int[] equip = arrayIntList.toArray();
            addAndEquip(ai, equip[0]);
        }
    }	
	
    private static Element setEnchant(int element) 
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
    
    private static int getItemLevel(ItemInstance item) 
	{
        switch (item.getCrystalType()) 
		{
            case NONE: 
			{
                return 0;
            }
            case D: 
			{
                return 20;
            }
            case C: 
			{
                return 40;
            }
            case B: 
			{
                return 52;
            }
            case A: 
			{
                return 61;
            }
            case S: 
			{
                return 76;
            }
            case S80:
			{
                return 80;
            }			
            case S84: 
			{
                return 84;
            }
            default: 
			{
                return -1;
            }
        }
    }	

	public static void setProf(Player player)
	{
		List<Integer> allowClassIds = getAllowClassIds(player);
		if(!allowClassIds.isEmpty())
		{
			int classId = allowClassIds.get(Rnd.get(allowClassIds.size()));
			player.setClassId(classId, true, false);
		}
		player.rewardSkills(false, true);
		player.refreshExpertisePenalty();
	}

	private static List<Integer> getAllowClassIds(Player player)
	{
		List<Integer> allowClassId = new ArrayList<>();

		ClassId playerClassId = player.getClassId();
		int playerClassLevel = playerClassId.getClassLevel().ordinal();
		int playerLevel = player.getLevel();

		if(playerLevel >= 20 && playerClassLevel == 0 || playerLevel >= 40 && playerClassLevel == 1 || playerLevel >= 76 && playerClassLevel == 2 || playerLevel >= 85 && playerClassLevel == 3)
		{
			for(ClassId classId : ClassId.VALUES)
			{
				if(classId.isDummy())
					continue;

				if(classId == ClassId.INSPECTOR)
					continue;

				if(classId.childOf(playerClassId) && classId.getClassLevel().ordinal() == playerClassId.getClassLevel().ordinal() + 1)
					allowClassId.add(classId.getId());
			}
		}

		return allowClassId;
	}
}