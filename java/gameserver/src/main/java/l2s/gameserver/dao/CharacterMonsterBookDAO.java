package l2s.gameserver.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Map;

import l2s.commons.dbutils.DbUtils;
import l2s.gameserver.database.DatabaseFactory;
import l2s.gameserver.model.actor.instances.player.MonsterBook;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CharacterMonsterBookDAO
{
    private static final CharacterMonsterBookDAO INSTANCE = new CharacterMonsterBookDAO();
    private static final Logger LOGGER = LoggerFactory.getLogger(CharacterMonsterBookDAO.class);
	
    private static final String SELECT_SQL_QUERY = "SELECT card_id, kills, level FROM character_monsterbook WHERE char_id=?";
    private static final String REPLACE_SQL_QUERY = "REPLACE INTO character_monsterbook (char_id, card_id, kills, level) VALUES(?,?,?,?)";
    
    public static CharacterMonsterBookDAO getInstance() 
	{
        return INSTANCE;
    }
    
    public void restore(int ownerId, Map<Integer, MonsterBook.CardProgress> map) 
	{
        Connection con = null;
        PreparedStatement statement = null;
        ResultSet rset = null;
        try 
		{
            con = DatabaseFactory.getInstance().getConnection();
            statement = con.prepareStatement("SELECT card_id, kills, level FROM character_monsterbook WHERE char_id=?");
            statement.setInt(1, ownerId);
            rset = statement.executeQuery();
            while (rset.next()) 
			{
                final int cardId = rset.getInt("card_id");
                final int kills = rset.getInt("kills");
                final int level = rset.getInt("level");
                map.put(cardId, new MonsterBook.CardProgress(cardId, kills, level));
            }
        }
        catch (final Exception e) 
		{
            LOGGER.error("CharacterMonsterBookDAO.restore(int,Map): " + e, e);
        }
        finally 
		{
            DbUtils.closeQuietly(con, statement, rset);
        }
    }
    
    public boolean replace(int ownerId, MonsterBook.CardProgress cardProgress) 
	{
        Connection con = null;
        PreparedStatement statement = null;
        try 
		{
            con = DatabaseFactory.getInstance().getConnection();
            statement = con.prepareStatement("REPLACE INTO character_monsterbook (char_id, card_id, kills, level) VALUES(?,?,?,?)");
            statement.setInt(1, ownerId);
            statement.setInt(2, cardProgress.getCardId());
            statement.setInt(3, cardProgress.getKills());
            statement.setInt(4, cardProgress.getLevel());
            statement.execute();
        }
        catch (final Exception e) 
		{
            LOGGER.warn("CharacterMonsterBookDAO.replace(int,CardProgress): " + e, (Throwable)e);
            return false;
        }
        finally 
		{
            DbUtils.closeQuietly(con, statement);
        }
        return true;
    }  
}
