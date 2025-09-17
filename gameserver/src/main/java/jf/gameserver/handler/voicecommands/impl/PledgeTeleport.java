package jf.gameserver.handler.voicecommands.impl;


import java.util.Iterator;
import java.util.List;

import jf.gameserver.ai.CtrlIntention;
import jf.gameserver.Config;
import jf.gameserver.handler.voicecommands.IVoicedCommandHandler;
import jf.gameserver.instancemanager.ReflectionManager;
import jf.gameserver.model.entity.Reflection;
import jf.gameserver.model.pledge.Clan;
import jf.gameserver.model.Creature;
import jf.gameserver.utils.TradeHelper;
import jf.gameserver.model.entity.events.impl.CastleSiegeEvent;
import jf.gameserver.model.pledge.UnitMember;
import jf.gameserver.model.Player;
import jf.gameserver.scripts.Functions;
import jf.gameserver.utils.Location;

public class PledgeTeleport extends Functions implements IVoicedCommandHandler
{
    private final String[] _commandList = new String[] { "血盟召唤" };
    
    @Override
    public String[] getVoicedCommandList() 
	{
        return _commandList;
    }
    
    @Override
    public boolean useVoicedCommand(final String command, final Player activeChar, final String target) 
	{
        if (Config.ALLOW_VOICED_COMMANDS && Config.ALLOW_TOTAL_ONLINE && command.equals("血盟召唤")) 
		{
            final Clan isClan = activeChar.getClan();
            if (isClan != null) 
			{
                final List<UnitMember> allClanMember = isClan.getAllMembers1();
                if (allClanMember != null && !allClanMember.isEmpty()) 
				{
                    for (final UnitMember um : allClanMember) 
					{
                        final Player clanMember = um.getPlayer();
                        if (clanMember != null && clanMember.getLevel() >= 40 && clanMember.getPlayer() != activeChar.getPlayer() && clanMember.isFakePlayer() && clanMember.isOnline() && !clanMember.isInOfflineMode() && !clanMember.isInSiegeEvent() && !clanMember.isInGvG() && !clanMember.isInTvT() && !clanMember.isInCtF() && !clanMember.isInPvPEvent() && !clanMember.isInOlympiadMode() && !clanMember.isInLastHero() && clanMember.is_siegeAttDef() == 0 && clanMember.getEvent(CastleSiegeEvent.class) == null) 
						{
                            teleportTo(activeChar, clanMember, activeChar.getLocRnd(), activeChar.getReflectionId());
                            TradeHelper.addPartyStopPSS(clanMember);
                            clanMember.setFollowTarget(activeChar);
                            clanMember.setRunning();
                            clanMember.getAI().setIntention(CtrlIntention.AI_INTENTION_FOLLOW, activeChar, Config.FOLLOW_RANGE);
                        }
                    }
                }
            }
            return true;
        }
        return false;
    }
    
    private void teleportTo(final Player activeChar, final Player target, final Location loc, final int refId) 
	{
        final Reflection ref = ReflectionManager.getInstance().get(refId);
        if (ref == null) 
		{
            activeChar.sendMessage("找不到记录ID: " + refId + " 用于传送!");
        }
        else 
		{
            if (!target.equals(activeChar)) 
			{
                target.sendMessage("正在传送中.");
            }
            loc.correctGeoZ(ref.getGeoIndex());
            target.getAI().setIntention(CtrlIntention.AI_INTENTION_ACTIVE);
            target.teleToLocation(loc, ref);
            if (target.equals(activeChar)) 
			{
                activeChar.sendMessage("你已经被传送到 " + loc + ", 记录id: " + refId);
            }
        }
    }
}
