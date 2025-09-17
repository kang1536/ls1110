package jf.gameserver.model.actor.recorder;

import jf.gameserver.model.Servitor;

/**
 * @author G1ta0
 */
public class ServitorStatsChangeRecorder extends CharStatsChangeRecorder<Servitor>
{
	public ServitorStatsChangeRecorder(Servitor actor)
	{
		super(actor);
	}

	@Override
	protected void onSendChanges()
	{
		super.onSendChanges();

		if ((_changes & SEND_CHAR_INFO) == SEND_CHAR_INFO)
			_activeChar.sendPetInfo();
		else if ((_changes & BROADCAST_CHAR_INFO) == BROADCAST_CHAR_INFO)
			_activeChar.broadcastCharInfo();
	}
}
