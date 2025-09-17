package jf.gameserver.network.l2.c2s;

import jf.gameserver.data.xml.holder.EventHolder;
import jf.gameserver.model.Player;
import jf.gameserver.model.entity.events.EventType;
import jf.gameserver.model.entity.events.impl.DominionSiegeRunnerEvent;
import jf.gameserver.network.l2.s2c.ExReplyDominionInfo;
import jf.gameserver.network.l2.s2c.ExShowOwnthingPos;

public class RequestExDominionInfo extends L2GameClientPacket
{
	@Override
	protected void readImpl()
	{}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		if(activeChar == null)
			return;

		activeChar.sendPacket(new ExReplyDominionInfo());

		DominionSiegeRunnerEvent runnerEvent = EventHolder.getInstance().getEvent(EventType.MAIN_EVENT, 1);
		if(runnerEvent.isInProgress())
			activeChar.sendPacket(new ExShowOwnthingPos());
	}
}