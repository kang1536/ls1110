package jf.gameserver.handler.voicecommands.impl;

import jf.gameserver.handler.voicecommands.IVoicedCommandHandler;
import jf.gameserver.model.Player;
import jf.gameserver.model.entity.achievements.Achievements;
import jf.gameserver.scripts.Functions;

public class AchievementsVoice extends Functions implements IVoicedCommandHandler
{
	private static final String[] COMMANDS = new String[]
	{
		"achievements",
		"ach"
	};

	@Override
	public boolean useVoicedCommand(String command, Player activeChar, String args)
	{
		Achievements.getInstance().onBypass(activeChar, "_bbs_achievements", null);
		return true;
	}

	@Override
	public String[] getVoicedCommandList()
	{
		return COMMANDS;
	}
}