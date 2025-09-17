package jf.gameserver.handler.voicecommands.impl;

import java.util.Iterator;
import java.util.List;

import jf.gameserver.Config;
import jf.gameserver.handler.voicecommands.IVoicedCommandHandler;
import jf.gameserver.model.pledge.Clan;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Player;
import jf.gameserver.scripts.Functions;

public class PledgeIdle extends Functions implements IVoicedCommandHandler
{
    private final String[] _commandList = new String[] { "血盟休息" };
    
    @Override
    public String[] getVoicedCommandList() 
	{
        return _commandList;
    }
    
    @Override
    public boolean useVoicedCommand(final String command, final Player activeChar, final String target) 
	{
        if (Config.ALLOW_VOICED_COMMANDS && Config.ALLOW_TOTAL_ONLINE && command.equals("血盟休息")) 
		{
            final Clan isClan = activeChar.getClan();
            if (isClan != null)
			{
                final List<Creature> targetCharacters = activeChar.getAroundCharacters(1000, 250);
                if (!targetCharacters.isEmpty()) 
				{
                    for (final Creature ct : targetCharacters) 
					{
                        final Player clanMember = ct.getPlayer();
                        if (clanMember != null && clanMember.getClan() != null && clanMember.getPlayer() != activeChar.getPlayer() && clanMember.getClan() == activeChar.getClan() && clanMember.getParty() == null) 
						{
                            clanMember.teleToLocation(87096, -143208, -1288);
                            clanMember.getAI().clearNextAction();
                        }
                    }
                }
            }
            return true;
        }
        return false;
    }
}
