package jf.gameserver.model;

import java.util.ArrayList;
import java.util.List;

public class PlayersAuctionFlag
{
    private static List<Integer> player_Obj_Id = new ArrayList<>();
    
    public PlayersAuctionFlag() 
	{
        super();
    }
    
    public static List<Integer> get_player_Obj_Id() 
	{
        return PlayersAuctionFlag.player_Obj_Id;
    }
    
    public static void set_player_Obj_Id(Integer objId) 
	{
        PlayersAuctionFlag.player_Obj_Id.add(objId);
    }
}
