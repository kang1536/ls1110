package jf.gameserver.data.xml.parser;

import java.io.File;

import org.dom4j.Element;

import jf.commons.data.xml.AbstractParser;
import jf.gameserver.Config;
import jf.gameserver.data.xml.holder.AdditionalDropHolder;
import jf.gameserver.model.reward.RewardData;
import jf.gameserver.templates.npc.AdditionalDrop;

public final class AdditionalDropParser extends AbstractParser<AdditionalDropHolder>
{
	private AdditionalDropParser()
	{
		super(AdditionalDropHolder.getInstance());
	}

	@Override
	public File getXMLPath()
	{
		return new File(Config.DATAPACK_ROOT, "data/vip/additional_drop.xml");
	}

	@Override
	public String getDTDFileName()
	{
		return "additional_drop.dtd";
	}

	@Override
	protected void readData(Element rootElement) throws Exception
	{
		for (Element element : rootElement.elements("drop"))
		{
			int minLevel = Integer.parseInt(element.attributeValue("min_level"));
			int maxLevel = Integer.parseInt(element.attributeValue("max_level"));
			boolean levelPenalty = Boolean.parseBoolean(element.attributeValue("level_penalty"));
			int monsterType = Integer.parseInt(element.attributeValue("monster_type"));
			AdditionalDrop additionalDrop = new AdditionalDrop(minLevel, maxLevel, levelPenalty, monsterType);
			for (Element element1 : element.elements("npcs"))
			{
				for (Element element2 : element1.elements("npc"))
				{
					additionalDrop.getNpcs().add(Integer.parseInt(element2.attributeValue("id")));
				}
			}
			for (Element element1 : element.elements("reward"))
			{
				additionalDrop.getRewardItems().add(RewardData.parseReward(element1));
			}
			getHolder().addDrop(additionalDrop);
		}
	}
	
	public static AdditionalDropParser getInstance()
	{
		return SingletonHolder._instance;
	}
	
	private static class SingletonHolder
	{
		protected final static AdditionalDropParser _instance = new AdditionalDropParser();
	}
}