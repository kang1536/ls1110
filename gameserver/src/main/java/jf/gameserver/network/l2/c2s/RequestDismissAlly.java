package jf.gameserver.network.l2.c2s;

import jf.gameserver.cache.Msg;
import jf.gameserver.model.pledge.Alliance;
import jf.gameserver.model.pledge.Clan;
import jf.gameserver.model.Player;
import jf.gameserver.tables.ClanTable;
import jf.gameserver.utils.Log;

public class RequestDismissAlly extends L2GameClientPacket
{
	@Override
	protected void readImpl()
	{}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		if(activeChar == null)
			return;

		Clan clan = activeChar.getClan();
		if(clan == null)
		{
			activeChar.sendActionFailed();
			return;
		}

		Alliance alliance = clan.getAlliance();
		if(alliance == null)
		{
			activeChar.sendPacket(Msg.YOU_ARE_NOT_CURRENTLY_ALLIED_WITH_ANY_CLANS);
			return;
		}

		if(!activeChar.isAllyLeader())
		{
			activeChar.sendPacket(Msg.FEATURE_AVAILABLE_TO_ALLIANCE_LEADERS_ONLY);
			return;
		}

		if(alliance.getMembersCount() > 1)
		{
			activeChar.sendPacket(Msg.YOU_HAVE_FAILED_TO_DISSOLVE_THE_ALLIANCE);
			return;
		}

		ClanTable.getInstance().dissolveAlly(activeChar);
		Log.LogEvent(activeChar.getName(), "Alliance", "DissolveAlly", "ally dissolved");
	}
}