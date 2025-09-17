package jf.gameserver.listener.actor.player;

import jf.gameserver.listener.PlayerListener;
import jf.gameserver.model.Player;

/**
 * @author Bonux
 **/
public interface OnFishingListener extends PlayerListener
{
	public void onFishing(Player player, boolean success);
}