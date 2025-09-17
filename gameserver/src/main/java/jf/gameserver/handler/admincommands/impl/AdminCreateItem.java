package jf.gameserver.handler.admincommands.impl;

import jf.commons.dao.JdbcEntityState;
import jf.gameserver.dao.HidenItemsDAO;
import jf.gameserver.handler.admincommands.IAdminCommandHandler;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Player;
import jf.gameserver.model.base.Element;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.network.l2.s2c.InventoryUpdate;
import jf.gameserver.network.l2.s2c.NpcHtmlMessage;
import jf.gameserver.network.l2.s2c.SystemMessage2;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.utils.ItemFunctions;
import jf.gameserver.utils.Location;
import jf.gameserver.utils.Log;

public class AdminCreateItem implements IAdminCommandHandler
{
	private static enum Commands
	{
		admin_itemcreate,
		admin_create_item,
		admin_hidden_item,
		admin_create_item_all,
		admin_create_item_target,
		admin_ci,
		admin_spreaditem,
		admin_add_pp,
		admin_add_pcp,
		admin_create_item_element
	}

	@Override
	public boolean useAdminCommand(Enum<?> comm, String[] wordList, String fullString, Player activeChar)
	{
		Commands command = (Commands) comm;

		if(!activeChar.getPlayerAccess().UseGMShop)
			return false;

		switch(command)
		{
			case admin_itemcreate:
				activeChar.sendPacket(new NpcHtmlMessage(5).setFile("admin/itemcreation.htm"));
				break;
			case admin_ci:
			case admin_create_item:
				try
				{
					if(wordList.length < 2)
					{
						activeChar.sendMessage(new CustomMessage("common.Admin.Createitem.CreateItemUssage", activeChar));
						return false;
					}
					int item_id = Integer.parseInt(wordList[1]);
					long item_count = wordList.length < 3 ? 1 : Long.parseLong(wordList[2]);
					
						createItem(activeChar, item_id, item_count);
				}
				catch(NumberFormatException nfe)
				{
					activeChar.sendMessage("USAGE: create_item id [count]");
				}
				activeChar.sendPacket(new NpcHtmlMessage(5).setFile("admin/itemcreation.htm"));
				break;
			case admin_hidden_item:
				try
				{
					if(wordList.length < 2)
					{
						activeChar.sendMessage(new CustomMessage("common.Admin.Createitem.CreateItemUssage", activeChar));
						return false;
					}
					int item_id = Integer.parseInt(wordList[1]);
					long item_count = wordList.length < 3 ? 1 : Long.parseLong(wordList[2]);
					
					if(activeChar.getTarget() == null || activeChar.getTarget() == activeChar)
						createItemH(activeChar, item_id, item_count);
						
					else if(activeChar.getTarget().isPlayer())
						createItemH(activeChar.getTarget().getPlayer(), item_id, item_count);
						
					else
						createItemH(activeChar, item_id, item_count);
				}
				catch(NumberFormatException nfe)
				{
					activeChar.sendMessage(new CustomMessage("common.Admin.Createitem.CreateItemUssage", activeChar));
				}
				break;				
			case admin_create_item_all:
				try
				{
					if(wordList.length < 2)
					{
						activeChar.sendMessage("USAGE: create_item id [count]");
						return false;
					}

					int item_id = Integer.parseInt(wordList[1]);
					long item_count = wordList.length < 3 ? 1 : Long.parseLong(wordList[2]);
					for(Player player : GameObjectsStorage.getAllPlayersForIterate())
					{
						createItem(player, item_id, item_count);
					}	
					Log.LogEvent(activeChar.getName(), activeChar.getIP(), "AdminCommands", "Create Item for all: created item : "+item_id+" for everybody!!!");
				}
				catch(NumberFormatException nfe)
				{
					activeChar.sendMessage("USAGE: create_item id [count]");
				}
				activeChar.sendPacket(new NpcHtmlMessage(5).setFile("admin/itemcreation.htm"));
				break;
			case admin_create_item_target:
				try
				{
					GameObject target = activeChar.getTarget();
					if(target == null || !(target.isPlayer() || target.isPet()))
					{
						activeChar.sendPacket(SystemMsg.INVALID_TARGET);
						return false;
					}
					if(wordList.length < 2)
					{
						activeChar.sendMessage("USAGE: create_item_target id [count]");
						return false;
					}
					int item_id = Integer.parseInt(wordList[1]);
					long item_count = wordList.length < 3 ? 1 : Long.parseLong(wordList[2]);
					
					createItem((Player)activeChar.getTarget(), item_id, item_count);
				}
				catch(NumberFormatException nfe)
				{
					activeChar.sendMessage("USAGE: create_item_target id [count]");
				}
				activeChar.sendPacket(new NpcHtmlMessage(5).setFile("admin/itemcreation.htm"));
				break;
			case admin_add_pp:
				activeChar.sendPacket(new NpcHtmlMessage(5).setFile("admin/itemcreation.htm"));
				break;
			case admin_add_pcp:
				try
				{
					GameObject target = activeChar.getTarget();
					if(target == null || !(target.isPlayer() || target.isPet()))
					{
						activeChar.sendPacket(SystemMsg.INVALID_TARGET);
						return false;
					}
					if(wordList.length < 2)
					{
						activeChar.sendMessage("USAGE: add_pcp [count]");
						return false;
					}

					int item_count = Integer.parseInt(wordList[1]);
					Player player = target.getPlayer();
					player.addPcBangPoints(item_count, false);
					Log.LogEvent(activeChar.getName(), activeChar.getIP(), "AdminCommands", "Add PC bang points: added : "+item_count+" points to "+player.getName()+"");
				}
				catch(NumberFormatException nfe)
				{
					activeChar.sendMessage("USAGE: add_pcp [count]");
				}
				activeChar.sendPacket(new NpcHtmlMessage(5).setFile("admin/itemcreation.htm"));
				break;				
			case admin_spreaditem:
				try
				{
					int id = Integer.parseInt(wordList[1]);
					int num = wordList.length > 2 ? Integer.parseInt(wordList[2]) : 1;
					long count = wordList.length > 3 ? Long.parseLong(wordList[3]) : 1;
					for(int i = 0; i < num; i++)
					{
						ItemInstance createditem = ItemFunctions.createItem(id);
						createditem.setCount(count);
						createditem.dropMe(activeChar, Location.findPointToStay(activeChar, 100));
					}
					Log.LogEvent(activeChar.getName(), activeChar.getIP(), "AdminCommands", "Droped created Item: droped : "+count+" of "+id+"");
				}
				catch(NumberFormatException nfe)
				{
					activeChar.sendMessage(new CustomMessage("common.Admin.Createitem.ErrorNumber", activeChar));
				}
				catch(StringIndexOutOfBoundsException e)
				{
					activeChar.sendMessage(new CustomMessage("common.Admin.Createitem.ErrorItem", activeChar));
				}
				break;
			case admin_create_item_element:
				try
				{
					if(wordList.length < 4)
					{
						activeChar.sendMessage(new CustomMessage("common.Admin.CreateitemAttr.CreateItemUssageAtt", activeChar));
						return false;
					}

					int item_id = Integer.parseInt(wordList[1]);
					int elementId = Integer.parseInt(wordList[2]);
					int value = Integer.parseInt(wordList[3]);
					if(elementId > 5 || elementId < 0)
					{
						activeChar.sendMessage(new CustomMessage("common.Admin.CreateitemAttr.ErrorElement", activeChar));
						return false;
					}
					if(value < 1 || value > 300)
					{
						activeChar.sendMessage(new CustomMessage("common.Admin.CreateitemAttr.ErrorElementValue", activeChar));
						return false;
					}

					ItemInstance item = createItem(activeChar, item_id, 1);
					Element element = Element.getElementById(elementId);
					item.setAttributeElement(element, item.getAttributeElementValue(element, false) + value);
					item.setJdbcState(JdbcEntityState.UPDATED);
					item.update();
					activeChar.sendPacket(new InventoryUpdate().addModifiedItem(item));
					Log.LogEvent(activeChar.getName(), activeChar.getIP(), "AdminCommands", "Create Element Item: created with attribute level: "+value+" of "+item_id+"");
				}
				catch(NumberFormatException nfe)
				{
					activeChar.sendMessage(new CustomMessage("common.Admin.Createitem.CreateItemUssage", activeChar));
				}
				activeChar.sendPacket(new NpcHtmlMessage(5).setFile("data/html/admin/itemcreation.htm"));
				break;
		}

		return true;
	}

