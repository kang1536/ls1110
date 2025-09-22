package l2s.gameserver.network.l2.s2c;

public class ExMonsterBookOpenResult extends L2GameServerPacket
{
    public static final L2GameServerPacket OPEN = new ExMonsterBookOpenResult(true);
    public static final L2GameServerPacket CLOSE = new ExMonsterBookOpenResult(false);
    private final boolean _isOpen;
    
    private ExMonsterBookOpenResult(boolean isOpen) 
	{
        _isOpen = isOpen;
    }
    
    @Override
    protected void writeImpl() 
	{
        writeC(_isOpen ? 1 : 0);
    }  
}
