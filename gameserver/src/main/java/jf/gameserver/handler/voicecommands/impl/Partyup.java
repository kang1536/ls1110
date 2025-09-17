package jf.gameserver.handler.voicecommands.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import jf.commons.util.Rnd;
import jf.gameserver.ai.CtrlIntention;
import jf.gameserver.Config;
import jf.gameserver.handler.voicecommands.IVoicedCommandHandler;
import jf.gameserver.instancemanager.ReflectionManager;
import jf.gameserver.model.entity.events.impl.CastleSiegeEvent;
import jf.gameserver.model.entity.Reflection;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Party;
import jf.gameserver.model.Player;
import jf.gameserver.scripts.Functions;
import jf.gameserver.utils.Location;

public class Partyup extends Functions implements IVoicedCommandHandler
{
    private final String[] _commandList = new String[] { "随机组队" };
	  
    @Override
    public String[] getVoicedCommandList() {
        return _commandList;
    }

    @Override
    public boolean useVoicedCommand(final String command, final Player activeChar, final String target) 
	{
        if (Config.ALLOW_VOICED_COMMANDS && Config.ALLOW_TOTAL_ONLINE && command.equals("随机组队")) 
		{
            if (activeChar.isInParty()) 
			{
                return false;
            }

            List<Player> validPlayers = getValidPlayers(activeChar);
            List<List<Player>> playerLists = classifyPlayers(validPlayers);

            Party GMParty = new Party(activeChar, 0);
            activeChar.setParty(GMParty);

            for (List<Player> playerList : playerLists) 
			{
                addMembersToParty(activeChar, playerList);
                if (activeChar.getParty().getMemberCount() >= Party.MAX_SIZE) 
				{
                    activeChar.sendMessage("这个队伍已经满员.");
                    break;
                }
            }

            return true;
        }
        return false;
    }

    private List<Player> getValidPlayers(Player activeChar) 
	{
        List<Player> players = GameObjectsStorage.getAllPlayers();
        List<Player> validPlayers = new ArrayList<>();
        for (Player member : players) 
		{
            if (isValidPlayer(member, activeChar)) 
			{
                validPlayers.add(member);
            }
        }
        return validPlayers;
    }

    private boolean isValidPlayer(Player member, Player activeChar) 
	{
        if (!member.isFakePlayer() ||!member.isOnline() || member.isInOfflineMode() || member.isInOlympiadMode()
                || member.is_olympiad() || member.isInZoneBattle() || member.isInGvG() || member.isInTvT()
                || member.isInCtF() || member.isInLastHero() || member.isInSiegeEvent() || member.isInPvPEvent()
                || member.is_siegeAttDef() != 0 || member.getEvent(CastleSiegeEvent.class) != null
                || member.getLevel() < activeChar.getLevel() - 2 || member.getLevel() > activeChar.getLevel() + 5) 				
		{
            return false;
        }
        return true;
    }

    private List<List<Player>> classifyPlayers(List<Player> validPlayers) 
	{
        List<Player> knights = new ArrayList<>();
        List<Player> GW = new ArrayList<>();
        List<Player> MS = new ArrayList<>();
        List<Player> other = new ArrayList<>();

        for (Player member : validPlayers) 
		{
            switch (member.getClassId().getId()) 
			{
                case 4:
                case 5:
                case 6:
                case 19:
                case 20:
                case 32:
                case 33:
                case 90:
                case 91:
                case 99:
                case 106:
                    knights.add(member);
                    break;
                case 21:
                case 34:
                case 100:
                case 107:
                    GW.add(member);
                    break;
                case 15:
                case 16:
                case 17:
                case 29:
                case 30:
                case 42:
                case 43:
                case 50:
                case 51:
                case 52:
                case 97:
                case 98:
                case 105:
                case 112:
                case 115:
                case 116:
                    MS.add(member);
                    break;
                default:
                    other.add(member);
                    break;
            }
        }

        List<List<Player>> playerLists = new ArrayList<>();
        playerLists.add(knights);
        playerLists.add(GW);
        playerLists.add(MS);
        playerLists.add(other);
        return playerLists;
    }

    private void addMembersToParty(Player activeChar, List<Player> players) 
	{
        if (players.isEmpty()) 
		{
            sendNoMatchMessage(activeChar, players);
            return;
        }

        if (activeChar.getParty().getMemberCount() >= Party.MAX_SIZE) 
		{
            activeChar.sendMessage("这个队伍已经满员.");
            return;
        }

        if (players.size() == 1) 
		{
            addSingleMember(activeChar, players.get(0));
        } else 
		{
            Collections.shuffle(players);
            for (Player member : players) 
			{
                if (activeChar.getParty().getMemberCount() >= Party.MAX_SIZE) 
				{
                    activeChar.sendMessage("这个队伍已经满员.");
                    break;
                }
                if (member.isInParty() && member.isFakePlayer()) 
				{
                    continue;
                }
                addSingleMember(activeChar, member);
            }
        }
    }

    private void sendNoMatchMessage(Player activeChar, List<Player> players) 
	{
        if (players.isEmpty()) 
		{
            if (players == getClassifiedPlayers(activeChar).get(0)) 
			{
                activeChar.sendMessage("当前等级或骑士职业未匹配到适合的队员.");
            } 
			else if (players == getClassifiedPlayers(activeChar).get(1)) 
			{
                activeChar.sendMessage("当前等级或歌舞职业未匹配到适合的队员.");
            } 
			else if (players == getClassifiedPlayers(activeChar).get(2)) 
			{
                activeChar.sendMessage("当前等级或辅助类职业未匹配到适合的队员.");
            } 
			else if (players == getClassifiedPlayers(activeChar).get(3)) 
			{
                activeChar.sendMessage("当前等级或输出类职业未匹配到适合的队员.");
            }
        }
    }

    private List<List<Player>> getClassifiedPlayers(Player activeChar) 
	{
        return classifyPlayers(getValidPlayers(activeChar));
    }

    private void addSingleMember(Player activeChar, Player member) 
	{
        member.setKarma(0);
        member.setPvpFlag(0);
        member.joinParty(activeChar.getParty());
        teleportTo(activeChar, member, activeChar.getLocRnd(), activeChar.getReflectionId());
    }
	
    public void addPartyMember(final Player activeChar, final List<Player> players) 
	{
        final Player member = Rnd.get(players);
        if (activeChar.isInParty() && activeChar.getParty().getMemberCount() >= Party.MAX_SIZE) 
		{
            activeChar.sendMessage("这个队伍已经满员.");
            return;
        }
        if (member.isInParty() && member.isFakePlayer()) 
		{
            return;
        }
        member.setKarma(0);
        member.setPvpFlag(0);
        member.joinParty(activeChar.getParty());
        teleportTo(activeChar, member, activeChar.getLocRnd(), activeChar.getReflectionId());
    }

    private void teleportTo(final Player activeChar, final Player target, final Location loc, final int refId) {
        final Reflection ref = ReflectionManager.getInstance().get(refId);
        if (ref == null) {
            activeChar.sendMessage("找不到记录ID: " + refId + " 用于传送!");
        } else {
            if (!target.equals(activeChar)) {
                target.sendMessage("正在传送中.");
            }

            loc.correctGeoZ(ref.getGeoIndex());
            target.getAI().setIntention(CtrlIntention.AI_INTENTION_ACTIVE);
            target.teleToLocation(loc, ref);

            if (target.equals(activeChar)) {
                activeChar.sendMessage("你已经被传送到 " + loc + ", 记录id: " + refId);
            }
        }
    }	
}
