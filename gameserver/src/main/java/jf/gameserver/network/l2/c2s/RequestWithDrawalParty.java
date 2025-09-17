package jf.gameserver.network.l2.c2s;

import jf.gameserver.Config;
import jf.gameserver.instancemanager.ReflectionManager;
import jf.gameserver.model.Party;
import jf.gameserver.model.Player;
import jf.gameserver.model.entity.Reflection;
import jf.gameserver.model.entity.DimensionalRift;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.utils.Log;

public class RequestWithDrawalParty extends L2GameClientPacket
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

		Party party = activeChar.getParty();
		if(party == null)
		{
			activeChar.sendActionFailed();
			return;
		}	
		
		if(activeChar.isInOlympiadMode())
		{
			activeChar.sendMessage(new CustomMessage("common.PartyOuts", activeChar));
			return;
		}

		if(Config.DISABLE_PARTY_LEAVE_INSTANCE && activeChar.getReflection() != ReflectionManager.DEFAULT)
		{
			activeChar.sendMessage("实例期间，禁止退出组");
			activeChar.sendActionFailed();
			return;
		}	
		
		Reflection r = activeChar.getParty().getReflection();
		if(r != null && r instanceof DimensionalRift && activeChar.getReflection().equals(r))
			activeChar.sendMessage(new CustomMessage("jf.gameserver.network.l2.c2s.RequestWithDrawalParty.Rift", activeChar));
		else if(r != null && activeChar.isInCombat())
		{
			activeChar.sendMessage(new CustomMessage("common.PartyOuts", activeChar));
		}		
		else
		{
			activeChar.leaveParty();
			Log.LogEvent(activeChar.getName(), "Party", "LeftParty", "");
		}	
	}
}