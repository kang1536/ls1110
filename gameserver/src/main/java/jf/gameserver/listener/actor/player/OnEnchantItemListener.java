package jf.gameserver.listener.actor.player;

import jf.gameserver.listener.PlayerListener;
import jf.gameserver.model.Player;
import jf.gameserver.model.items.ItemInstance;

/**
 * @author Bonux
 **/
public interface OnEnchantItemListener extends PlayerListener
{
	public void onEnchantItem(Player player, ItemInstance item, boolean success);
}