	@Override
	public Enum<?>[] getAdminCommandEnum()
	{
		return Commands.values();
	}

	private ItemInstance createItem(Player activeChar, int itemId, long count)
	{
		ItemInstance createditem = ItemFunctions.createItem(itemId);
		createditem.setCount(count);
		Log.LogEvent(activeChar.getName(), activeChar.getIP(), "AdminCommands", "Created Item: created: "+count+" of "+itemId+" (if not GM then added to this player from GM)");
		activeChar.getInventory().addItem(createditem);
		if(!createditem.isStackable())
			for(long i = 0; i < count - 1; i++)
			{
				createditem = ItemFunctions.createItem(itemId);
				activeChar.getInventory().addItem(createditem);
			}
		activeChar.sendPacket(SystemMessage2.obtainItems(itemId, count, 0));
		return createditem;
	}

	private ItemInstance createItemH(Player activeChar, int itemId, long count)
	{
		ItemInstance createditem = ItemFunctions.createItem(itemId);
		createditem.setCount(count);
		//Log.LogItem(activeChar, Log.Create, createditem);
		activeChar.getInventory().addItem(createditem);
		HidenItemsDAO.addHiddenItem(createditem);
		if(!createditem.isStackable())
			for(long i = 0; i < count - 1; i++)
			{
				createditem = ItemFunctions.createItem(itemId);
				//Log.LogItem(activeChar, Log.Create, createditem);
				activeChar.getInventory().addItem(createditem);
			}	
		activeChar.sendPacket(SystemMessage2.obtainItems(itemId, count, 0));
		return createditem;
	}		
}