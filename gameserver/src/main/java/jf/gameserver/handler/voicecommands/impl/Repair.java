package jf.gameserver.handler.voicecommands.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Collection;
import java.util.Map;

import jf.commons.dao.JdbcEntityState;
import jf.commons.dbutils.DbUtils;
import jf.gameserver.Config;
import jf.gameserver.dao.CharacterVariablesDAO;
import jf.gameserver.dao.ItemsDAO;
import jf.gameserver.data.xml.holder.PlayerTemplateHolder;
import jf.gameserver.database.DatabaseFactory;
import jf.gameserver.handler.voicecommands.IVoicedCommandHandler;
import jf.gameserver.model.Player;
import jf.gameserver.model.World;
import jf.gameserver.model.base.ClassId;
import jf.gameserver.model.base.Sex;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.items.ItemInstance.ItemLocation;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.scripts.Functions;
import jf.gameserver.utils.Location;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Repair extends Functions implements IVoicedCommandHandler
{
	private static final Logger _log = LoggerFactory.getLogger(Repair.class);

	private final String[] _commandList = new String[] { "repair" };

	@Override
	public String[] getVoicedCommandList()
	{
		return _commandList;
	}

	@Override
	public boolean useVoicedCommand(String command, Player activeChar, String target)
	{
		if(!Config.ALLOW_VOICED_COMMANDS)
			return false;
		if(!target.isEmpty())
		{
			if(activeChar.getName().equalsIgnoreCase(target))
			{
				sendMessage(new CustomMessage("voicedcommandhandlers.Repair.YouCantRepairYourself"), activeChar);
				return false;
			}

			int objId = 0;

			for(Map.Entry<Integer, String> e : activeChar.getAccountChars().entrySet())
			{
				if(e.getValue().equalsIgnoreCase(target))
				{
					objId = e.getKey();
					break;
				}
			}

			if(objId == 0)
			{
				sendMessage(new CustomMessage("voicedcommandhandlers.Repair.YouCanRepairOnlyOnSameAccount"), activeChar);
				return false;
			}
			else if(World.getPlayer(objId) != null)
			{
				sendMessage(new CustomMessage("voicedcommandhandlers.Repair.CharIsOnline"), activeChar);
				return false;
			}
			
			String name = "jailed";
			boolean found = false;
			
			Connection con2 = null;
			PreparedStatement statement2 = null;
			ResultSet rs2 = null;
			try
			{
				con2 = DatabaseFactory.getInstance().getConnection();
				statement2 = con2.prepareStatement("SELECT name FROM character_variables WHERE obj_Id=?");
				statement2.setInt(1, objId);
				rs2 = statement2.executeQuery();
				while(rs2.next())
				{
					if(name.equals(rs2.getString("name")))
					{
						activeChar.sendMessage("You cannot repair a jailed character");
						found = true;
						break;
						
					}
				}	
			}
			catch(Exception e)
			{
				_log.error("", e);
				return false;
			}
			finally
			{
				DbUtils.closeQuietly(con2, statement2, rs2);
			}
			
			if(found)
				return false;
			
			Connection con = null;
			PreparedStatement statement = null;
			ResultSet rs = null;
			try
			{
				con = DatabaseFactory.getInstance().getConnection();
				statement = con.prepareStatement("SELECT c.karma, c.sex, cs.class_id FROM characters AS c LEFT JOIN character_subclasses AS cs ON c.obj_Id=cs.char_obj_id WHERE c.obj_Id=? AND cs.isBase=1");
				statement.setInt(1, objId);
				statement.execute();
				rs = statement.getResultSet();

				if(rs.next())
				{
					int karma = rs.getInt("karma");
					Sex sex = Sex.VALUES[rs.getInt("sex")];
					ClassId classId = ClassId.valueOf(rs.getInt("class_id"));

					DbUtils.close(statement, rs);

					if(karma > 0)
					{
						statement = con.prepareStatement("UPDATE characters SET x=17144, y=170156, z=-3502 WHERE obj_Id=?"); // Teleport to Floran
						statement.setInt(1, objId);
						statement.execute();
						DbUtils.close(statement);
					}
					else
					{
						Location loc = PlayerTemplateHolder.getInstance().getPlayerTemplate(classId, sex).getStartLocation();
						statement = con.prepareStatement("UPDATE characters SET x=?, y=?, z=? WHERE obj_Id=?"); // Teleport to Start Loc
						statement.setInt(1, loc.getX());
						statement.setInt(2, loc.getY());
						statement.setInt(3, loc.getZ());
						statement.setInt(4, objId);
						statement.execute();
						DbUtils.close(statement);

						Collection<ItemInstance> items = ItemsDAO.getInstance().getItemsByOwnerIdAndLoc(objId, ItemLocation.PAPERDOLL);
						for(ItemInstance item : items)
						{
							item.setEquipped(false);
							item.setLocData(0);
							item.setLocation(ItemLocation.WAREHOUSE);
							item.setJdbcState(JdbcEntityState.UPDATED);
							item.update();
						}
					}
				}

				CharacterVariablesDAO.getInstance().delete(objId, "reflection");

				sendMessage(new CustomMessage("voicedcommandhandlers.Repair.RepairDone"), activeChar);
				return true;
			}
			catch(Exception e)
			{
				_log.error("", e);
				return false;
			}
			finally
			{
				DbUtils.closeQuietly(con, statement, rs);
			}
		}
		else
			activeChar.sendMessage(new CustomMessage("common.Admin.Repair.Help"));

		return false;
	}
}