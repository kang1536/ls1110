package jf.gameserver.data.xml.parser;

import gnu.trove.map.hash.TIntObjectHashMap;

import java.io.File;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

import org.dom4j.Element;
import jf.commons.data.xml.AbstractParser;
import jf.gameserver.Config;
import jf.gameserver.data.xml.holder.SkillAcquireHolder;
import jf.gameserver.model.SkillLearn;

/**
 * @author: VISTALL
 * @date:  20:55/30.11.2010
 */
public final class SkillAcquireParser extends AbstractParser<SkillAcquireHolder>
{
	private static final SkillAcquireParser _instance = new SkillAcquireParser();

	public static SkillAcquireParser getInstance()
	{
		return _instance;
	}

	protected SkillAcquireParser()
	{
		super(SkillAcquireHolder.getInstance());
	}

	@Override
	public File getXMLPath()
	{
		return new File(Config.DATAPACK_ROOT, "data/skill_tree/");
	}

	@Override
	public boolean isIgnored(File b)
	{
		return false;
	}

	@Override
	public String getDTDFileName()
	{
		return "tree.dtd";
	}

	@Override
	protected void readData(Element rootElement) throws Exception
	{
		for(Iterator<Element> iterator = rootElement.elementIterator("certification_skill_tree"); iterator.hasNext();)
			getHolder().addAllCertificationLearns(parseSkillLearn(iterator.next()));

		for(Iterator<Element> iterator = rootElement.elementIterator("sub_unit_skill_tree"); iterator.hasNext();)
			getHolder().addAllSubUnitLearns(parseSkillLearn(iterator.next()));

		for(Iterator<Element> iterator = rootElement.elementIterator("pledge_skill_tree"); iterator.hasNext();)
			getHolder().addAllPledgeLearns(parseSkillLearn(iterator.next()));

		for(Iterator<Element> iterator = rootElement.elementIterator("collection_skill_tree"); iterator.hasNext();)
			getHolder().addAllCollectionLearns(parseSkillLearn(iterator.next()));

		for(Iterator<Element> iterator = rootElement.elementIterator("gm_skill_tree"); iterator.hasNext();)
			getHolder().addAllGMLearns(parseSkillLearn(iterator.next()));

		for(Iterator<Element> iterator = rootElement.elementIterator("fishing_skill_tree"); iterator.hasNext();)
		{
			Element nxt = iterator.next();
			for(Iterator<Element> classIterator = nxt.elementIterator("race"); classIterator.hasNext();)
			{
				Element classElement = classIterator.next();
				int race = Integer.parseInt(classElement.attributeValue("id"));
				Set<SkillLearn> learns = parseSkillLearn(classElement);
				getHolder().addAllFishingLearns(race, learns);
			}
		}

		for(Iterator<Element> iterator = rootElement.elementIterator("transfer_skill_tree"); iterator.hasNext();)
		{
			Element nxt = iterator.next();
			for(Iterator<Element> classIterator = nxt.elementIterator("class"); classIterator.hasNext();)
			{
				Element classElement = classIterator.next();
				int classId = Integer.parseInt(classElement.attributeValue("id"));
				Set<SkillLearn> learns = parseSkillLearn(classElement);
				getHolder().addAllTransferLearns(classId, learns);
			}
		}

		if ((Config.ALLOW_REBORN_SYSTEM) && (Config.ALLOWED_REBORN_COUNT > 0))
		{
			for(Iterator<Element> iterator = rootElement.elementIterator("reborn_skill_tree"); iterator.hasNext();)
				getHolder().addAllRebornLearns(parseSkillLearn(iterator.next()));
		}
		
		for(Iterator<Element> iterator = rootElement.elementIterator("transformation_skill_tree"); iterator.hasNext();)
		{
			Element nxt = iterator.next();
			for(Iterator<Element> classIterator = nxt.elementIterator("race"); classIterator.hasNext();)
			{
				Element classElement = classIterator.next();
				int race = Integer.parseInt(classElement.attributeValue("id"));
				Set<SkillLearn> learns = parseSkillLearn(classElement);
				getHolder().addAllTransformationLearns(race, learns);
			}
		}
		
		if (Config.LOAD_CUSTOM_CLASS_MERGE)
		{
    		for(Iterator<Element> iterator = rootElement.elementIterator("normal_skill_tree_hb"); iterator.hasNext();)
    		{
    			TIntObjectHashMap<Set<SkillLearn>> map = new TIntObjectHashMap<Set<SkillLearn>>();
    			Element nxt = iterator.next();
    			for(Iterator<Element> classIterator = nxt.elementIterator("class"); classIterator.hasNext();)
    			{
    				Element classElement = classIterator.next();
    				int classId = Integer.parseInt(classElement.attributeValue("id"));
    				Set<SkillLearn> learns = parseSkillLearn(classElement);
  
    				map.put(classId, learns);
    			}

    			getHolder().addAllNormalSkillLearns(map);
		    }			
        }
        else
		{
    		for(Iterator<Element> iterator = rootElement.elementIterator("normal_skill_tree"); iterator.hasNext();)
    		{
    			TIntObjectHashMap<Set<SkillLearn>> map = new TIntObjectHashMap<Set<SkillLearn>>();
    			Element nxt = iterator.next();
    			for(Iterator<Element> classIterator = nxt.elementIterator("class"); classIterator.hasNext();)
    			{
    				Element classElement = classIterator.next();
    				int classId = Integer.parseInt(classElement.attributeValue("id"));
    				Set<SkillLearn> learns = parseSkillLearn(classElement);
  
    				map.put(classId, learns);
    			}

    			getHolder().addAllNormalSkillLearns(map);
		    }						
			
		}		
	}

	private Set<SkillLearn> parseSkillLearn(Element tree)
	{
		Set<SkillLearn> skillLearns = new HashSet<SkillLearn>();
		for(Iterator<Element> iterator = tree.elementIterator("skill"); iterator.hasNext();)
		{
			Element element = iterator.next();

			int id = Integer.parseInt(element.attributeValue("id"));
			int level = Integer.parseInt(element.attributeValue("level"));
			int cost = element.attributeValue("cost") == null ? 0 : Integer.parseInt(element.attributeValue("cost"));
			int min_level = element.attributeValue("min_level") == null ? 1 : Integer.parseInt(element.attributeValue("min_level"));
			int item_id = element.attributeValue("item_id") == null ? 0 : Integer.parseInt(element.attributeValue("item_id"));
			long item_count = element.attributeValue("item_count") == null ? 1 : Long.parseLong(element.attributeValue("item_count"));
			boolean clicked = element.attributeValue("clicked") != null && Boolean.parseBoolean(element.attributeValue("clicked"));

			skillLearns.add(new SkillLearn(id, level, min_level, cost, item_id, item_count, clicked));
		}

		return skillLearns;
	}
}
