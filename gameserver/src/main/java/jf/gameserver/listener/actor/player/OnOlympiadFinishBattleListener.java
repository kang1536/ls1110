package jf.gameserver.listener.actor.player;

import jf.gameserver.listener.PlayerListener;
import jf.gameserver.model.Player;

public interface OnOlympiadFinishBattleListener extends PlayerListener
{
	public void onOlympiadFinishBattle(Player player, boolean winner);
}
