package jf.gameserver.network.l2.c2s;

import java.util.ArrayList;
import java.util.List;

import jf.gameserver.instancemanager.CursedWeaponsManager;
import jf.gameserver.model.CursedWeapon;
import jf.gameserver.model.Creature;
import jf.gameserver.network.l2.s2c.ExCursedWeaponLocation;
import jf.gameserver.network.l2.s2c.ExCursedWeaponLocation.CursedWeaponInfo;
import jf.gameserver.utils.Location;


public class RequestCursedWeaponLocation extends L2GameClientPacket
{
	@Override
	protected void readImpl()
	{}

	@Override
	protected void runImpl()
	{
		Creature activeChar = getClient().getActiveChar();
		if(activeChar == null)
			return;

		List<CursedWeaponInfo> list = new ArrayList<CursedWeaponInfo>();
		for(CursedWeapon cw : CursedWeaponsManager.getInstance().getCursedWeapons())
		{
			Location pos = cw.getWorldPosition();
			if(pos != null)
				list.add(new CursedWeaponInfo(pos, cw.getItemId(), cw.isActivated() ? 1 : 0));
		}

		activeChar.sendPacket(new ExCursedWeaponLocation(list));
	}
}