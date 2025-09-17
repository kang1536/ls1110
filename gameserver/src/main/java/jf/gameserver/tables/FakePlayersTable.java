package jf.gameserver.tables;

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

import jf.commons.dbutils.DbUtils;
import jf.commons.util.Rnd;
import jf.gameserver.Config;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.dao.CharacterDAO;
import jf.gameserver.data.xml.holder.FakePlayersHolder;
import jf.gameserver.database.DatabaseFactory;
import jf.gameserver.model.base.Experience;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Player;
import jf.gameserver.model.base.ClassId;
import jf.gameserver.model.base.ClassLevel;
import jf.gameserver.network.l2.c2s.CharacterCreate;
import jf.gameserver.network.l2.c2s.EnterWorld;
import jf.gameserver.utils.FakePlayerUtils;

public class FakePlayersTable
{
	public static class Task implements Runnable
	{
		@Override
		public void run()
		{
			try
			{
				if(_activeFakePlayers.size() < Math.max(0, GameObjectsStorage.getAllPlayersCount() - GameObjectsStorage.getAllOfflineCount()) * Config.FAKE_PLAYERS_PERCENT / 100 && _activeFakePlayers.size() < _fakePlayerNames.size())
				{
					if(Rnd.chance(10))
					{
						String player = Rnd.get(_fakePlayerNames);
						if(player != null && !_activeFakePlayers.contains(player))
							_activeFakePlayers.add(player);
					}
				}
				else if(_activeFakePlayers.size() > 0)
				{
					_activeFakePlayers.remove(Rnd.get(_activeFakePlayers.size()));
				}
			}
			catch(Exception e)
			{
				_log.error("Error in fake players task", e);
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
			{
				ThreadPoolManager.getInstance().scheduleAtFixedRate(new Task(), 180000, 1000);
			}
			else
			{
				final int fakePlayersCount = Config.FAKE_PLAYERS_COUNT;

				if(fakePlayersCount <= 0)
				{
					if(Config.ALLOW_FAKE_PLAYERS)
						ThreadPoolManager.getInstance().scheduleAtFixedRate(new Task(), 180000, 1000);
					return;
				}

				ThreadPoolManager.getInstance().execute(() -> {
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
						_log.error("Error loading existing fake players", e);
					}
					finally
					{
						DbUtils.closeQuietly(connection, statement, set);
					}

					List<ClassId> classes = new ArrayList<ClassId>();
					for(ClassId c : ClassId.VALUES)
					{
						if(c.isOfLevel(ClassLevel.NONE) && FakePlayersHolder.getInstance().getAITemplate(c.getRace(), c.getType()) != null)
							classes.add(c);
					}

					List<String> names = new ArrayList<String>(getFakePlayerNames());

					if(!classes.isEmpty() && !names.isEmpty())
					{
						loop: for(; count < fakePlayersCount; count++)
						{
							if(names.isEmpty())
								break;

							String name = Rnd.get(names);
							while(CharacterDAO.getInstance().getObjectIdByName(name) > 0)
							{
								names.remove(name);

								if(names.isEmpty())
									break loop;

								name = Rnd.get(names);
							}
							names.remove(name);

							ClassId classId = Rnd.get(classes);
							Player player = Player.create(classId.getId(), Rnd.get(0, 1), "#fake_account", name, Rnd.get(3), Rnd.get(3), Rnd.get(3));
							CharacterCreate.initNewChar(player);

							player = Player.restore(player.getObjectId(), true);
							if(player == null)
								continue;

							EnterWorld.onEnterWorld(player);
                            if (Config.ENABLE_TSET_GAME_MODE) 
							{
                                final Random rand = new Random();
                                final int level = rand.nextInt(84) + 2;
                                setLevel(player, level);
                                if (level >= 7) 
								{
                                    player.teleToLocation(87096, -143208, -1288);
                                }
									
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
                                _log.error("Thread interrupted while creating fake players", e);
                                Thread.currentThread().interrupt();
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
			Player player = Player.create(classId.getId(), Rnd.get(0, 1), "#fake_account", name, Rnd.get(3), Rnd.get(3), Rnd.get(3));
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
            long exp_add = Experience.LEVEL[level] - target.getExp();
            target.addExpAndSp(exp_add, 0L);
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