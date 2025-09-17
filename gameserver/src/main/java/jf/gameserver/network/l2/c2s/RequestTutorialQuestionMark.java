package jf.gameserver.network.l2.c2s;

import jf.gameserver.data.QuestHolder;
import jf.gameserver.model.entity.achievements.Achievements;
import jf.gameserver.model.Player;
import jf.gameserver.model.entity.events.fightclubmanager.FightClubEventManager;
import jf.gameserver.model.quest.Quest;

public class RequestTutorialQuestionMark extends L2GameClientPacket
{
	// format: cd
	int _number = 0;

	@Override
	protected void readImpl()
	{
		_number = readD();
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
			FightClubEventManager.getInstance().sendEventPlayerMenu(player);
			return;
		}

		Quest q = QuestHolder.getInstance().getQuest(255);
		if(q != null)
			player.processQuestEvent(q.getId(), "QM" + _number, null);
			
		if (_number == player.getObjectId())
			Achievements.getInstance().onBypass(player, "_bbs_achievements", null);			
	}
}