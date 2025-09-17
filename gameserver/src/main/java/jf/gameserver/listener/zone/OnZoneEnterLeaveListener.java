package jf.gameserver.listener.zone;

import jf.commons.listener.Listener;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Zone;

public interface OnZoneEnterLeaveListener extends Listener<Zone>
{
	public void onZoneEnter(Zone zone, Creature actor);

	public void onZoneLeave(Zone zone, Creature actor);
}
