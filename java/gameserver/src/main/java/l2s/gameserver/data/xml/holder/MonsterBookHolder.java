package l2s.gameserver.data.xml.holder;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import l2s.commons.data.xml.AbstractHolder;
import l2s.gameserver.templates.monsterbook.MonsterBookCard;

public final class MonsterBookHolder extends AbstractHolder
{
    private static final MonsterBookHolder _instance = new MonsterBookHolder();
	
    private final Map<Integer, MonsterBookCard> cardsById = new HashMap<Integer, MonsterBookCard>();
    private final Map<Integer, MonsterBookCard> cardsByMonsterId = new HashMap<Integer, MonsterBookCard>();
     
    public static MonsterBookHolder getInstance() 
	{
        return _instance;
    }
    
    public void addCard(MonsterBookCard card) 
	{
        cardsById.put(card.getId(), card);
        cardsByMonsterId.put(card.getMonsterId(), card);
    }
    
    public MonsterBookCard getCardById(int id) 
	{
        return cardsById.get(id);
    }
    
    public MonsterBookCard getCardByMonsterId(int monsterId) 
	{
        return cardsByMonsterId.get(monsterId);
    }
    
    public Collection<MonsterBookCard> getCards() 
	{
        return cardsById.values();
    }
    
    public int size() 
	{
        return cardsById.size();
    }
    
    public void clear() 
	{
        cardsById.clear();
        cardsByMonsterId.clear();
    }
}
