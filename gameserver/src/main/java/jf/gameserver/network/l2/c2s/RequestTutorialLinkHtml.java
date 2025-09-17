package jf.gameserver.network.l2.c2s;

import jf.gameserver.data.QuestHolder;
import jf.gameserver.model.entity.achievements.Achievements;
import jf.gameserver.model.Player;
import jf.gameserver.model.quest.Quest;

public class RequestTutorialLinkHtml extends L2GameClientPacket
{
	// format: cS

	String _bypass;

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

		Quest q = QuestHolder.getInstance().getQuest(255);
		if(q != null)
			player.processQuestEvent(q.getId(), _bypass, null);
			
		if (_bypass.startsWith("_bbs_achievements"))
		{
			_bypass = _bypass.replaceAll("%", " ");
			
			if (_bypass.length() < 5)
				return;
			
			Achievements.getInstance().onBypass(player, _bypass, null);
		}			
	}
}