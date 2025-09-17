package jf.gameserver.model;

/**
 * @author Anonymous 
 * @date 7:17:50 15 мая 2017 г.
 */

public interface PlayersInWorld {

    public void storePlayer(GameObject player);

    public void removePlayer(GameObject player);

    public Player get(int objId);

    public void run();
}
