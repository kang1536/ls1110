package l2s.gameserver.templates.monsterbook;

public class MonsterBookReward
{
    private final int _level;
    private final int _kills;
    private final long _exp;
    private final long _sp;
    private final int _points;
    
    public MonsterBookReward(int level, int kills, long exp, long sp, int points) 
	{
        _level = level;
        _kills = kills;
        _exp = exp;
        _sp = sp;
        _points = points;
    }
    
    public int getLevel() 
	{
        return _level;
    }
    
    public int getKills() 
	{
        return _kills;
    }
    
    public long getExp() 
	{
        return _exp;
    }
    
    public long getSp() 
	{
        return _sp;
    }
    
    public int getPoints() 
	{
        return _points;
    }
}
