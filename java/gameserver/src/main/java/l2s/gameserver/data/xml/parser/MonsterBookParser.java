package l2s.gameserver.data.xml.parser;

import java.io.File;
import java.util.Iterator;

import l2s.commons.data.xml.AbstractHolder;
import l2s.commons.data.xml.AbstractParser;
import l2s.gameserver.Config;
import l2s.gameserver.data.xml.holder.MonsterBookHolder;
import l2s.gameserver.model.base.FactionType;
import l2s.gameserver.templates.monsterbook.MonsterBookCard;
import l2s.gameserver.templates.monsterbook.MonsterBookReward;

import org.dom4j.Element;

public final class MonsterBookParser extends AbstractParser<MonsterBookHolder>
{
    private static final MonsterBookParser INSTANCE = new MonsterBookParser();
    
    public static MonsterBookParser getInstance() 
	{
        return INSTANCE;
    }
    
    private MonsterBookParser() 
	{
        super(MonsterBookHolder.getInstance());
    }
    
    public File getXMLPath() 
	{
        return new File(Config.DATAPACK_ROOT, "data/monster_book.xml");
    }
    
    public String getDTDFileName() {
        return "monster_book.dtd";
    }
    
    protected void readData(final Element rootElement) throws Exception 
	{
        final Iterator<Element> iterator = rootElement.elementIterator("card");
        while (iterator.hasNext()) 
		{
            final Element element = iterator.next();
            final int id = parseInt(element, "id");
            final int monster = parseInt(element, "monster");
            final FactionType faction = FactionType.valueOf(parseString(element, "faction").toUpperCase());
            final MonsterBookCard card = new MonsterBookCard(id, monster, faction);
            final Iterator<Element> rewardsIterator = element.elementIterator("rewards");
            while (rewardsIterator.hasNext()) 
			{
                final Element rewardsElement = rewardsIterator.next();
                final int level = parseInt(rewardsElement, "level");
                final int kills = parseInt(rewardsElement, "kills");
                final long exp = parseLong(rewardsElement, "exp");
                final long sp = parseLong(rewardsElement, "sp");
                final int points = parseInt(rewardsElement, "points");
                card.addReward(new MonsterBookReward(level, kills, exp, sp, points));
            }
            (getHolder()).addCard(card);
        }
    }
   
}
