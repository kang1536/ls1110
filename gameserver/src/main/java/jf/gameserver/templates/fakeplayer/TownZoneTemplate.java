package jf.gameserver.templates.fakeplayer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.dom4j.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jf.gameserver.data.xml.holder.ZoneHolder;
import jf.gameserver.data.xml.parser.ZoneParser;
import jf.gameserver.model.Zone.ZoneType;
import jf.gameserver.templates.StatsSet;
import jf.gameserver.templates.ZoneTemplate;
import jf.gameserver.templates.fakeplayer.actions.OrdinaryActions;

/**
 * @author Bonux
**/
public class TownZoneTemplate
{
	private static final Logger _log = LoggerFactory.getLogger(FakePlayerAITemplate.class);

	private final ZoneTemplate _zoneTemplates;
	private final OrdinaryActions _actions;

	public TownZoneTemplate(ZoneTemplate zoneTemplates, OrdinaryActions actions)
	{
		_zoneTemplates = zoneTemplates;
		_actions = actions;
	}

	public ZoneTemplate getZoneTemplates()
	{
		return _zoneTemplates;
	}

	public OrdinaryActions getActions()
	{
		return _actions;
	}

	public static TownZoneTemplate parse(Element element)
	{
		Element tempElement = element.element("zone");
		if(tempElement == null)
		{
			_log.warn("Cannot find \"zone\" element!");
			return null;
		}

		String name = element.attributeValue("name");

	    ZoneTemplate zoneTemplate;
		try
		{
			String zoneName = tempElement.attributeValue("name");
			if(zoneName != null)
			{
				zoneTemplate = ZoneHolder.getInstance().getTemplate(zoneName);
			}
			else
			{
				StatsSet zoneDat = new StatsSet();
				zoneDat.set("name", name);
				zoneDat.set("type", ZoneType.dummy.toString());
				zoneTemplate = ZoneParser.parseZone(tempElement, zoneDat);
			}
		}
		catch(Exception e)
		{
			_log.error("Error while parse zone: ", e);
			return null;
		}

		tempElement = element.element("actions");
		if(tempElement == null)
		{
			_log.warn("Cannot find \"actions\" element!");
			return null;
		}
		OrdinaryActions actions = OrdinaryActions.parse(tempElement);
		return new TownZoneTemplate(zoneTemplate, actions);
	}
}