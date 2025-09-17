package jf.gameserver.data.xml.parser;

import java.io.File;
import java.util.Iterator;

import jf.commons.data.xml.AbstractParser;
import jf.gameserver.Config;
import jf.gameserver.data.xml.holder.FoundationHolder;

import org.dom4j.Element;

public final class FoundationParser extends AbstractParser<FoundationHolder>
{
	private static final FoundationParser _instance = new FoundationParser();

	public static FoundationParser getInstance()
	{
		return _instance;
	}

	private FoundationParser()
	{
		super(FoundationHolder.getInstance());
	}

	@Override
	public File getXMLPath()
	{
		return new File(Config.DATAPACK_ROOT, "data/foundation/foundation.xml");
	}

	@Override
	public String getDTDFileName()
	{
		return "foundation.dtd";
	}

	@Override
	protected void readData(Element rootElement) throws Exception
	{
		for (Iterator<Element> iterator = rootElement.elementIterator("foundation"); iterator.hasNext();)
		{
			Element foundation = iterator.next();
			int simple = Integer.parseInt(foundation.attributeValue("simple"));
			int found = Integer.parseInt(foundation.attributeValue("found"));

			getHolder().addFoundation(simple, found);
		}
	}
}