package jf.gameserver.listener.inventory;

import jf.commons.listener.Listener;
import jf.gameserver.model.Playable;
import jf.gameserver.model.items.ItemEquipResult;
import jf.gameserver.model.items.ItemInstance;

public interface OnEquipListener extends Listener<Playable>
{
	public void onEquip(ItemEquipResult result, int slot, ItemInstance item, Playable actor);

	public void onUnequip(ItemEquipResult result, int slot, ItemInstance item, Playable actor);
}
