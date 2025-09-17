package jf.gameserver.model.entity.CCPHelpers;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import jf.commons.dao.JdbcEntityState;
import jf.commons.dbutils.DbUtils;
import jf.gameserver.dao.ItemsDAO;
import jf.gameserver.database.DatabaseFactory;
import jf.gameserver.model.Player;
import jf.gameserver.model.World;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.items.ItemInstance.ItemLocation;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.scripts.Functions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CCPRepair
{
	private static final Logger _log = LoggerFactory.getLogger(CCPRepair.class);
  
	public static boolean repairChar(Player activeChar, String target)
	{
		if(!target.isEmpty())
		{
			if(activeChar.getName().equalsIgnoreCase(target))
			{
				activeChar.sendMessage(new CustomMessage("voicedcommandhandlers.Repair.YouCantRepairYourself", activeChar));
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
				activeChar.sendMessage(new CustomMessage("voicedcommandhandlers.Repair.YouCanRepairOnlyOnSameAccount", activeChar));
				return false;
			}
			else if(World.getPlayer(objId) != null)
			{
				activeChar.sendMessage(new CustomMessage("voicedcommandhandlers.Repair.CharIsOnline", activeChar));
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
				statement = con.prepareStatement("SELECT karma FROM characters WHERE obj_Id=?");
				statement.setInt(1, objId);
				statement.execute();
				rs = statement.getResultSet();

				int karma = 0;

				rs.next();

				karma = rs.getInt("karma");

				DbUtils.close(statement, rs);

				if(karma > 0)
				{
					statement = con.prepareStatement("UPDATE characters SET x=17144, y=170156, z=-3502 WHERE obj_Id=?");
					statement.setInt(1, objId);
					statement.execute();
					DbUtils.close(statement);
				}
				else
				{
					statement = con.prepareStatement("UPDATE characters SET x=0, y=0, z=0 WHERE obj_Id=?");
					statement.setInt(1, objId);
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

				statement = con.prepareStatement("DELETE FROM character_variables WHERE obj_id=? AND type='user-var' AND name='reflection'");
				statement.setInt(1, objId);
				statement.execute();
				DbUtils.close(statement);

				activeChar.sendMessage(new CustomMessage("voicedcommandhandlers.Repair.RepairDone", activeChar));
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
			activeChar.sendMessage(new CustomMessage("common.Admin.Repair.Help", activeChar));

		return false;
	}

	public static String getCharsOnAccount(String myCharName, String accountName)
	{
		List<String> chars = new ArrayList<String>();
		Connection con = null;
		PreparedStatement statement = null;
		ResultSet rset = null;		
		try
		{
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("SELECT char_name FROM characters WHERE account_name=?");
			statement.setString(1, accountName);
          
			rset = statement.executeQuery();
            while (rset.next())
            {
              chars.add(rset.getString("char_name"));
            }
		}
		catch(Exception e)
		{
			_log.error("Error while getting Chars on Account", e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement, rset);
		}
    
		StringBuilder resultBuilder = new StringBuilder();
		for(String charName : chars)
		{
			if(!charName.equalsIgnoreCase(myCharName))
				resultBuilder.append(charName).append(';');
		}
		if (resultBuilder.length() == 0)
			return "";
		return resultBuilder.substring(0, resultBuilder.length() - 1);
	}	
}
