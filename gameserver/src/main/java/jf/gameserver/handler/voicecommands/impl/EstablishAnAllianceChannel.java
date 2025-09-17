package jf.gameserver.handler.voicecommands.impl;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import jf.commons.util.Rnd;
import jf.gameserver.ai.CtrlIntention;
import jf.gameserver.Config;
import jf.gameserver.handler.voicecommands.IVoicedCommandHandler;
import jf.gameserver.instancemanager.ReflectionManager;
import jf.gameserver.model.CommandChannel;
import jf.gameserver.model.entity.events.impl.CastleSiegeEvent;
import jf.gameserver.model.entity.Reflection;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Party;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.network.l2.components.NpcString;
import jf.gameserver.network.l2.components.IStaticPacket;
import jf.gameserver.network.l2.s2c.ExShowScreenMessage;
import jf.gameserver.scripts.Functions;
import jf.gameserver.utils.Location;

public class EstablishAnAllianceChannel extends Functions implements IVoicedCommandHandler
{
    private final String[] _commandList = new String[] { "创建联盟", "解散联盟", "联盟召唤" };
    private List<Player> partyMembers = new ArrayList<Player>();
       
    @Override
    public String[] getVoicedCommandList() 
	{
        return _commandList;
    }
    
    @Override
    public boolean useVoicedCommand(String command, Player player, String target) 
	{
        if (Config.ALLOW_VOICED_COMMANDS && Config.ALLOW_TOTAL_ONLINE && command.equals("创建联盟")) 
		{
            CommandChannel channel = null;
            final Party playerParty = player.getParty();
            if (playerParty == null) 
			{
                player.sendMessage("目前不在队伍中,不能创建联盟频道.");
                player.sendPacket(new ExShowScreenMessage(NpcString.NONE, 3000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true, new String[] { "目前不在队伍中,不能创建联盟频道" }));
                return false;
            }
			
            channel = playerParty.getCommandChannel();
            if (channel == null) 
			{
                channel = new CommandChannel(player);
            }
			
            if (channel.getParties().size() > 8) 
			{
                player.sendMessage(new CustomMessage("jf.gameserver.handler.voicecommands.impl.EstablishAnAllianceChannel.PartysCountExceeds", player, new Object[0]));
                player.sendPacket(new ExShowScreenMessage(NpcString.NONE, 3000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true, new String[] { "联盟队伍数量超过了限制" }));
                return false;
            }
			
            List<Player> players = GameObjectsStorage.getAllPlayers();
            List<Player> knights = new ArrayList<Player>();
            List<Player> GW = new ArrayList<Player>();
            List<Player> MS = new ArrayList<Player>();
            List<Player> other = new ArrayList<Player>();
            categorizePlayers(player, players, knights, GW, MS, other);
            addMembersToParty(knights);
            addMembersToParty(GW);
            addMembersToParty(MS);
            int remainingSlots;
            boolean canAddMoreMembers;
            for (remainingSlots = 9 - partyMembers.size(), canAddMoreMembers = true; remainingSlots > 0 && !other.isEmpty() && canAddMoreMembers; canAddMoreMembers = addMembersToParty(other), remainingSlots = 9 - partyMembers.size()) 
			{}
            if (!canAddMoreMembers) 
			{
                player.sendPacket(new ExShowScreenMessage(NpcString.NONE, 3000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true, new String[] { "当前服务器没可用的队伍." }));
                return false;
            }
            if (!this.partyMembers.isEmpty()) 
			{
                final Player partyLeader = partyMembers.get(0);
                teleportTo(partyLeader, player.getLocRnd(), player.getReflectionId());
                final Party party = new Party(partyLeader, 0);
                partyLeader.setParty(party);
                for (final Player member : partyMembers) 
				{
                    if (member != null) 
					{
                        member.set_channelType(true);
                        member.setKarma(0);
                        member.setPvpFlag(0);						
                        member.joinParty(party);
                        teleportTo(member, partyLeader.getLocRnd(), partyLeader.getReflectionId());
                    }
                }
                channel.addParty(partyLeader.getParty());
                player.sendMessage(partyLeader.getName() + " 的队伍加入了你的联盟频道.");
                player.sendPacket(new ExShowScreenMessage(NpcString.NONE, 3000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true, new String[] { partyLeader.getName() + " 的队伍加入了你的联盟频道" }));
                partyMembers.clear();
            }
            else
			{
                player.sendMessage("联盟频道组建失败.");
                player.sendPacket(new ExShowScreenMessage(NpcString.NONE, 3000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true, new String[] { "联盟频道组建失败" }));
            }
        }
        if (Config.ALLOW_VOICED_COMMANDS && Config.ALLOW_TOTAL_ONLINE && command.equals("解散联盟")) 
		{
            final Party party2 = player.getParty();
            if (party2 != null) 
			{
                final CommandChannel channel2 = party2.getCommandChannel();
                if (channel2 != null) 
				{
                    channel2.disbandChannel();
                }
            }
        }
        if (Config.ALLOW_VOICED_COMMANDS && Config.ALLOW_TOTAL_ONLINE && command.equals("联盟召唤")) {
            final Party party2 = player.getParty();
            if (party2 != null) 
			{
                final CommandChannel channel2 = party2.getCommandChannel();
                if (channel2 != null) 
				{
                    final Player channelLeader = channel2.getChannelLeader();
                    if (channelLeader == player)
					{
                        for (final Player member2 : channel2) 
						{
                            if (member2 != null && member2 != player) 
							{
								member2.setPvpFlag(0);
                                teleportTo(member2, player.getLocRnd(), player.getReflectionId());
                            }
                        }
                    }
                    else 
					{
                        player.sendMessage("你不是联盟队伍的队长,不能使用这个命令!");
                    }
                }
            }
        }
        return true;
    }
    
