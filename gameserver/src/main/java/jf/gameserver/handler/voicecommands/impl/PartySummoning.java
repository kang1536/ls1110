package jf.gameserver.handler.voicecommands.impl;

import java.util.Iterator;
import java.util.List;

import jf.gameserver.ai.CtrlIntention;
import jf.gameserver.Config;
import jf.gameserver.handler.voicecommands.IVoicedCommandHandler;
import jf.gameserver.instancemanager.ReflectionManager;
import jf.gameserver.model.entity.Reflection;
import jf.gameserver.model.Party;
import jf.gameserver.model.Player;
import jf.gameserver.scripts.Functions;
import jf.gameserver.utils.Location;

public class PartySummoning extends Functions implements IVoicedCommandHandler
{
    private final String[] _commandList = new String[] { "队员召唤" };
     
    @Override
    public String[] getVoicedCommandList() 
	{
        return _commandList;
    }
    
    @Override
    public boolean useVoicedCommand(final String command, final Player activeChar, final String target) 
	{
        if (Config.ALLOW_VOICED_COMMANDS && Config.ALLOW_TOTAL_ONLINE && command.equals("队员召唤")) 
		{
            final Party party = activeChar.getParty();
            if (party != null) 
			{
                final List<Player> members = party.getPartyMembers();
                for (Player member : members) 
				{
                    if (member.getPlayer() != activeChar) 
					{
                        teleportTo(activeChar, member, activeChar.getLocRnd(), activeChar.getReflectionId());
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
