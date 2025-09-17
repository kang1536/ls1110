package jf.gameserver.model.entity.events.objects;

import java.util.concurrent.ScheduledFuture;

import org.apache.commons.lang3.ArrayUtils;
import jf.commons.dao.JdbcEntityState;
import jf.commons.threading.RunnableImpl;
import jf.gameserver.Config;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.data.xml.holder.EventHolder;
import jf.gameserver.data.xml.holder.NpcHolder;
import jf.gameserver.idfactory.IdFactory;
import jf.gameserver.model.Creature;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.entity.events.EventType;
import jf.gameserver.model.entity.events.GlobalEvent;
import jf.gameserver.model.entity.events.impl.DominionSiegeEvent;
import jf.gameserver.model.entity.events.impl.DominionSiegeRunnerEvent;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.model.instances.TerritoryWardInstance;
import jf.gameserver.model.items.attachment.FlagItemAttachment;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.Zone.ZoneType;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.SystemMessage2;
import jf.gameserver.templates.npc.NpcTemplate;
import jf.gameserver.utils.ItemFunctions;
import jf.gameserver.utils.Location;

/**
 * @author VISTALL
 * @date 13:24/08.04.2011
 */
public class TerritoryWardObject implements SpawnableObject, FlagItemAttachment
{
	private final int _itemId;
	private final NpcTemplate _template;
	private final Location _location;
	private boolean _isOutOfZone;
	
	private ScheduledFuture<?> _startTimerTask;
	
	private NpcInstance _wardNpcInstance;
	private ItemInstance _wardItemInstance;

	public TerritoryWardObject(int itemId, int npcId, Location location)
	{
		_itemId = itemId;
		_template = NpcHolder.getInstance().getTemplate(npcId);
		_location = location;
	}
	
	@Override
	public void spawnObject(GlobalEvent event)
	{
		_wardItemInstance = ItemFunctions.createItem(_itemId);
		_wardItemInstance.setAttachment(this);

		_wardNpcInstance = new TerritoryWardInstance(IdFactory.getInstance().getNextId(), _template, this);
		_wardNpcInstance.addEvent(event);
		_wardNpcInstance.setCurrentHpMp(_wardNpcInstance.getMaxHp(), _wardNpcInstance.getMaxMp());
		_wardNpcInstance.spawnMe(_location);
		_startTimerTask = null;
		_isOutOfZone = false;
	}
	
	private void stopTerrFlagCountDown()
	{
		if(_startTimerTask != null)
		{
			_startTimerTask.cancel(false);
			_startTimerTask = null;	
			_isOutOfZone = false;	
		}		
	}
	
	@Override
	public void despawnObject(GlobalEvent event)
	{
		if(_wardItemInstance == null || _wardNpcInstance == null)
			return;

		Player owner = GameObjectsStorage.getPlayer(_wardItemInstance.getOwnerId());
		if(owner != null)
		{
			owner.getInventory().destroyItem(_wardItemInstance);
			owner.sendDisarmMessage(_wardItemInstance);
		}
		_wardItemInstance.setAttachment(null);
		_wardItemInstance.setJdbcState(JdbcEntityState.UPDATED);
		_wardItemInstance.delete();
		_wardItemInstance.deleteMe();
		_wardItemInstance = null;

		_wardNpcInstance.deleteMe();
		_wardNpcInstance = null;
		
		stopTerrFlagCountDown();
	}

	@Override
	public void refreshObject(GlobalEvent event)
	{
		//
	}

	@Override
	public void onLogout(Player player)
	{
		player.getInventory().removeItem(_wardItemInstance);

		_wardItemInstance.setOwnerId(0);
		_wardItemInstance.setJdbcState(JdbcEntityState.UPDATED);
		_wardItemInstance.update();

		_wardNpcInstance.setCurrentHpMp(_wardNpcInstance.getMaxHp(), _wardNpcInstance.getMaxMp(), true);
		_wardNpcInstance.spawnMe(_location);
		stopTerrFlagCountDown();
		_isOutOfZone = false;
	}