    private void categorizePlayers(Player player, List<Player> players, List<Player> knights, List<Player> GW, List<Player> MS, List<Player> other) 
	{
        for (Player member : players) 
		{
            if (isValidPlayer(player, member)) 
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
					{
                        knights.add(member);
						continue;
                    }
                    case 21:
                    case 34:
                    case 100:
                    case 107:
					{
                        GW.add(member);
						continue;
                    }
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
					{
                        MS.add(member);
                        continue;
                    }
                    default: 
					{
                        other.add(member);
                        continue;
                    }					
                }
            }
        }
    }
    
    private boolean isValidPlayer(Player activeChar, Player members) 
	{
        return members.isFakePlayer() && members.isOnline() && !members.isInOfflineMode() && !members.isInOlympiadMode() && !members.isInZoneBattle() && !members.isInGvG() && !members.isInTvT() && !members.isInCtF() && !members.isInLastHero() && !members.isInSiegeEvent() && !members.isInPvPEvent() && members.is_siegeAttDef() == 0 && members.getEvent(CastleSiegeEvent.class) == null && members.getLevel() >= activeChar.getLevel() - 2 && members.getLevel() <= activeChar.getLevel() + 5;
    }
    
    private boolean addMembersToParty(List<Player> members) 
	{
        if (!members.isEmpty()) 
		{
            for (int i = 0; i < members.size(); i++) 
			{
                final Player memberToAdd = Rnd.get(members);
                if (memberToAdd.getParty() == null) 
				{
                    partyMembers.add(memberToAdd);
                    members.remove(memberToAdd);
                    return true;
                }
            }
        }
        return false;
    }
    
    private void teleportTo(Player target, Location loc, int refId) 
	{
        Reflection ref = ReflectionManager.getInstance().get(refId);
        if (ref != null) 
		{
            loc.correctGeoZ(ref.getGeoIndex());
            target.getAI().setIntention(CtrlIntention.AI_INTENTION_ACTIVE);
            target.teleToLocation(loc, ref);
        }
    }
}
