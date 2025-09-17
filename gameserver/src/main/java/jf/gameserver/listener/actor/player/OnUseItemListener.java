package jf.gameserver.listener.actor.player;

import jf.gameserver.listener.PlayerListener;
import jf.gameserver.model.Player;
import jf.gameserver.model.items.ItemInstance;

/**
 * @author nexvill
 **/
public interface OnUseItemListener extends PlayerListener
{
	public void onUseItem(Player player, ItemInstance item, boolean success);
}
