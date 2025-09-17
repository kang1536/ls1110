package jf.gameserver.listener.actor.player;

import jf.gameserver.listener.PlayerListener;
import jf.gameserver.model.Player;

/**
 * @author Bonux
 **/
public interface OnQuestFinishListener extends PlayerListener
{
	public void onQuestFinish(Player player, int questId);
}