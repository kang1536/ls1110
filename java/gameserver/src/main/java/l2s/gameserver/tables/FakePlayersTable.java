package l2s.gameserver.tables;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.LineNumberReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import l2s.commons.dbutils.DbUtils;
import l2s.commons.util.Rnd;
import l2s.gameserver.Config;
import l2s.gameserver.ThreadPoolManager;
import l2s.gameserver.dao.CharacterDAO;
import l2s.gameserver.data.xml.holder.FakePlayersHolder;
import l2s.gameserver.database.DatabaseFactory;
import l2s.gameserver.model.base.Experience;
import l2s.gameserver.model.GameObjectsStorage;
import l2s.gameserver.model.Player;
import l2s.gameserver.model.base.ClassId;
import l2s.gameserver.model.base.ClassLevel;
import l2s.gameserver.model.base.Race;
import l2s.gameserver.network.l2.c2s.CharacterCreate;
import l2s.gameserver.network.l2.c2s.EnterWorld;
import l2s.gameserver.utils.TradeHelper;
import l2s.gameserver.utils.FakePlayerUtils;

public class FakePlayersTable
{
	public static class Task implements Runnable
	{
		@Override
		public void run()
		{
			try
			{
				if(_activeFakePlayers.size() < Math.max(0, GameObjectsStorage.getPlayers().size() - TradeHelper.getOfflineTradersCount()) * Config.FAKE_PLAYERS_PERCENT / 100 && _activeFakePlayers.size() < _fakePlayerNames.size())
				{
					if(Rnd.chance(10))
					{
                        String player = Rnd.get(_fakePlayerNames);
						if(player != null && !_activeFakePlayers.contains(player))
							_activeFakePlayers.add(player);
					}
				}
				else if(_activeFakePlayers.size() > 0)
					_activeFakePlayers.remove(Rnd.get(_activeFakePlayers.size()));
			}
			catch(Exception e)
			{
				
			}
		}
	}

	private static final Logger _log = LoggerFactory.getLogger(FakePlayersTable.class);

    private static final List<String> _fakePlayerNames = new ArrayList<String>();
    private static final List<String> _activeFakePlayers = new ArrayList<String>();

	private static FakePlayersTable _instance;

	public static FakePlayersTable getInstance()
	{
        if (_instance == null) 
		{
            synchronized (FakePlayersTable.class) 
			{
                if (_instance == null) 
				{
                    _instance = new FakePlayersTable();
                }
            }
        }
        return _instance;
	}

    public FakePlayersTable()
    {
        _instance = this;
        if(Config.ALLOW_FAKE_PLAYERS || Config.FAKE_PLAYERS_COUNT > 0)
        {
            parseData();
            if(Config.FAKE_PLAYERS_COUNT <= 0)
                ThreadPoolManager.getInstance().scheduleAtFixedRate(new Task(), 180000, 1000);
            else
            {
				int fakePlayersCount = Config.FAKE_PLAYERS_COUNT;
				
				if(fakePlayersCount <= 0)
				{
					if(Config.ALLOW_FAKE_PLAYERS)
						ThreadPoolManager.getInstance().scheduleAtFixedRate(new Task(), 180000, 1000);
					return;
				}

                ThreadPoolManager.getInstance().execute(() ->
                {
                    Connection connection = null;
                    PreparedStatement statement = null;
                    ResultSet set = null;
                    int count = 0;
                    try
                    {
                        connection = DatabaseFactory.getInstance().getConnection();
                        statement = connection.prepareStatement("SELECT obj_Id FROM characters WHERE account_name=?");
                        statement.setString(1, "#fake_account");
                        set = statement.executeQuery();
                        while(set.next())
                        {
                            if(count < fakePlayersCount && Rnd.chance(95))
                            {
                                Player player = Player.restore(set.getInt(1), true);
                                if(player != null)
                                {
                                    EnterWorld.onEnterWorld(player);
                                    count++;
                                }
                            }
                        }
                    }
                    catch(Exception e)
                    {
                        
                    }
                    finally
                    {
                        DbUtils.closeQuietly(connection, statement, set);
                    }

                    ArrayList<ClassId> classes = new ArrayList<ClassId>();
                    for(ClassId c : ClassId.VALUES)
                    {
                        if(c.isOfLevel(ClassLevel.NONE) && FakePlayersHolder.getInstance().getAITemplate(c.getRace(), c.getType()) != null)
                            classes.add(c);
                    }

                    ArrayList<String> names = new ArrayList<String>(getFakePlayerNames());
                    loop:
                    {
                        if(!classes.isEmpty() && !names.isEmpty())
                        {
                            while(count < fakePlayersCount)
                            {
                                if(names.isEmpty())
                                    break;
                                else
                                {
                                    String name = Rnd.get(names);
                                    while(CharacterDAO.getInstance().getObjectIdByName(name) > 0)
                                    {
                                        names.remove(name);
                                        if(names.isEmpty())
                                            break loop;
                                        else
                                            name = Rnd.get(names);
                                    }
                                    names.remove(name);
                                    ClassId classId = Rnd.get(classes);
                                    Player player = Player.create(classId.getId(), (classId.getRace() == Race.ERTHEIA) ? 1 : Rnd.get(0, 1), "#fake_account", name, Rnd.get(3), Rnd.get(3), Rnd.get(3));
                                    CharacterCreate.initNewChar(player);
                                    player = Player.restore(player.getObjectId(), true);
                                    if(player != null)
                                    {
                                        EnterWorld.onEnterWorld(player);
                                        if (Config.ENABLE_TSET_GAME_MODE) 
				            			{
                                            final Random rand = new Random();
                                            final int level = rand.nextInt(107) + 2;
                                            setLevel(player, level);
                                            if (classId.getRace() == Race.ERTHEIA) 
                                            {
                                                if (level >= 40) 
								                {
                                                    FakePlayerUtils.setProf(player);
                                                }
                                                if (level >= 76) 
								                {
                                                    FakePlayerUtils.setProf(player);
                                                }
                                                if (level >= 85) 
								                {
                                                    FakePlayerUtils.setProf(player);
                                                }																					
											}
                                            else
                                            {											
                                                if (level >= 20) 
					           		    	    {
                                                    FakePlayerUtils.setProf(player);
                                                }
                                                if (level >= 40) 
								                {
                                                    FakePlayerUtils.setProf(player);
                                                }
                                                if (level >= 76) 
								                {
                                                    FakePlayerUtils.setProf(player);
                                                }
                                                if (level >= 85) 
								                {
                                                    FakePlayerUtils.setProf(player);
                                                }																				
											}													
                                        }							
					            		try
							            {
                                           if (Config.ENABLE_TSET_GAME_MODE) 
							            	{
                                                Thread.sleep(Rnd.get(1000, 2000));
                                            }
                                            else 
								            {
                                               Thread.sleep(Rnd.get(3000, 60000));
                                            }
							            }         
                                        catch(InterruptedException e)
                                        {
                                           Thread.currentThread().interrupt();
                                        }
                                    }
                                    count++;
                                }
                            }
                        }
                    }
                });
            }
        }
    }

