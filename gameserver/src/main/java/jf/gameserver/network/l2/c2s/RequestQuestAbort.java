package jf.gameserver.network.l2.c2s;

import jf.gameserver.data.QuestHolder;
import jf.gameserver.model.Player;
import jf.gameserver.model.quest.Quest;
import jf.gameserver.model.quest.QuestState;
import jf.gameserver.utils.Log;

public class RequestQuestAbort extends L2GameClientPacket
{
	private int _questID;

	@Override
	protected void readImpl()
	{
		_questID = readD();
	}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		Quest quest = QuestHolder.getInstance().getQuest(_questID);
		if(activeChar == null || quest == null)
			return;

		if(!quest.canAbortByPacket())
			return;

		QuestState qs = activeChar.getQuestState(quest);
		if(qs != null && !qs.isCompleted())
		{
			qs.abortQuest();
			Log.LogEvent(activeChar.getName(), "Quests", "AbortQuest", "quest ID: "+quest.getId()+" aborted");
		}	
	}
}