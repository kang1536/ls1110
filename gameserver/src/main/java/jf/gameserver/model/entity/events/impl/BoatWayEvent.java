package jf.gameserver.model.entity.events.impl;

import java.util.List;

import jf.commons.collections.LazyArrayList;
import jf.commons.collections.MultiValueSet;
import jf.gameserver.Config;
import jf.gameserver.data.BoatHolder;
import jf.gameserver.instancemanager.ReflectionManager;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Player;
import jf.gameserver.model.entity.boat.Boat;
import jf.gameserver.model.entity.boat.ClanAirShip;
import jf.gameserver.model.entity.events.GlobalEvent;
import jf.gameserver.model.entity.events.objects.BoatPoint;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.L2GameServerPacket;
import jf.gameserver.utils.Location;
import jf.gameserver.utils.MapUtils;

/**
 * @author VISTALL
 * @date  17:48/26.12.2010
 */
public class BoatWayEvent extends GlobalEvent
{
	public static final String BOAT_POINTS = "boat_points";

	private final int _ticketId;
	private final Location _returnLoc;
	private final Boat _boat;
	private final Location[] _broadcastPoints;

	public BoatWayEvent(ClanAirShip boat)
	{
		super(boat.getObjectId(), "ClanAirShip");
		_ticketId = 0;
		_boat = boat;
		_returnLoc = null;
		_broadcastPoints = new Location[1];
		_broadcastPoints[0] = boat.getLoc();
	}

	public BoatWayEvent(MultiValueSet<String> set)
	{
		super(set);
		_ticketId = set.getInteger("ticketId", 0);
		_returnLoc = Location.parseLoc(set.getString("return_point"));
		String className = set.getString("class", null);
		if(className != null)
		{
			_boat = BoatHolder.getInstance().initBoat(getName(), className);
			Location loc = Location.parseLoc(set.getString("spawn_point"));
			_boat.setLoc(loc, true);
			_boat.setHeading(loc.h);
		}
		else
		{
			_boat = BoatHolder.getInstance().getBoat(getName());
		}
		_boat.setWay(className != null ? 1 : 0, this);

		final String brPoints = set.getString("broadcast_point", null);
		if(brPoints == null)
		{
			_broadcastPoints = new Location[1];
			_broadcastPoints[0] = _boat.getLoc();
		}
		else
		{
			final String[] points = brPoints.split(";");
			_broadcastPoints = new Location[points.length];
			for(int i = 0; i < points.length; i++)
				_broadcastPoints[i] = Location.parseLoc(points[i]);
		}
	}

	@Override
	public void initEvent()
	{}

	@Override
	public void startEvent()
	{
		L2GameServerPacket startPacket = _boat.startPacket();
		for(Player player : _boat.getPlayers())
		{
			if(_ticketId > 0)
			{
				if(player.consumeItem(_ticketId, 1))
				{
					if(startPacket != null)
						player.sendPacket(startPacket);
				}
				else
				{
					player.sendPacket(SystemMsg.YOU_DO_NOT_POSSESS_THE_CORRECT_TICKET_TO_BOARD_THE_BOAT);
					_boat.oustPlayer(player, _returnLoc, true);
				}
			}
			else
			{
				if(startPacket != null)
					player.sendPacket(startPacket);
			}
		}

		moveNext();
	}

	public void moveNext()
	{
		List<BoatPoint> points = getObjects(BOAT_POINTS);

		if(_boat.getRunState() >= points.size())
		{
			_boat.trajetEnded(true);
			clearActions();
			return;
		}

		final BoatPoint bp = points.get(_boat.getRunState());

		if(bp.getSpeed1() >= 0)
			_boat.setMoveSpeed(bp.getSpeed1());
		if(bp.getSpeed2() >= 0)
			_boat.setRotationSpeed(bp.getSpeed2());

		if(_boat.getRunState() == 0)
			_boat.broadcastCharInfo();

		_boat.setRunState(_boat.getRunState() + 1);

		if(bp.isTeleport())
			_boat.teleportShip(bp.getX(), bp.getY(), bp.getZ());
		else
			_boat.moveToLocation(bp.getX(), bp.getY(), bp.getZ(), 0, false);
	}

	@Override
	public void reCalcNextTime(boolean onInit)
	{
		registerActions();
	}

	@Override
	protected long startTimeMillis()
	{
		return System.currentTimeMillis();
	}

	@Override
	public List<Player> broadcastPlayers(int range)
	{
		List<Player> players = new LazyArrayList<Player>(64);
		if(range > 0)
		{
			for(Location loc : _broadcastPoints)
			{
				for(Player player : GameObjectsStorage.getAllPlayersForIterate())
				{
					if(player.getReflection() != ReflectionManager.DEFAULT)
						continue;
					if(player.isInRangeZ(loc, range) && !players.contains(player))
						players.add(player);
				}
			}
		}
		else
		{
			int offset = Config.SHOUT_OFFSET;
			for(Location loc : _broadcastPoints)
			{
				int rx = MapUtils.regionX(loc.getX());
				int ry = MapUtils.regionY(loc.getY());
				for(Player player : GameObjectsStorage.getAllPlayersForIterate())
				{
					if(player.getReflection() != ReflectionManager.DEFAULT)
						continue;

					int tx = MapUtils.regionX(player);
					int ty = MapUtils.regionY(player);
					if(tx >= rx - offset && tx <= rx + offset && ty >= ry - offset && ty <= ry + offset && !players.contains(player))
						players.add(player);
				}
			}
		}

		return players;
	}

	@Override
	public void printInfo()
	{
		//
	}

	public Location getReturnLoc()
	{
		return _returnLoc;
	}
}
