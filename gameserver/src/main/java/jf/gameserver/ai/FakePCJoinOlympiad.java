package jf.gameserver.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import jf.commons.util.Rnd;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Party;
import jf.gameserver.model.Player;
import jf.gameserver.model.Zone;
import jf.gameserver.model.base.ClassLevel;
import jf.gameserver.model.entity.olympiad.CompType;
import jf.gameserver.model.entity.olympiad.Olympiad;
import jf.gameserver.network.l2.components.NpcString;
import jf.gameserver.network.l2.s2c.ExShowScreenMessage;
import jf.gameserver.network.l2.s2c.L2GameServerPacket;
import jf.gameserver.network.l2.s2c.SkillList;
import jf.gameserver.network.l2.s2c.SocialAction;
import jf.gameserver.utils.Location;
import jf.gameserver.utils.TradeHelper;

public class FakePCJoinOlympiad extends Olympiad 
{
    private static final Location[] locations = 
	{
		new Location(82008, 147640, -3472), 
		new Location(147400, 27304, -2208), 
		new Location(147576, -55320, -2728), 
		new Location(36200, -48296, -1096), 
		new Location(16392, 144248, -2984), 
		new Location(82664, 53176, -1488), 
		new Location(87592, -143336, -1288), 
		new Location(112312, 220072, -3600)
	};

    public static synchronized boolean joinOlympiad(Player player, Party teams, CompType type) 
	{
        if (!_inCompPeriod || _isOlympiadEnd) 
		{
            player.sendPacket(new ExShowScreenMessage(NpcString.NONE, 5000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true, new String[]{"现在不是奥林匹克竞赛时间"}));
            return false;
        } 
		
		if (!player.getClassId().isOfLevel(ClassLevel.THIRD)) 
		{
            return false;
        } 
		
        if (Olympiad.isRegistered(player)) 
		{
            return false;
        }	
		
        setNoble(player);
        boolean done = Olympiad.registerNoble(player, type);
        if (done) 
		{
            player.set_isOlympiad(true);
            player.set_olympiadType(type);
            Location temp = getRndLoc(Rnd.get(locations));
            player.teleToLocation(temp);
            if (teams != null) 
			{
                for (Player member : teams.getPartyMembers()) 
				{
                    if (!teams.isLeader(member)) 
					{
                        setNoble(member);
                        member.set_isOlympiad(true);
                        member.set_olympiadType(type);
                        Location temp2 = getRndLoc(Rnd.get(locations));
                        member.teleToLocation(temp2);
                    }
                }                 
            }
            return true;
        }
        return false;
    }

    public static void setNoble(Player player) 
	{
        if (!isNoble(player.getObjectId())) 
		{
            addNoble(player);
            player.setNoble(true);
            player.updatePledgeClass();
            player.updateNobleSkills();
            player.sendPacket(new SkillList(player));
            player.broadcastPacket(new L2GameServerPacket[]{new SocialAction(player.getObjectId(), 16)});
            player.broadcastUserInfo(true);
        }
        if (player.isInStoreMode()) 
		{
            TradeHelper.addPartyStopPSS(player);
            if (player.isSitting()) 
			{
                player.standUp();
            }
        }
    }

    private static Location getRndLoc(Location loc) 
	{
        return new Location(loc.x + Rnd.get(-100, 100), loc.y + Rnd.get(-100, 100), loc.z);
    }

    public static List<Party> generateOlyTeams(int teamCount) 
	{
        List<Player> players = generateOlyContestants(true);
        if (players == null) 
		{
            return null;
        }
        if (players.size() < teamCount * 3) 
		{
            return null;
        }
        List<Party> partyList = new ArrayList<Party>();
        Set<Player> assignedPlayers = new HashSet<Player>();
        for (int i = 0; i < teamCount; i++) 
		{
            boolean teamFormed = false;
            while (!teamFormed) 
			{
                Player leader = null;
                for (Player player : players) 
				{
                    if (!assignedPlayers.contains(player)) 
					{
                        leader = player;
                        break;
                    }
                }
                if (leader == null) 
				{
                    return partyList;
                }
                final Party newParty = new Party(leader, 0);
                leader.setParty(newParty);
                assignedPlayers.add(leader);
                for (int j = 0; j < 2; j++) 
				{
                    Player member = null;
                    for (final Player player2 : players) 
					{
                        if (!assignedPlayers.contains(player2) && player2 != leader) 
						{
                            member = player2;
                            break;
                        }
                    }
                    if (member == null) 
					{
                        assignedPlayers.remove(leader);
                        return partyList;
                    }
                    member.joinParty(newParty);
                    assignedPlayers.add(member);
                }
                teamFormed = true;
                partyList.add(newParty);
            }
        }
        return partyList;
    }

    public static List<Player> generateOlyContestants(boolean isTeam) 
	{
        if (!_inCompPeriod || _isOlympiadEnd) 
		{
            return null;
        }
        List<Player> noble = new ArrayList<Player>();
        Iterable<Player> playersIterable = GameObjectsStorage.getAllPlayersForIterate();
        List<Player> players = StreamSupport.stream(playersIterable.spliterator(), false).collect(Collectors.toList());
        Collections.shuffle(players);
        for (Player player : players) 
		{
            if (meetsRequirement(player, null, isTeam, false)) 
			{
                noble.add(player);
            }
        }
        return noble;
    }

    public static boolean meetsRequirement(Player player, Player target, boolean isTeam, boolean classEd) 
	{
        return player != null && !player.is_PVP_HELP() && !player.isInParty() && !player.isInZone(Zone.ZoneType.SIEGE) && !player.isInZone(Zone.ZoneType.battle_zone) && !player.isInOfflineMode() && player.isFakePlayer() && !Olympiad.isRegistered(player) && player.getClassId().isOfLevel(ClassLevel.THIRD) && (!classEd || player.getClassId().getId() == target.getClassId().getId()) && (!isTeam || Olympiad.getNoblePoints(player.getObjectId()) >= 10);
    }
}