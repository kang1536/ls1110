package jf.gameserver.network.l2.c2s;

import jf.commons.util.Rnd;
import jf.gameserver.ai.CtrlIntention;
import jf.gameserver.Config;
import jf.gameserver.instancemanager.ReflectionManager;
import jf.gameserver.model.entity.Reflection;
import jf.gameserver.model.entity.events.impl.CastleSiegeEvent;
import jf.gameserver.model.Party;
import jf.gameserver.model.Player;
import jf.gameserver.model.Request;
import jf.gameserver.model.World;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.network.l2.components.IStaticPacket;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.AskJoinParty;
import jf.gameserver.network.l2.s2c.SystemMessage;
import jf.gameserver.network.l2.s2c.SystemMessage2;
import jf.gameserver.utils.BotPunish;
import jf.gameserver.utils.Location;

public class RequestJoinParty extends L2GameClientPacket
{
	private String _name;
	private int _itemDistribution;

  	@Override
    public void readImpl() 
	{
        _name = readS(Config.CNAME_MAXLEN);
        _itemDistribution = readD();
    }

    @Override
    public void runImpl() 
	{
        Player activeChar = getClient().getActiveChar();
        if (activeChar != null) 
		{
            if (activeChar.isOutOfControl()) 
			{
                activeChar.sendActionFailed();
				return;
            } 
			else if (activeChar.isProcessingRequest()) 
			{
                activeChar.sendPacket(SystemMsg.WAITING_FOR_ANOTHER_REPLY);
            } 
			else 
			{
                Player target = World.getPlayer(_name);
                if (target == null) 
				{
                    activeChar.sendPacket(SystemMsg.THAT_PLAYER_IS_NOT_ONLINE);
                } 
				else if (target == activeChar) 
				{
                    activeChar.sendPacket(SystemMsg.THAT_IS_AN_INCORRECT_TARGET);
                    activeChar.sendActionFailed();
                } 
				else if (target.isBusy()) 
				{
                    activeChar.sendPacket(new SystemMessage(SystemMsg.C1_IS_ON_ANOTHER_TASK).addName(target));
                } 
				else 
				{
                    if (Config.ALT_ENABLE_BOTREPORT) 
					{
                        if (target.isBeingPunished()) 
						{
                            if (target.getPlayerPunish().canJoinParty() && target.getBotPunishType() == BotPunish.Punish.PARTYBAN) 
							{
                                target.endPunishment();
                            } 
							else if (target.getBotPunishType() == BotPunish.Punish.PARTYBAN) 
							{
                                activeChar.sendPacket(SystemMsg.USER_REPORTED_AND_CANNOT_JOIN_PARTY);
                                return;
                            }
                        }
                        if (activeChar.isBeingPunished()) 
						{
                            if (activeChar.getPlayerPunish().canJoinParty()) 
							{
                                activeChar.endPunishment();
                            } 
							else if (activeChar.getBotPunishType() == BotPunish.Punish.PARTYBAN) 
							{
								SystemMsg msg;
                                switch (activeChar.getPlayerPunish().getDuration()) 
								{
                                    case 3600:
                                        msg = SystemMsg.REPORTED_60_MINS_WITHOUT_JOIN_PARTY;
                                        break;
                                    case 7200:
                                        msg = SystemMsg.REPORTED_120_MINS_WITHOUT_JOIN_PARTY;
                                        break;
                                    case 10800:
                                        msg = SystemMsg.REPORTED_180_MINS_WITHOUT_JOIN_PARTY;
                                        break;
                                    default:
                                        msg = SystemMsg.THAT_IS_AN_INCORRECT_TARGET;
                                        break;
                                }
                                activeChar.sendPacket(msg);
                                return;
                            }
                        }
                    }
					
                    IStaticPacket problem = target.canJoinParty(activeChar);
                    if (problem != null) 
					{
                        activeChar.sendPacket(problem);
                    } 
					else if (activeChar.isGM()) 
					{
                        if (activeChar.isInParty()) 
						{
                            if (activeChar.getParty().getMemberCount() >= Party.MAX_SIZE) 
							{
                                activeChar.sendMessage("这个队伍已经满员.");
                                return;
                            } 
							else 
							{
                                join_party(target, activeChar);
                                return;
                            }
                        }
                        Party GMParty = new Party(activeChar, 0);
                        activeChar.setParty(GMParty);
                        join_party(target, activeChar);
                    } 
					else if (target.isFakePlayer()) 
					{
                        if (activeChar.getInventory().getItemByItemId(57) == null) 
						{
                            activeChar.sendMessage("你需要一个金币.");
                        } 
						else if (activeChar.isInParty()) 
						{
                            if (activeChar.getParty().getMemberCount() >= Party.MAX_SIZE) 
							{
                                activeChar.sendMessage("这个队伍已经满员.");
                            } 
							else 
							{
                                join_party(target, activeChar);
                            }
                        } 
						else 
						{
                            Party GMParty2 = new Party(activeChar, 0);
                            activeChar.setParty(GMParty2);
                            join_party(target, activeChar);
                        }
                    } 
					else 
					{
                        if (activeChar.isInParty()) 
						{
                            if (activeChar.getParty().getMemberCount() >= Party.MAX_SIZE) 
							{
                                activeChar.sendPacket(SystemMsg.THE_PARTY_IS_FULL);
                                return;
                            } 
							else if (Config.PARTY_LEADER_ONLY_CAN_INVITE && !activeChar.getParty().isLeader(activeChar)) 
							{
                                activeChar.sendPacket(SystemMsg.ONLY_THE_LEADER_CAN_GIVE_OUT_INVITATIONS);
                                return;
                            } 
							else if (activeChar.getParty().isInDimensionalRift()) 
							{
                                activeChar.sendMessage(new CustomMessage("jf.gameserver.network.l2.c2s.RequestJoinParty.InDimensionalRift", activeChar, new Object[0]));
                                activeChar.sendActionFailed();
                                return;
                            }
                        }
                        new Request(Request.L2RequestType.PARTY, activeChar, target).setTimeout(10000L).set("itemDistribution", this._itemDistribution);
                        target.sendPacket(new AskJoinParty(activeChar.getName(), this._itemDistribution));
                        activeChar.sendPacket(new SystemMessage2(SystemMsg.C1_HAS_BEEN_INVITED_TO_THE_PARTY).addName(target));
                    }
                }
            }
        }
    }
	
    private void join_party(Player target, Player activeChar) 
	{
        if (target.isInParty()) 
		{
           activeChar.sendMessage("目标当前处于其它队伍中.");
		   return;
        }
		
        if (target.isOnline() && !target.isInOfflineMode() && !target.isInSiegeEvent() && !target.isInGvG() && !target.isInTvT() && !target.isInCtF() && !target.isInPvPEvent() && !target.isInOlympiadMode() && !target.isInLastHero() && target.is_siegeAttDef() == 0 && target.getEvent(CastleSiegeEvent.class) == null) 
		{
			if(target.isFakePlayer())
			{
				if(Rnd.chance(80))
				{
                    target.joinParty(activeChar.getParty());
                    if (!target.isInRange(activeChar.getLoc(), 1000L)) 
		         	{
                        teleportTo(target, activeChar.getLocRnd(), activeChar.getReflectionId());
                        return;
                    }					
				}
				activeChar.sendMessage("目标拒绝了你的请求.");
                return;
			}
            target.joinParty(activeChar.getParty());
        }
		
        activeChar.sendMessage("目标正忙,拒绝了你的请求.");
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
