package jf.gameserver.scripts;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import jf.gameserver.model.Player;
import jf.gameserver.tables.RecipeParser;
import jf.gameserver.data.BuffereReaderFile;
import jf.gameserver.utils.Location;
import jf.gameserver.tables.RecipeGroup;

public class VarPublic
{
    private static List<Player> players = new ArrayList<Player>();
    private static boolean _Bb_death = false;
    public static final List<List<Integer>> sellerItemIdAndCounts = BuffereReaderFile.readFileAndExtractValues("data\\string\\itemname\\recipesName.list");
    public static final List<List<Integer>> sellerItemIdAndCounts80 = BuffereReaderFile.readFileAndExtractValues("data\\string\\itemname\\PrivateStore.list");
    public static final List<RecipeGroup> recipeGroups;
    public static final List<RecipeGroup> sellerGroups;
    public static final List<Location> manufactureLoc = BuffereReaderFile.findLocations("data\\fake_players\\Store\\loc.list");	
    private VarPublic _instance;	
	
    public static List<Player> getPlayers() 
	{
        return players;
    }
    
    public static void addMember(Player player)
	{
        players.add(player);
    }
    
    public static void removeMember(Player player) 
	{
        players.remove(player);
    }
    
    public static void setPlayers(List<Player> players) 
	{
        players = players;
    }
	
    public static void setBb_death(boolean var) 
	{
        _Bb_death = var;
    }
    
    public static boolean getBb_death() 
	{
        return _Bb_death;
    }
		
    public VarPublic getInstance() 
	{
        if (_instance == null) 
		{
            _instance = new VarPublic();
        }
        return _instance;
    }	

    static 
	{
        try 
		{
            sellerGroups = RecipeParser.parseFile("data\\fake_players\\Store\\seller.list");
        }
        catch (final IOException e) 
		{
            throw new RuntimeException(e);
        }
        try 
		{
            recipeGroups = RecipeParser.parseFile("data\\fake_players\\Store\\manufacture.list");
        }
        catch (final IOException e) 
		{
            throw new RuntimeException(e);
        }
    }	
    
}
