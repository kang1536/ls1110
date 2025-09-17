package jf.gameserver.network.l2.s2c;

import jf.gameserver.model.Player;
import jf.gameserver.model.quest.Quest;
import jf.gameserver.model.quest.QuestState;

public class GMViewQuestInfo extends L2GameServerPacket
{
	private final Player _cha;

	public GMViewQuestInfo(Player cha)
	{
		_cha = cha;
	}

	@Override
	protected final void writeImpl()
	{
		writeC(0x99);
		writeS(_cha.getName());

		Quest[] quests = _cha.getAllActiveQuests();

		if(quests.length == 0)
		{
			writeH(0);
			writeH(0);
			return;
		}

		writeH(quests.length);
		for(Quest q : quests)
		{
			writeD(q.getId());
			QuestState qs = _cha.getQuestState(q);
			writeD(qs == null ? 0 : qs.getCondsMask());
		}

		writeH(0); //количество элементов типа: ddQd , как-то связано с предметами
	}
}