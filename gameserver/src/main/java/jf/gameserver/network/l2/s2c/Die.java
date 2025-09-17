package jf.gameserver.network.l2.s2c;

import java.util.HashMap;
import java.util.Map;

import jf.gameserver.model.Creature;
import jf.gameserver.model.Player;
import jf.gameserver.model.base.RestartType;
import jf.gameserver.model.entity.events.GlobalEvent;
import jf.gameserver.model.instances.MonsterInstance;
import jf.gameserver.model.pledge.Clan;

public class Die extends L2GameServerPacket
{
	private int _objectId;
	private boolean _fake;
	private boolean _sweepable;
	boolean isInLfc = false;

	private Map<RestartType, Boolean> _types = new HashMap<RestartType, Boolean>(RestartType.VALUES.length);

	public Die(Creature cha)
	{
		_objectId = cha.getObjectId();
		_fake = !cha.isDead();
		if(cha.isPlayer() && cha.getPlayer().getPendingLfcEnd())
			isInLfc = true;
			
		if(cha.isMonster())
			_sweepable = ((MonsterInstance) cha).isSweepActive();
		else if(cha.isPlayer() && !cha.getPlayer().isInPvPEvent())
		{
			Player player = (Player) cha;
			boolean yes1 = player.getInventory().getCountOf(10649) > 0 || player.getInventory().getCountOf(13300) > 0;
			boolean yes2 = !player.isOnSiegeField() && !player.isInOlympiadMode();
			if(player.getPlayerAccess().ResurectFixed)
				put(RestartType.FIXED, true);
				
			else if(yes1 && yes2)
				put(RestartType.FIXED, true);
				
			put(RestartType.AGATHION, player.isAgathionResAvailable());
			put(RestartType.TO_VILLAGE, true);

			Clan clan = null;
			if(get(RestartType.TO_VILLAGE))
				clan = player.getClan();
			if(clan != null)
			{
				put(RestartType.TO_CLANHALL, clan.getHasHideout() > 0);
				put(RestartType.TO_CASTLE, clan.getCastle() > 0 );
				put(RestartType.TO_FORTRESS, clan.getHasFortress() > 0 );
			}

			for(GlobalEvent e : cha.getEvents())
				e.checkRestartLocs(player, _types);

			if(!player.isInFightClub() && player.getReflection().getId() == 400)
				_types.clear();
		}
	}

	@Override
	protected final void writeImpl()
	{
		if(_fake || isInLfc)
			return;

		writeC(0x00);
		writeD(_objectId);
		writeD(get(RestartType.TO_VILLAGE)); // to nearest village
		writeD(get(RestartType.TO_CLANHALL)); // to hide away
		writeD(get(RestartType.TO_CASTLE)); // to castle
		writeD(get(RestartType.TO_FLAG));// to siege HQ
		writeD(_sweepable ? 0x01 : 0x00); // sweepable  (blue glow)
		writeD(get(RestartType.FIXED));// FIXED
		writeD(get(RestartType.TO_FORTRESS));// fortress
		writeC(0); //show die animation
		writeD(get(RestartType.AGATHION));//agathion ress button
		writeD(0x00); //additional free space
	}

	private void put(RestartType t, boolean b)
	{
		_types.put(t, b);
	}

	private boolean get(RestartType t)
	{
		Boolean b = _types.get(t);
		return b != null && b;
	}
}