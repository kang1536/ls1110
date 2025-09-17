package jf.gameserver.network.l2.c2s;

import jf.gameserver.data.xml.holder.ResidenceHolder;
import jf.gameserver.model.Player;
import jf.gameserver.model.entity.residence.Fortress;
import jf.gameserver.network.l2.s2c.ExShowFortressMapInfo;

public class RequestFortressMapInfo extends L2GameClientPacket
{
	private int _fortressId;

	@Override
	protected void readImpl()
	{
		_fortressId = readD();
	}

	@Override
	protected void runImpl()
	{
		Player player = getClient().getActiveChar();
		if(player == null)
			return;
		Fortress fortress = ResidenceHolder.getInstance().getResidence(Fortress.class, _fortressId);
		if(fortress != null)
			sendPacket(new ExShowFortressMapInfo(fortress));
	}
}