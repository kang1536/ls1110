package jf.gameserver.network.l2.c2s;

import jf.gameserver.Config;
import jf.gameserver.data.QuestHolder;
import jf.gameserver.model.entity.achievements.Achievements;
import jf.gameserver.model.entity.events.fightclubmanager.FightClubEventManager;
import jf.gameserver.model.Player;
import jf.gameserver.model.entity.events.fightclubmanager.FightClubEventManager;
import jf.gameserver.model.quest.Quest;

public class RequestTutorialPassCmdToServer extends L2GameClientPacket
{
	// format: cS

	String _bypass = null;

	@Override
	protected void readImpl()
	{
		_bypass = readS();
	}

	@Override
	protected void runImpl()
	{
		Player player = getClient().getActiveChar();
		if(player == null)
			return;

		player.isntAfk();

		if(player.isInFightClub())
		{
			FightClubEventManager.getInstance().requestEventPlayerMenuBypass(player, _bypass);
			return;
		}
		
		if (Config.ENABLE_ACHIEVEMENTS && _bypass.startsWith("_bbs_achievements"))
		{
			String[] cm = _bypass.split(" ");
			if (_bypass.startsWith("_bbs_achievements_cat"))
			{
				int page = 0;
				if (cm.length < 1)
					page = 1;
				else
					page = Integer.parseInt(cm[2]);

				Achievements.getInstance().generatePage(player, Integer.parseInt(cm[1]), page);
			}
			else
				Achievements.getInstance().onBypass(player, _bypass, cm);
		}		

		Quest tutorial = QuestHolder.getInstance().getQuest(255);

		if(tutorial != null)
			player.processQuestEvent(tutorial.getId(), _bypass, null);
	}
}