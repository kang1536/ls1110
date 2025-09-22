package l2s.gameserver.tables;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javolution.util.FastList;

import l2s.commons.dbutils.DbUtils;
import l2s.gameserver.database.DatabaseFactory;
import l2s.gameserver.data.xml.holder.ItemHolder;
import l2s.gameserver.templates.item.ItemTemplate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ItemNameTable
{
	private static final Logger _log = LoggerFactory.getLogger(ItemNameTable.class);
	
	private static ItemNameTable _instance;
	private FastList<Nametable> tables = new FastList<>(); 
	
	private class Nametable
	{
		public int id;
		public String name;
	}
	
	public static ItemNameTable getInstance()
	{
		if (_instance == null)
			_instance = new ItemNameTable();
		
		return _instance;
	}
	
	private ItemNameTable()
	{
		reload();
	}
	
	@SuppressWarnings("synthetic-access")
	public void reload()
	{
		int count = 0;
		Connection con = null;
		PreparedStatement statement = null;
		ResultSet result = null;
		
		try
		{
            con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("SELECT item_id, name FROM itemname_tw");
			result = statement.executeQuery();		
			Nametable data;
			while(result.next())
			{
				data = new Nametable();
				data.id = result.getInt("item_id");
				data.name = result.getString("name");
				
				if (tables == null)
					new FastList<Nametable>(); 
				
				tables.add(data);
				count++;
			}
		}
		catch (Exception e)
		{
			_log.warn("Error while restoring clans!!! " + e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement, result);
		}
		
		ItemTemplate item_name = null;
		for(Nametable n : tables)
		{
			item_name = ItemHolder.getInstance().getTemplate(n.id);
			if(item_name != null)
				ItemHolder.getInstance().getTemplate(n.id).setName(n.name);
		}
		_log.info("name load " + count + " item names.");
	}
	
	public int getItemIdByName(String name)
	{
		int result = 0;

		Connection con = null;
		PreparedStatement statement = null;
		ResultSet rset = null;
		try
		{
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("SELECT item_id FROM itemname_tw WHERE name=?");
			statement.setString(1, name);
			rset = statement.executeQuery();
			if(rset.next())
				result = rset.getInt(1);
		}
		catch(Exception e)
		{
			_log.error("CharNameTable.getObjectIdByName(String): " + e, e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement, rset);
		}

		return result;
	}

}