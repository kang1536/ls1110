package l2s.gameserver.network.l2.s2c;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import l2s.gameserver.data.xml.holder.MonsterBookHolder;
import l2s.gameserver.model.Player;
import l2s.gameserver.templates.monsterbook.MonsterBookCard;

public class ExMonsterBook extends L2GameServerPacket
{
    private final Player _player;
    private final List<Integer> _cardIds = new ArrayList<Integer>();
	
    public ExMonsterBook(Player player) 
	{
        _player = player;
        for (MonsterBookCard card : MonsterBookHolder.getInstance().getCards()) 
		{
            if (player.getMonsterBook().getKills(card.getId()) > 0) 
			{
                _cardIds.add(card.getId());
            }
        }
    }
    
    @Override
    protected void writeImpl() 
	{
        writeH(_cardIds.size());
        for (int cardId : _cardIds) 
		{
            writeH(cardId);
            writeC(_player.getMonsterBook().getLevel(cardId));
            writeD(_player.getMonsterBook().getKills(cardId));
        }
    }
}
