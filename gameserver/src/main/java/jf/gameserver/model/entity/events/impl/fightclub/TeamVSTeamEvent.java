package jf.gameserver.model.entity.events.impl.fightclub;

import jf.commons.collections.MultiValueSet;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Player;
import jf.gameserver.model.entity.events.fightclubmanager.FightClubPlayer;
import jf.gameserver.model.entity.events.fightclubmanager.FightClubTeam;
import jf.gameserver.model.entity.events.impl.AbstractFightClub;
import jf.gameserver.model.entity.events.impl.AbstractFightClub.MESSAGE_TYPES;

public class TeamVSTeamEvent extends AbstractFightClub
{
	public TeamVSTeamEvent(MultiValueSet<String> set)
	{
		super(set);
	}

	public void onKilled(Creature actor, Creature victim)
	{
		if(actor != null && actor.isPlayable())
		{
			FightClubPlayer realActor = getFightClubPlayer(actor.getPlayer());
			if(victim.isPlayer() && realActor != null)
			{
				realActor.increaseKills(true);
				realActor.getTeam().incScore(1);
				updatePlayerScore(realActor);
				updateScreenScores();
				sendMessageToPlayer(realActor, AbstractFightClub.MESSAGE_TYPES.GM, "杀死 " + victim.getName());
			}
			//else if(!victim.isPet());  ???

			actor.getPlayer().sendUserInfo();
		}

		if(victim.isPlayer())
		{
			FightClubPlayer realVictim = getFightClubPlayer(victim);
			if(realVictim != null)
			{
				realVictim.increaseDeaths();
				if(actor != null)
					sendMessageToPlayer(realVictim, AbstractFightClub.MESSAGE_TYPES.GM, "被" + actor.getName() + "杀死。" );
			}
			victim.broadcastCharInfo();
		}

		super.onKilled(actor, victim);
	}

	public String getVisibleTitle(Player player, String currentTitle, boolean toMe)
	{
		FightClubPlayer fPlayer = getFightClubPlayer(player);

		if(fPlayer == null)
			return currentTitle;

		return "Kills: " + fPlayer.getKills(true) + " Deaths: " + fPlayer.getDeaths();
	}
}