    public static void spawnNewFakePlayer()
    {
        List<ClassId> classes = new ArrayList<ClassId>();
        for(ClassId c : ClassId.VALUES)
        {
            if(c.isOfLevel(ClassLevel.NONE) && FakePlayersHolder.getInstance().getAITemplate(c.getRace(), c.getType()) != null)
                classes.add(c);
        }
        List<String> names = new ArrayList<String>(getFakePlayerNames());
        if(!classes.isEmpty() && !names.isEmpty())
        {
            String name = Rnd.get(names);
            while(CharacterDAO.getInstance().getObjectIdByName(name) > 0)
            {
                names.remove(name);
	            if(names.isEmpty())
		            return;

	            name = Rnd.get(names);
            }
            names.remove(name);
            ClassId classId = Rnd.get(classes);
            Player player = Player.create(classId.getId(), (classId.getRace() == Race.ERTHEIA) ? 1 : Rnd.get(0, 1), "#fake_account", name, Rnd.get(3), Rnd.get(3), Rnd.get(3));
            CharacterCreate.initNewChar(player);
            player = Player.restore(player.getObjectId(), true);
            if(player == null)
                return;

            EnterWorld.onEnterWorld(player);
        }
    }

	private static void parseData()
	{
        try (LineNumberReader lnr = new LineNumberReader(new BufferedReader(new FileReader(new File(Config.FAKE_PLAYERS_LIST))))) 
		{
            String line;
            while ((line = lnr.readLine()) != null) 
			{
                if (line.trim().length() == 0 || line.startsWith("#")) 
				{
                    continue;
                }
                _fakePlayerNames.add(line);
            }
            _log.info("FakePlayersTable: Loaded " + _fakePlayerNames.size() + " fake player names.");
        } 
		catch (Exception e) 
		{
            _log.warn("FakePlayersTable: Lists could not be initialized.", e);
        }
	}
	
    public static List<String> clanData() 
	{
        List<String> FakePlayerClan = new ArrayList<>();
        try (LineNumberReader lnr = new LineNumberReader(new BufferedReader(new FileReader(new File("config/fake_Clan_Name.list"))))) 
		{
            String line;
            while ((line = lnr.readLine()) != null) 
			{
                if (!line.trim().isEmpty() && !line.startsWith("#")) 
				{
                    FakePlayerClan.add(line);
                }
            }
        } 
		catch (Exception e) 
		{
            _log.error("Error loading fake clan names", e);
        }
        return FakePlayerClan;
    }

    private void setLevel(Player target, int level) 
	{
        if (target != null && level >= 1 && level <= Experience.getMaxLevel() && target.isPlayer()) 
		{
            long exp_add = Experience.getExpForLevel(level) - target.getExp();
            target.addExpAndSp(exp_add, 0, true);
        }
    }		

    public static List<String> getFakePlayerNames()
    {
        return _fakePlayerNames;
    }

	public static int getActiveFakePlayersCount()
	{
		return _activeFakePlayers.size();
	}

	public static List<String> getActiveFakePlayers()
	{
		return _activeFakePlayers;
	}
}