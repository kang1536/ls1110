package jf.gameserver.listener.actor.player;

import jf.gameserver.listener.PlayerListener;
import jf.gameserver.model.Player;

public interface OnPlayerClanLeaveListener extends PlayerListener
{
	public void onClanLeave(Player player);
}
