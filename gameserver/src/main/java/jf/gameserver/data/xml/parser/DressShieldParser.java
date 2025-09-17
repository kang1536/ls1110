package jf.gameserver.data.xml.parser;

import java.io.File;
import java.util.Iterator;

import jf.commons.data.xml.AbstractParser;
import jf.gameserver.Config;
import jf.gameserver.data.xml.holder.DressShieldHolder;
import jf.gameserver.model.DressShieldData;

import org.dom4j.Element;

public final class DressShieldParser extends AbstractParser<DressShieldHolder>
{
	private static final DressShieldParser _instance = new DressShieldParser();

	public static DressShieldParser getInstance()
	{
		return _instance;
	}

	private DressShieldParser()
	{
		super(DressShieldHolder.getInstance());
	}

	@Override
	public File getXMLPath()
	{
		return new File(Config.DATAPACK_ROOT, "data/dress/shield.xml");
	}

	@Override
	public String getDTDFileName()
	{
		return "shield.dtd";
	}

	@Override
	protected void readData(Element rootElement) throws Exception
	{
		for(Iterator<Element> iterator = rootElement.elementIterator("shield"); iterator.hasNext();)
		{
			String name = null;
			int id, number, itemId;
			long itemCount;
			Element dress = iterator.next();
			number = Integer.parseInt(dress.attributeValue("number"));
			id = Integer.parseInt(dress.attributeValue("id"));
			name = dress.attributeValue("name");

			Element price = dress.element("price");
			itemId = Integer.parseInt(price.attributeValue("id"));
			itemCount = Long.parseLong(price.attributeValue("count"));

			getHolder().addShield(new DressShieldData(number, id, name, itemId, itemCount));
		}
	}
}