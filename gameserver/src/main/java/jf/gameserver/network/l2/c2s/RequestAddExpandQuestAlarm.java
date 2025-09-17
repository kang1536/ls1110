package jf.gameserver.network.l2.c2s;

import jf.gameserver.model.Player;
import jf.gameserver.model.quest.QuestState;
import jf.gameserver.network.l2.s2c.ExQuestNpcLogList;

/**
 * @author VISTALL
 * @date 14:47/26.02.2011
 */
public class RequestAddExpandQuestAlarm extends L2GameClientPacket
{
	private int _questId;

	@Override
	protected void readImpl() throws Exception
	{
		_questId = readD();
	}

	@Override
	protected void runImpl() throws Exception
	{
		Player player = getClient().getActiveChar();
		if(player == null)
			return;

		QuestState state = player.getQuestState(_questId);
		if(state == null)
			return;

		player.sendPacket(new ExQuestNpcLogList(state));
	}
}
