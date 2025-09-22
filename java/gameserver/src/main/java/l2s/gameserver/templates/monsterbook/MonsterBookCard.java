package l2s.gameserver.templates.monsterbook;

import java.util.ArrayList;
import java.util.List;
import l2s.gameserver.model.base.FactionType;

public class MonsterBookCard
{
    private final int _id;
    private final int _monsterId;
    private final FactionType _faction;
    private final List<MonsterBookReward> _rewards = new ArrayList<MonsterBookReward>();
    private int _maxLevel = 0;
    private int _maxKills = 0;
    
    public MonsterBookCard(int id, int monsterId, FactionType faction) 
	{  
        _id = id;
        _monsterId = monsterId;
        _faction = faction;
    }
    
    public int getId() 
	{
        return _id;
    }
    
    public int getMonsterId() 
	{
        return _monsterId;
    }
    
    public FactionType getFaction() 
	{
        return _faction;
    }
    
    public MonsterBookReward getReward(int level) 
	{
        return _rewards.get(level);
    }
    
    public void addReward(MonsterBookReward reward) 
	{
        _rewards.add(reward);
        _maxLevel = Math.max(_maxLevel, reward.getLevel());
        _maxKills = Math.max(_maxKills, reward.getKills());
    }
    
    public int getMaxLevel() 
	{
        return _maxLevel;
    }
    
    public int getMaxKills() 
	{
        return _maxKills;
    }
}
