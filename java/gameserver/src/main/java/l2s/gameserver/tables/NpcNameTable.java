package l2s.gameserver.tables;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javolution.util.FastList;

import l2s.commons.dbutils.DbUtils;
import l2s.gameserver.database.DatabaseFactory;
import l2s.gameserver.data.xml.holder.NpcHolder;
import l2s.gameserver.templates.npc.NpcTemplate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NpcNameTable
{
	private static final Logger _log = LoggerFactory.getLogger(NpcNameTable.class);
	private static NpcNameTable _instance;
	private FastList<Nametable> tables = new FastList<>(); 
	
	private class Nametable
	{
		public int id;
		public String name;
		public String title;
	}
	
	public static NpcNameTable getInstance()
	{
		if (_instance == null)
			_instance = new NpcNameTable();
		
		return _instance;
	}
	
	private NpcNameTable()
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
			statement = con.prepareStatement("SELECT id, name, title FROM npcname_tw");
			result = statement.executeQuery();					
			Nametable data;
			while(result.next())
			{
				data = new Nametable();
				data.id = result.getInt("id");
				data.name = result.getString("name");
				data.title = result.getString("title");
				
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
		
		NpcTemplate npc_name = null;
		for(Nametable n : tables)
		{
			npc_name = NpcHolder.getInstance().getTemplate(n.id);
			if(npc_name != null)
				NpcHolder.getInstance().getTemplate(n.id).setName(n.name);
				NpcHolder.getInstance().getTemplate(n.id).setTitle(n.title);							
		}
		_log.info("name load " + count + " NPC names.");
	}
	
	public int getNpcIdByName(String name)
	{
		int result = 0;

		Connection con = null;
		PreparedStatement statement = null;
		ResultSet rset = null;
		try
		{
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("SELECT id FROM npcname_tw WHERE name=?");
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