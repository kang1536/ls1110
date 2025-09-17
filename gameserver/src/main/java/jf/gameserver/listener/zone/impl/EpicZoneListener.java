package jf.gameserver.listener.zone.impl;

import jf.gameserver.Config;
import jf.gameserver.listener.zone.OnZoneEnterLeaveListener;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Player;
import jf.gameserver.model.Zone;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.utils.Location;

public class EpicZoneListener implements OnZoneEnterLeaveListener
{
	public static final OnZoneEnterLeaveListener STATIC = new EpicZoneListener();

	@Override
	public void onZoneEnter(Zone zone, Creature cha)
	{
		if(cha.isPlayable() && !cha.getPlayer().isGM())
		{
			if(cha.getLevel() > zone.getParams().getInteger("levelLimit", Integer.MAX_VALUE))
			{
				if(cha.isPlayer())
					cha.getPlayer().sendMessage(new CustomMessage("scripts.zones.epic.banishMsg", cha.getPlayer()));
				cha.teleToLocation(Location.parseLoc(zone.getParams().getString("tele")));
			}
			else
			{
				if(!Config.ALT_USE_TRANSFORM_IN_EPIC_ZONE)
				{
					if(cha.isPlayer())
					{
						Player player = cha.getPlayer();
						if(player.getTransformation() > 0 && player.getTransformationTemplate() > 0 && !player.isCursedWeaponEquipped())
						{
							// TODO: Нужно ли тут какое-то сообщение?
							player.setTransformation(0);
						}
					}
				}
			}
		}
	}

	@Override
	public void onZoneLeave(Zone zone, Creature cha)
	{
		//
	}
}