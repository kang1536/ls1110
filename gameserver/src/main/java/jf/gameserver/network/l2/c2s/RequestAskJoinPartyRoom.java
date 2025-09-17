package jf.gameserver.network.l2.c2s;

import jf.gameserver.model.entity.events.impl.CastleSiegeEvent;
import jf.gameserver.model.Player;
import jf.gameserver.model.Request;
import jf.gameserver.model.Request.L2RequestType;
import jf.gameserver.model.World;
import jf.gameserver.model.entity.events.impl.AbstractFightClub;
import jf.gameserver.model.matching.MatchingRoom;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.ExAskJoinPartyRoom;
import jf.gameserver.network.l2.s2c.SystemMessage2;

/**
 * format: (ch)S
 */
public class RequestAskJoinPartyRoom extends L2GameClientPacket
{
	private String _name; // not tested, just guessed

	@Override
	protected void readImpl()
	{
		_name = readS(16);
	}

	@Override
	protected void runImpl()
	{
		Player player = getClient().getActiveChar();
		if(player == null)
			return;

		player.isntAfk();

		Player targetPlayer = World.getPlayer(_name);

		if(targetPlayer == null || targetPlayer == player)
		{
			player.sendActionFailed();
			return;
		}

		if(player.isProcessingRequest())
		{
			player.sendPacket(SystemMsg.WAITING_FOR_ANOTHER_REPLY);
			return;
		}

		if(targetPlayer.isProcessingRequest())
		{
			player.sendPacket(new SystemMessage2(SystemMsg.C1_IS_ON_ANOTHER_TASK).addName(targetPlayer));
			return;
		}

		if(targetPlayer.getMatchingRoom() != null)
			return;

		MatchingRoom room = player.getMatchingRoom();
		if(room == null || room.getType() != MatchingRoom.PARTY_MATCHING)
			return;

		if(room.getLeader() != player)
		{
			player.sendPacket(SystemMsg.ONLY_A_ROOM_LEADER_MAY_INVITE_OTHERS_TO_A_PARTY_ROOM);
			return;
		}

		if(room.getPlayers().size() >= room.getMaxMembersSize())
		{
			player.sendPacket(SystemMsg.THE_PARTY_ROOM_IS_FULL);
			return;
		}

		if(player.isInFightClub() && !player.getFightClubEvent().canJoinParty(player, targetPlayer))
		{
			player.sendMessage("战斗晶体活动中无法执行操作!"); // TODO: Вынести в ДП.
			return;
		}

        if (!targetPlayer.isFakePlayer()) 
		{
	    	new Request(L2RequestType.PARTY_ROOM, player, targetPlayer).setTimeout(10000L);

	    	targetPlayer.sendPacket(new ExAskJoinPartyRoom(player.getName(), room.getTopic()));
  
	    	player.sendPacket(new SystemMessage2(SystemMsg.S1_HAS_SENT_AN_INVITATION_TO_ROOM_S2).addName(player).addString(room.getTopic()));
	    	targetPlayer.sendPacket(new SystemMessage2(SystemMsg.S1_HAS_SENT_AN_INVITATION_TO_ROOM_S2).addName(player).addString(room.getTopic()));
		}
		
        if (targetPlayer.isFakePlayer() && targetPlayer.isOnline() && !targetPlayer.isInOfflineMode() && !targetPlayer.isInSiegeEvent() && !targetPlayer.isInGvG() && !targetPlayer.isInTvT() && !targetPlayer.isInCtF() && !targetPlayer.isInPvPEvent() && !targetPlayer.isInOlympiadMode() && !targetPlayer.isInLastHero() && targetPlayer.is_siegeAttDef() == 0 && targetPlayer.getEvent(CastleSiegeEvent.class) == null) 
		{
            room.addMember(targetPlayer);
        }
        else 
		{
            player.sendMessage("对方正忙,拒绝了你的邀请.");
        }		
	}
}