package jf.gameserver.data.xml.holder;

import jf.commons.data.xml.AbstractHolder;
import jf.gameserver.model.Player;
import jf.gameserver.model.entity.events.EventType;
import jf.gameserver.model.entity.events.GlobalEvent;
import org.napile.primitive.maps.IntObjectMap;
import org.napile.primitive.maps.impl.TreeIntObjectMap;

/**
 * @author VISTALL
 * @date  12:55/10.12.2010
 */
public final class EventHolder extends AbstractHolder
{
	private static final EventHolder _instance = new EventHolder();
	private final IntObjectMap<GlobalEvent> _events = new TreeIntObjectMap<GlobalEvent>();
	public static int FIGHT_CLUB_EVENTS = 0;

	public static EventHolder getInstance()
	{
		return _instance;
	}

	public void addEvent(EventType type, GlobalEvent event)
	{
		_events.put(type.step() + event.getId(), event);

		if(type == EventType.FIGHT_CLUB_EVENT)
			FIGHT_CLUB_EVENTS += 1;
	}

	@SuppressWarnings("unchecked")
	public <E extends GlobalEvent> E getEvent(EventType type, int id)
	{
		return (E) _events.get(type.step() + id);
	}

	public void findEvent(Player player)
	{
		for(GlobalEvent event : _events.values())
			if(event.isParticle(player))
				player.addEvent(event);
	}

	public void callInit()
	{
		for(GlobalEvent event : _events.values())
			event.initEvent();
	}

	@Override
	public int size()
	{
		return _events.size();
	}

	@Override
	public void clear()
	{
		FIGHT_CLUB_EVENTS = 0;
		_events.clear();
	}
}
