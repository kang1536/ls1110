package jf.gameserver.network.l2.c2s;

import jf.gameserver.model.Player;
import jf.gameserver.model.entity.events.fightclubmanager.FightClubPlayer;
import jf.gameserver.model.entity.events.impl.AbstractFightClub;
import jf.gameserver.model.entity.events.impl.KrateisCubeEvent;

/**
 * @author VISTALL
 */
public class RequestExStopShowCrataeCubeRank extends L2GameClientPacket
{
	@Override
	protected void readImpl() throws Exception
	{
		//
	}

	@Override
	protected void runImpl()
	{
		Player player = getClient().getActiveChar();
		if(player == null)
			return;

		if(player.isInFightClub())
		{
			FightClubPlayer fPlayer = player.getFightClubEvent().getFightClubPlayer(player);
			fPlayer.setShowRank(false);
			return;
		}

		KrateisCubeEvent cubeEvent = player.getEvent(KrateisCubeEvent.class);
		if(cubeEvent == null)
			return;

		cubeEvent.closeRank(player);
	}
}