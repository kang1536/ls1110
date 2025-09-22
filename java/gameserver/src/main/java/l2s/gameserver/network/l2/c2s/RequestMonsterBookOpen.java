package l2s.gameserver.network.l2.c2s;

import l2s.gameserver.model.Player;
import l2s.gameserver.network.l2.GameClient;
import l2s.gameserver.network.l2.components.IBroadcastPacket;
import l2s.gameserver.network.l2.s2c.ExMonsterBook;
import l2s.gameserver.network.l2.s2c.ExMonsterBookOpenResult;

public class RequestMonsterBookOpen extends L2GameClientPacket
{
    @Override
    protected void readImpl() 
	{
    }
    
    @Override
    protected void runImpl() 
	{
        final Player activeChar = getClient().getActiveChar();
        if (activeChar == null) 
		{
            return;
        }
        activeChar.sendPacket(ExMonsterBookOpenResult.OPEN);
        activeChar.sendPacket(new ExMonsterBook(activeChar));
    }
}
