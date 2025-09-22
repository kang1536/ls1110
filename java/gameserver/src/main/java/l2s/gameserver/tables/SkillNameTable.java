package l2s.gameserver.tables;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javolution.util.FastList;

import l2s.commons.dbutils.DbUtils;
import l2s.gameserver.database.DatabaseFactory;
import l2s.gameserver.model.Skill;
import l2s.gameserver.data.xml.holder.SkillHolder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SkillNameTable
{
	private static final Logger _log = LoggerFactory.getLogger(SkillNameTable.class);
	private static SkillNameTable _instance;
	private FastList<Nametable> tables = new FastList<>();
	
	private class Nametable
	{
		public int id;
		public int level;
		public String name;
	}
	
	public static SkillNameTable getInstance()
	{
		if (_instance == null)
			_instance = new SkillNameTable();
		
		return _instance;
	}
	
	private SkillNameTable()
	{
		reload();
	}
	
	@SuppressWarnings("synthetic-access")
	private void reload()
	{
		int count = 0;
		Connection con = null;
		PreparedStatement statement = null;
		ResultSet result = null;		
		try 
		{
            con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("SELECT skill_id, level, name FROM skillname_tw");
			result = statement.executeQuery();					
			Nametable data;
			while(result.next())
			{
				data = new Nametable();
				data.id = result.getInt("skill_id");
				data.level = result.getInt("level");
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
		
		Skill skill_name = null;
		for(Nametable n : tables)
		{
			skill_name = SkillHolder.getInstance().getSkill(n.id, n.level);
			if(skill_name != null)
				SkillHolder.getInstance().getSkill(n.id, n.level).setName(n.name);
		}
		_log.info("name load " + count + " skill names.");
	}
	
	public int getSkillIdByName(String name)
	{
		int result = 0;

		Connection con = null;
		PreparedStatement statement = null;
		ResultSet rset = null;
		try
		{
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("SELECT skill_id FROM skillname_tw WHERE name=?");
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