	@Override
	public void onDeath(Player owner, Creature killer)
	{
		Location loc = owner.getLoc();

		owner.getInventory().removeItem(_wardItemInstance);
		owner.sendPacket(new SystemMessage2(SystemMsg.YOU_HAVE_DROPPED_S1).addName(_wardItemInstance));

		_wardItemInstance.setOwnerId(0);
		_wardItemInstance.setJdbcState(JdbcEntityState.UPDATED);
		_wardItemInstance.update();

		_wardNpcInstance.setCurrentHpMp(_wardNpcInstance.getMaxHp(), _wardNpcInstance.getMaxMp(), true);
		_wardNpcInstance.spawnMe(loc);

		DominionSiegeRunnerEvent runnerEvent = EventHolder.getInstance().getEvent(EventType.MAIN_EVENT, 1);
		runnerEvent.broadcastTo(new SystemMessage2(SystemMsg.THE_CHARACTER_THAT_ACQUIRED_S1S_WARD_HAS_BEEN_KILLED).addResidenceName(getDominionId()));
		stopTerrFlagCountDown();
		_isOutOfZone = false;
	}

	@Override
	public boolean canPickUp(Player player)
	{
		return true;
	}

	@Override
	public void pickUp(Player player)
	{
		player.getInventory().addItem(_wardItemInstance);
		player.getInventory().equipItem(_wardItemInstance);

		player.sendPacket(SystemMsg.YOUVE_ACQUIRED_THE_WARD);

		DominionSiegeRunnerEvent runnerEvent = EventHolder.getInstance().getEvent(EventType.MAIN_EVENT, 1);
		runnerEvent.broadcastTo(new SystemMessage2(SystemMsg.THE_S1_WARD_HAS_BEEN_DESTROYED_C2_NOW_HAS_THE_TERRITORY_WARD).addResidenceName(getDominionId()).addName(player));
		checkZoneForTerr(player);
	}
		
	public boolean isFlagOut()
	{
		return _isOutOfZone;
	}
	private void checkZoneForTerr(Player player)
	{
		if(!player.isInZone(ZoneType.SIEGE))
			startTerrFlagCountDown(player);
	}
	
	public void startTerrFlagCountDown(Player player)
	{
		if(_startTimerTask != null)
		{
			_startTimerTask.cancel(false);
			_startTimerTask = null;			
		}	
		_startTimerTask = ThreadPoolManager.getInstance().schedule(new DropFlagInstance(player), Config.INTERVAL_FLAG_DROP*60000);
		
		player.sendMessage("你已经离开了战区！旗帜将于"+Config.INTERVAL_FLAG_DROP+" 分钟后消失！");
			
		_isOutOfZone = true;	
		
	}
	
	private class DropFlagInstance extends RunnableImpl
	{
		private Player _player;
		
		public DropFlagInstance(Player player)
		{
			_player = player;
		}
		
		@Override
		public void runImpl() throws Exception
		{
			onLogout(_player);
		}
	}
	
	@Override
	public boolean canAttack(Player player)
	{
		player.sendPacket(SystemMsg.THAT_WEAPON_CANNOT_PERFORM_ANY_ATTACKS);
		return false;
	}

	@Override
	public boolean canCast(Player player, Skill skill)
	{
		if(player.getActiveWeaponTemplate() == null)
		{
			player.sendPacket(SystemMsg.THAT_WEAPON_CANNOT_USE_ANY_OTHER_SKILL_EXCEPT_THE_WEAPONS_SKILL);
			return false;
		}

		Skill[] skills = player.getActiveWeaponTemplate().getAttachedSkills();
		if(!ArrayUtils.contains(skills, skill))
		{
			player.sendPacket(SystemMsg.THAT_WEAPON_CANNOT_USE_ANY_OTHER_SKILL_EXCEPT_THE_WEAPONS_SKILL);
			return false;
		}
		else
			return true;
	}

	@Override
	public void setItem(ItemInstance item)
	{

	}

	public Location getWardLocation()
	{
		if(_wardItemInstance == null || _wardNpcInstance == null)
			return null;

		if(_wardItemInstance.getOwnerId() > 0)
		{
			Player player = GameObjectsStorage.getPlayer(_wardItemInstance.getOwnerId());
			if(player != null)
				return player.getLoc();
		}

		return _wardNpcInstance.getLoc();
	}

	public NpcInstance getWardNpcInstance()
	{
		return _wardNpcInstance;
	}

	public ItemInstance getWardItemInstance()
	{
		return _wardItemInstance;
	}

	public int getDominionId()
	{
		return _itemId - 13479;
	}

	public DominionSiegeEvent getEvent()
	{
		return _wardNpcInstance.getEvent(DominionSiegeEvent.class);
	}
}
