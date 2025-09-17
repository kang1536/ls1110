package jf.gameserver.listener.actor.player;

import jf.gameserver.listener.PlayerListener;
import jf.gameserver.model.Player;

public interface OnPlayerClanInviteListener extends PlayerListener
{
	public void onClanInvite(Player player);
}
