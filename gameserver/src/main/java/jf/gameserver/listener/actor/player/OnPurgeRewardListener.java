package jf.gameserver.listener.actor.player;

import jf.gameserver.listener.PlayerListener;
import jf.gameserver.model.Player;

/**
 * @author nexvill
 */
public interface OnPurgeRewardListener extends PlayerListener
{
	public void onPurgeReward(Player player, int zoneId);
}
