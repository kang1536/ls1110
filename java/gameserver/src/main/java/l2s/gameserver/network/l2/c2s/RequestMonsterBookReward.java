package l2s.gameserver.network.l2.c2s;

import l2s.gameserver.network.l2.*;
import l2s.gameserver.model.*;

public class RequestMonsterBookReward extends L2GameClientPacket
{
    private int _id;
    
    @Override
    protected void readImpl() 
	{
        _id = readH();
    }
    
    @Override
    protected void runImpl() 
	{
        final Player activeChar = getClient().getActiveChar();
        if (activeChar == null) 
		{
            return;
        }
        activeChar.getMonsterBook().giveReward(_id);
    }
}
