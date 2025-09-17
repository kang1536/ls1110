package jf.gameserver.ai;

import static jf.gameserver.ai.CtrlIntention.AI_INTENTION_ACTIVE;
import static jf.gameserver.ai.CtrlIntention.AI_INTENTION_ATTACK;
import static jf.gameserver.ai.CtrlIntention.AI_INTENTION_PICK_UP;

import java.awt.Color;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.concurrent.Future;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.Objects;

import org.napile.primitive.collections.IntCollection;
import org.napile.primitive.sets.IntSet;
import org.napile.primitive.lists.IntList;
import org.napile.primitive.lists.impl.ArrayIntList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jf.commons.util.Rnd;
import jf.commons.dbutils.DbUtils;
import jf.gameserver.cache.CrestCache;
import jf.gameserver.cache.ImagesCache;
import jf.gameserver.cache.Msg;
import jf.gameserver.Config;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.dao.CharacterDAO;
import jf.gameserver.dao.OlympiadHistoryDAO;
import jf.gameserver.dao.OlympiadNobleDAO;
import jf.gameserver.data.xml.holder.FakePlayersHolder;
import jf.gameserver.data.xml.holder.FakeItemHolder;
import jf.gameserver.database.DatabaseFactory;
import jf.gameserver.geodata.GeoEngine;
import jf.gameserver.listener.actor.OnDeathListener;
import jf.gameserver.listener.actor.player.OnLevelChangeListener;
import jf.gameserver.listener.actor.player.OnPlayerChatMessageReceive;
import jf.gameserver.listener.actor.player.OnTeleportListener;
import jf.gameserver.model.base.ClassId;
import jf.gameserver.model.base.Race;
import jf.gameserver.model.base.RestartType;
import jf.gameserver.model.base.TeamType;
import jf.gameserver.model.Creature;
import jf.gameserver.model.CommandChannel;
import jf.gameserver.model.entity.Reflection;
import jf.gameserver.model.Effect;
import jf.gameserver.model.EffectList;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.instances.DoorInstance;
import jf.gameserver.model.instances.MonsterInstance;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.model.instances.StaticObjectInstance;
import jf.gameserver.model.instances.TreasureChestInstance;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.items.Inventory;
import jf.gameserver.model.Party;
import jf.gameserver.model.Player;
import jf.gameserver.model.pledge.Clan;
import jf.gameserver.model.pledge.Clan.SinglePetition;
import jf.gameserver.model.pledge.UnitMember;
import jf.gameserver.model.Skill;
import jf.gameserver.model.Servitor;
import jf.gameserver.model.Territory;
import jf.gameserver.model.World;
import jf.gameserver.model.Zone;
import jf.gameserver.network.l2.components.ChatType;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.Revive;
import jf.gameserver.network.l2.c2s.Say2C;
import jf.gameserver.network.l2.s2c.PledgeShowInfoUpdate;
import jf.gameserver.instancemanager.ReflectionManager;
import jf.gameserver.skills.EffectType;
import jf.gameserver.skills.effects.EffectTemplate;
import jf.gameserver.scripts.PrivateStoreScript;
import jf.gameserver.scripts.VarPublic;
import jf.gameserver.tables.ClanTable;
import jf.gameserver.tables.FakePlayersTable;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.templates.ZoneTemplate;
import jf.gameserver.templates.fakeplayer.FakePlayerAITemplate;
import jf.gameserver.templates.fakeplayer.FarmZoneTemplate;
import jf.gameserver.templates.fakeplayer.TownZoneTemplate;
import jf.gameserver.templates.fakeplayer.actions.AbstractAction;
import jf.gameserver.templates.fakeplayer.actions.GoToTownActions;
import jf.gameserver.templates.fakeplayer.actions.OrdinaryActions;
import jf.gameserver.templates.fakeplayer.actions.ReviveAction;
import jf.gameserver.templates.fakeplayer.actions.TeleportToClosestTownAction;
import jf.gameserver.templates.fakeplayer.actions.UseCommunityAction;
import jf.gameserver.utils.FakePlayerUtils;
import jf.gameserver.utils.ItemFunctions;
import jf.gameserver.utils.Location;
import jf.gameserver.utils.PositionUtils;
import jf.gameserver.utils.TeleportUtils;
import jf.gameserver.utils.TradeHelper;

/**
 * @author Bonux
**/
// TODO: Добавить рендомный диапазон уровней для фарм зон.
public class FakeAI extends PlayerAI implements OnDeathListener, OnLevelChangeListener, OnTeleportListener, OnPlayerChatMessageReceive
{
	private class DistanceComparator implements Comparator<GameObject>
	{
		@Override
		public int compare(GameObject o1, GameObject o2)
		{
			Player player = getActor();
			if(player != null)
				return (int)(o1.getDistance(player) - o2.getDistance(player));
			return 0;
		}
	}

	private static final Logger _log = LoggerFactory.getLogger(FakeAI.class);

	private static final int MAX_ACTION_TRY_COUNT = 500;
	private static final int CHECK_INVENTORY_DELAY = 900000; // 15 分钟.
	private static final int SEARCH_PVP_PK_DELAY = 60000; // 1 分钟.
	private static final int ATTACK_WAIT_DELAY = 180000; // 3 分钟.
	private static final int SHOUT_CHAT_MIN_DELAY = 60000; // 1 分钟.
	private static final int SHOUT_CHAT_MAX_DELAY = 600000; // 10 分钟.

	private final FakePlayerAITemplate _aiTemplate;
	
    private static final Location[] _boxes = new Location[] 
	{ 
	    new Location(142696, 139704, -15264, 0), 
		new Location(142696, 145944, -15264, 0), 
		new Location(145784, 142824, -15264, 0), 
		new Location(145768, 139704, -15264, 0), 
		new Location(145768, 145944, -15264, 0), 
		new Location(141752, 142760, -15624, 0), 
		new Location(145720, 142008, -15880, 0), 
		new Location(145720, 143640, -15880, 0), 
		new Location(139592, 142824, -15264, 0) 
	};
	
    private static final int[] _supitemid = new int[]
    {
	   29032, 29033, 29034, 29035, 29036, 29037, 29038, 29083, 29084, 29085, 29086, 29087, 29088
	};	
	
	
	private final DistanceComparator _distanceComparator = new DistanceComparator();
	private final PrivateStoreScript privateStoreScript = new PrivateStoreScript();

	private ScheduledFuture<?> _actionTask;

	private final List<AbstractAction> _plannedActions = new ArrayList<AbstractAction>();
	private List<AbstractAction> _party_plannedActions = new ArrayList<AbstractAction>();
	private AbstractAction _lastPerformedAction = null;
	private int _lastActionTryCount = 0;

	private FarmZoneTemplate _currentFarmZone = null;

	private long _waitEndTime = 0L;
	private long _goToTownTime = -1L;
	private long _lastCheckInventoryTime = 0L;
	private long _lastSearchPvPPKTime = 0L;
	private long _lastSearchClanPKTime = 0L;	
	private long _lastAttackTime = 0L;
	private long _nextShoutChatTime = 0L;
	private long _paryt_lastCheckInventoryTime = 0L;

    private long _addClanTime = 0L;
    private long _StartPrivateStoreTime = 0L;
    private long _StopPrivateStoreTime = 0L;
    private long _lastSearchTVTTime = 0L;
    private long _lastSearchGVGTime = 0L;
    private boolean _attack_target = false;
    private Creature _GvG_attack;
    private long _lastSearchCtFTime = 0L;
    private Player _CtF_Attack;
    private Player _TvT_Attack;
    private boolean _isInTransformation;
    private boolean _isInElves;
    private Creature _townWarTarget;	
    private SiegeWarAI _siegeWar;
    private FakePCOlympidaAI fakePCOlympidaAI;
    private BattlefieldBehavior battlefieldBehavior;
    private FakePCFortressSiegeEventAI _fortressSiege;
    private double rnd;
    private boolean _fake_store_mode;
    private long _rndSellerTime;
    private long _lastCheckInventoryTime_O;	
    private FakePCManufacturer fakePCManufacturer = new FakePCManufacturer();
    private List<Integer> servitorSkills = new ArrayList<Integer>();
    private final List<Skill> debuff_skills = new ArrayList<Skill>();	
    private Future<?> _reviveTask;
    private ScheduledFuture<?> checkInventoryTask;	
	

	public FakeAI(Player player, FakePlayerAITemplate aiTemplate) throws IOException
	{
		super(player);
		_aiTemplate = aiTemplate;
	}

	@Override
	protected void onEvtSpawn()
	{
		super.onEvtSpawn();

		Player actor = getActor();

		actor.addListener(this);

        if (actor.entering && actor.getOnlineTime() == 0L) 
		{
            planActions(_aiTemplate.getOnCreateAction());
        }

		actor.setActive();

		startActionTask();

		FakePlayerUtils.checkAutoShots(this);
	}

	@Override
	public void onEvtDeSpawn()
	{
		getActor().removeListener(this);
		stopActionTask();
		super.onEvtDeSpawn();
	}

	@Override
	public boolean isFake()
	{
		return true;
	}

	public void startWait(int minDelay, int maxDelay)
	{
		_waitEndTime = System.currentTimeMillis() + Rnd.get(minDelay, maxDelay);
	}

	public void stopWait()
	{
		_waitEndTime = 0;
	}

	private boolean isWait()
	{
		return _waitEndTime > System.currentTimeMillis() || getIntention() == AI_INTENTION_PICK_UP;
	}
	
    private static Location getDoorLoc(DoorInstance door) 
	{
        Location loc;
        int doorId = door.getDoorId();
        if (doorId % 2 == 0) 
		{
            loc = new Location(door.getX() + 85, door.getY() - 30, door.getZ(), door.getHeading());
        } 
		else 
		{
            loc = new Location(door.getX() - 85, door.getY() - 30, door.getZ(), door.getHeading());
        }
        return loc;
    }	

	private void planActions(OrdinaryActions action)
	{
		if(action == null)
			return;

		List<AbstractAction> actions = makeActionsList(action.makeActionsList());
		if(actions.isEmpty())
			return;

		clearPlannedActions();

		_plannedActions.addAll(actions);
	}

	private List<AbstractAction> makeActionsList(List<AbstractAction> actions)
	{
		if(actions.isEmpty())
			return Collections.emptyList();

		List<AbstractAction> actionsList = new ArrayList<>();
		for(AbstractAction action : actions)
		{
			double chance = action.getChance();
			if(chance <= 0 || chance >= 100 || Rnd.chance(chance))
			{
				List<AbstractAction> tempList = action.makeActionsList();
				if(tempList == null)
					actionsList.add(action);
				else
					actionsList.addAll(makeActionsList(tempList));
			}
		}
		return actionsList;
	}

	private void clearPlannedActions()
	{
		_plannedActions.clear();
		_lastActionTryCount = 0;
	}

	private void clearCurrentFarmZone()
	{
		getActor().setTarget(null);
		_currentFarmZone = null;
		_goToTownTime = -1L;
	}
	
	
    public Creature getChar(Player activeChar) 
	{
        Creature nearest_target = null;
        int minDistance = Integer.MAX_VALUE;
        for (Creature cha : World.getAroundCharacters(activeChar, 5000, 200)) 
        {
            if (cha != null && !cha.isAlikeDead() && !cha.isServitor()) 
            {
                int distance = (int)activeChar.getDistance3D(cha);
                if (distance < minDistance) 
                {
                    minDistance = distance;
                    nearest_target = cha;
                }
            }
        }
        if (nearest_target != null && activeChar.getTarget() != nearest_target) 
        {
            return nearest_target;
        }
        return null;
    }	
	
	/** KANG1536
    public Creature getCharcd(Player activeChar) 
	{
        Creature nearest_target = null;
        for (Creature cha : World.getAroundCharacters(activeChar, 5000, 200)) 
		{
            if (cha != null && !cha.isAlikeDead() && (nearest_target == null || activeChar.getDistance3D(cha) == activeChar.getDistance3D(nearest_target))) 
			{
                nearest_target = cha;
            }
        }
        if (nearest_target != null && activeChar.getTarget() != nearest_target) 
		{
            return nearest_target;
        }
        return null;
    }		
    **/
 
	private void performNextAction() throws IOException
	{
		synchronized(this)
		{
			if(isWait())
			{
			    Player player1 = getActor();
			    Party party = player1.getParty();
			    Clan clan = player1.getClan();

			    if (party != null) {
			        stopWait();
			    }

 			    waitActions(player1);
			    waitCP(player1);
			    RandomSkillSelfWait(player1);
   
			    if (player1.isClanLeader()) 
				{
			        if (clan.getLevel() < 6) 
					{
			            setClanLevel(player1);
			        }

			        boolean isClanFull = clan.isFull();
			        clan.setRecrutating(!isClanFull);

			        int crestId = CrestCache.getInstance().getPledgeCrestId(clan.getClanId());
			        byte[] data1 = CrestCache.getInstance().getPledgeCrest(crestId);
			        if (data1 == null) 
					{
			            savePledgeCrest(clan);
 			        }

			        List<SinglePetition> petitions = clan.getPetitions();
			        if (!petitions.isEmpty()) 
					{
			            for (SinglePetition petition : petitions) 
						{
			                Player sender = World.getPlayer(petition.getSenderId());
			                if (!isClanFull && sender.getClan() == null && Rnd.chance(80)) 
							{
			                    clan.addMember(sender, 0);
			                }
			            }
			        }
			    }

			    if (clan == null && Player.getAllClanIds().size() < 15 && Rnd.chance(1)) 
				{
			        if (player1.getLevel() >= 20) 
					{
			            clanPledge(player1);
			        }
			    }

			    if (!player1.isClanLeader() && clan == null && player1.getLevel() >= 20 
			            && _addClanTime + 300000L < System.currentTimeMillis() && Rnd.chance(1)) 
				{
			        player1.addClanMemberFake(player1);
			        _addClanTime = System.currentTimeMillis();
			    }

			    if (player1.getLevel() >= 20 && player1.isInZone(Zone.ZoneType.peace_zone) 
			            && (!player1.is_olympiad() || player1.is_fortress() == -1) 
			            && player1.getOnlineTime() > 60L) 
			    {
 			       sellerStartOrStop(player1);
			    }
			}
            else
			{
		    	final Player player = getActor();
				GameObject target = null;
		    	boolean clanUp = false;
                Player partyLeader = null;	

                if (_siegeWar == null) 
				{
                    _siegeWar = new SiegeWarAI(player, _aiTemplate);
                    if (player.isOnline() && player.isClanLeader() && player.getClan() != null && player.getClan().getCastle() < 1 && player.is_siegeAttDef() == 0) 
					{
                        JoinSiegeWar.getInstance().join(player, true, true);
                    }
                }
				
                if (_siegeWar.siegeWar()) 
				{
                    return;
                }
				
                if (player.is_fortress() != -1) 
				{
                    if (_fortressSiege == null) 
					{
                        _fortressSiege = new FakePCFortressSiegeEventAI(player, _aiTemplate);
                    }
                    if (_fortressSiege.start()) 
					{
                        return;
                    }
                }
            	else if (_fortressSiege != null) 
	            {
                    _fortressSiege = null;
                }
				
                if (player.is_olympiad() && player.isInOlympiadMode()) 
				{
                    if (fakePCOlympidaAI == null) 
					{
                        fakePCOlympidaAI = new FakePCOlympidaAI(player, _aiTemplate);
                    }
                    fakePCOlympidaAI.startOlyEvent();
                    return;
                }
				
                if (channelEvent(player)) 
				{
                    return;
                }	

                if (!player.isInParty() && !player.get_isChannelType() && player.is_PVP_HELP() && player.isInZone(Zone.ZoneType.FARM_ZONE)) 
				{
                    Creature pvpTarget = (Creature) player.getTarget();
                    if (pvpTarget != null && !pvpTarget.isAlikeDead()) 
	            	{
                        final Location loc = pvpTarget.getLoc();
                        if (!player.isInRange(pvpTarget, 400L) && !player.isMoving) 
	            		{
                            player.moveToLocation(loc, 0, true);
                        }
                        attack(pvpTarget);
                    } 
		            else 
		            {
                        List<Creature> characters = player.getAroundCharacters(450, 250);
                        if (!characters.isEmpty()) 
			            {
                            for (Creature character : characters) 
			              	{
                                Player member = character.getPlayer();
                                if (member != null && member.getClan() == player.getClan() && member.get1v1Attack() == null) 
				            	{
                                    pvpTarget = (Creature) member.getTarget();
                                    if (pvpTarget != null && !pvpTarget.isAlikeDead() && pvpTarget.isPlayer()) 
					            	{
                                        attack(pvpTarget);
                                        return;
                                    }
                                }
                            }
                        }
                        player.set_PVP_HELP(false);
                        player.set_underAttack(false);
                        player.setTarget(null);
                    }
                    return;
                }
				
                if (!player.isInParty() && !player.isInZoneBattle() && !player.get_isChannelType() && player.isInZone(Zone.ZoneType.FARM_ZONE) && player.is_underAttack() && player.get1v1Attack() == null) 
				{
                    Creature t = (Creature)player.getTarget();
                    if (t instanceof Player) 
					{
                        Player attacker = t.getPlayer();
                        if (attacker != null && !attacker.isAlikeDead() && attacker.isVisible()) 
						{
                            if (attacker.getAI().getAttackTarget() == player || attacker.getAI().getCastTarget() == player || player.getTarget() == attacker) 
							{
                                if (player.isInSameClan(attacker)) 
								{
                                    player.setTarget(null);
                                    player.set_underAttack(false);
                                    player.set_PVP_HELP(false);
                                    return;
                                }
                                attack(attacker);
                            }
							
                            Clan clan = player.getClan();
                            if (clan != null) 
							{
                                List<Creature> aroundChars = player.getAroundCharacters(5000, 250);
								for (Creature chars : aroundChars) 
								{
                                    if (chars.isFakePlayer() && chars.getClan() != null && chars.getClan() == clan) 
									{
                                        Creature c_target = (Creature)chars.getTarget();
                                        if (c_target == null || c_target.isAlikeDead()) 
										{
                                            chars.getPlayer().set_PVP_HELP(true);
                                            chars.setTarget(attacker);
                                            return;
                                        }                                       
                                    }
                                }
                            }
                            return;
                        }
                        player.set_PVP_HELP(false);
                        player.set_underAttack(false);
                        player.setTarget(null);
                    }
                }

                if (player.getLevel() >= 20 && player.isInZone(Zone.ZoneType.peace_zone) && !player.is_olympiad() && player.getOnlineTime() > 60L) 
				{
                    sellerStartOrStop(player);
                    if (player.isInStoreMode()) 
					{
                        return;
                    }
                }

                if ((player.isInParty() || player.isInTvT() || player.isInGvG() || player.isInCtF() || player.get_Bb() || player.isInPvPEvent() || player.isInOlympiadMode() || player.isInLastHero() || player.is_fortress() != -1 || player.isInSiegeEvent()) && player.isInStoreMode()) 
				{
                    endStore(player);
                }
				
                if (!player.isInParty() && player.isInStoreMode()) 
				{
                    return;
                }

                if (player.isSitting()) 
				{
                    player.standUp();
                }	

                if (player.isInLastHero()) 
				{
                    Creature LHtarget = (Creature)player.getTarget();
                    if (LHtarget == null || LHtarget.isAlikeDead()) 
					{
                        if (!player.isMoving) 
						{
                            player.moveToLocation(player.getLocRnd(), 100, true);
                        }
                        LHtarget = getChar(player);
                    }
                    if (LHtarget != null) 
					{
                        CtrlAttackOfOlympaid(LHtarget);
                    }
                    return;
                }

                if (!player.isInTvT() && !player.isInGvG() && !player.isInCtF() && !player.isInTownWarEvent() && !player.isInSiegeEvent() && !player.isInLastHero() && player.get1v1Attack() != null) 
				{
                    attack(player.get1v1Attack());
                    return;
                }
                if (GvGEvent(player)) 
				{
                    return;
                }
                if (!player.isInParty() && player.getClan() != null && !player.isDead() && !player.isInTvT() && !player.isInGvG() && !player.isInCtF() && !player.isInZonePeace() && !player.isInZoneBattle() && !player.isClanLeader()) 
				{
                    Player _clanLeader = getClanLeader();
                    if (_clanLeader != null && _clanLeader.isVisible() && !_clanLeader.isInvisible()) 
					{
                        clanUp = true;
                    }
                }
                if (player.isInParty() && player.isFakePlayer() && !partyIsInRealPlayer(player)) 
				{
                    for (Player pm : player.getParty().getPartyMembers()) 
					{
                        if (pm != null) {
                            pm.leaveParty();
                        }
                    }
                }	

                if ((player.isInParty() && !player.getParty().isLeader(player)) || clanUp) 
				{
                    if (_isInTransformation) 
					{
                        removeTransformationEffect_Id(player);
                    }
                    if (player.isMounted()) 
					{
                        player.setMount(0, 0, 0);
                    }
                    if (player.getTransformation() != 0) 
					{
                        player.setTransformation(0);
                    }
                    if (Rnd.chance(1)) 
					{
                        FakePlayerUtils.writeToPartyChat(this);
                    }
					
	                if (player.getClassLevel() == 3)
	            	{
	            	    Skill skill = getAuraSkill(player); 
                        if (skill != null && player.getEffectList().getEffectsBySkill(skill) == null) 
						{
                            Cast(skill, player);
                        }
                    }
					
                    final Party playerParty = player.getParty();
                    if (playerParty != null) 
					{
                        partyLeader = playerParty.getPartyLeader();
                        target = partyLeader.getTarget();
                    }
                    if (player.getClan() != null && clanUp) 
					{
                        Player clanLeader = getClanLeader();
                        if (clanLeader != null) 
						{
                            GameObject targetObject = clanLeader.getTarget();
                            if (targetObject != null) 
							{
                                if (targetObject instanceof Player) 
								{
                                    Player target2 = (Player)targetObject;
                                    if (target2.isInParty() && target2.getParty().getPartyLeader().getClan() != player.getClan() || !target2.isInParty() && (target2.getClan() == null || target2.getClan() != player.getClan()) || target2.getClan() == player.getClan()) 
									{
                                        target = target2;
                                    }
                                }
                                else 
								{
                                    target = targetObject;
                                }
                            }
                        }
                    }
                    if (target instanceof StaticObjectInstance) 
					{
                        return;
                    }
					
                    Creature creatureTarget = (Creature)target;
                    if (!player.isInGvG() && ((partyLeader != null && target == null) || (creatureTarget != null && creatureTarget.isDead()))) 
					{
                        player.setFollowTarget(partyLeader);
                        player.setRunning();
                        player.getAI().setIntention(CtrlIntention.AI_INTENTION_FOLLOW, partyLeader, Integer.valueOf(Config.FOLLOW_RANGE));
                    }
                    if (player.isInGvG()) 
					{
                        final Player GvGLeader = player.getParty().getPartyLeader();
                        if (!GvGLeader.isFakePlayer()) 
						{
                            player.setFollowTarget(GvGLeader);
                            player.setRunning();
                            player.getAI().setIntention(CtrlIntention.AI_INTENTION_FOLLOW, GvGLeader, Integer.valueOf(Config.FOLLOW_RANGE));
                        }
                    }
                    if (player.isInParty() && !player.isInGvG()) 
					{
                        if (player.isDead()) 
						{
                            resurrection(player);
                            return;
                        }
                        if (partyLeader != null && partyLeader.isDead()) 
						{
                            resurrection(partyLeader);
                        }
                    }
                    if (target != null) 
					{
                        if (player.isDead()) 
						{
                            player.setTarget(null);
                            _isInElves = false;
                            return;
                        }
                        if (player.getCurrentHp() < player.getMaxHp() / 2) 
						{
                            FakePlayerUtils.writeHelpChat(this);
                        }
                        if (player.isMageClass() || !player.isMageClass()) 
						{
                            if ((player.getAI().getAttackTarget() != creatureTarget && player.getAI().getCastTarget() != creatureTarget) || getIntention() != CtrlIntention.AI_INTENTION_ATTACK) 
							{
                                attack(creatureTarget);
                                return;
                            }
                            player.getAI().setIntention(CtrlIntention.AI_INTENTION_ATTACK, target, null);
                            player.getAI().setIntention(CtrlIntention.AI_INTENTION_FOLLOW, partyLeader, Integer.valueOf(Config.FOLLOW_RANGE * 10));
                        }
                    }
                    else if (Rnd.chance(10)) 
					{
                        if (partyLeader != null && !player.isMoving) 
						{
                            player.moveToLocation(partyLeader.getLocRnd(), 100, true);
                        }
                        if (getClanLeader() != null) 
						{
                            Location location = getClanLeader().getLocRnd();
                            if (location != null && !player.isMoving) {
                                player.moveToLocation(location, 100, true);
                            }
                        }
                    }
                    AutomaticHeal(player, null);
                    waitActions(player);
                    RandomSkillSelfWait(player);
                    fakeAutoBBsBuff(player);					
				//kang1536 add								
 					
                }				
                else 
				{
                    if (_lastCheckInventoryTime_O + Rnd.get(600000L, 1200000L) < System.currentTimeMillis()) 
					{
                        FakePlayerUtils.checkInventory(this);
                        buffPlayer(player);
                        servitorEffects();
                        _lastCheckInventoryTime_O = System.currentTimeMillis();
                    }

                    if (!player.isAlikeDead() && !player.isInTvT() && !player.isInCtF()) 
					{
                        ItemInstance dropItem = null;
                        if (!Config.AUTO_LOOT) 
		             	{
                            List<GameObject> aroundObjects = World.getAroundObjects(player, 2000, 1000);
                            for (GameObject object : aroundObjects) 
				            {
                                if (object instanceof ItemInstance) 
					            {
                                    ItemInstance item = (ItemInstance) object;
                                    if (item.getItemId() == 8190 || item.getItemId() == 8689 || player.getDistance(item) > 10000.0 || !GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), item.getX(), item.getY(), item.getZ(), player.getGeoIndex()) || !ItemFunctions.checkIfCanPickup(player, item)) 
						            {
                                        continue;
                                    }
                                    if (dropItem == null || player.getDistance(item) < player.getDistance(dropItem)) 
						            {
                                        dropItem = item;
                                    }
                                }
                            }
                        }
                        if (playerNextAttack(player, dropItem != null ? 1 : 0)) 
			            {
                            return;
                        }
                        if ((_plannedActions.isEmpty() && getIntention() == CtrlIntention.AI_INTENTION_ACTIVE || Rnd.chance(5)) && dropItem != null && !player.isMoving && !player.isMovementDisabled()) 
			            {
                            dropItem.onAction(player, false);
                            startWait(500, dropItem != null ? 3000 : 1000);
                        }
                    }
                    if (TvTEvent(player)) 
					{
                        return;
                    }
                    if (CtfEvent(player)) 
					{
                        return;
                    }
                    if (clanWarEvent(player)) 
					{
                        return;
                    }
                    if (RndPvPPkEvent(player)) 
					{
                        return;
                    }					
				
                    if (partyLeader != null) 
		            {
                        if (player.getDistance(partyLeader) >= 5000) 
			            {
                            if (!player.isMoving) 
				            {
                                teleportTo(partyLeader, player, partyLeader.getLocRnd(), partyLeader.getReflectionId());
                            }
                        } 
			            else 
			            {
                            if (!player.isMoving) 
				            {
                                player.moveToLocation(partyLeader.getLocRnd(), 100, true);
                            }
                        }
                    }
					
                    if (!player.isAlikeDead() && player.getZone(Zone.ZoneType.battle_zone) != null && Objects.equals(player.getZone(Zone.ZoneType.battle_zone).getName(), "[dion_monster_pvp]")) 
					{
                        Creature pvp_target2 = (Creature)player.getTarget();
                        if (!player.isAlikeDead() && (pvp_target2 == null || pvp_target2.isAlikeDead())) 
						{
                            final List<Creature> characters2 = player.getAroundCharacters(1000, 250);
                            for (final Creature character2 : characters2) 
							{
                                if (character2.isInZoneBattle() && !character2.isAlikeDead()) {
                                    if (player.getServitor() != null && player.getServitor().getPlayer() == player) 
									{
                                        continue;
                                    }
                                    FakePlayerUtils.writePKCChat(this);
                                    pvp_target2 = character2;
                                    break;
                                }
                            }
                        }
                        if (pvp_target2 != null && !pvp_target2.isAlikeDead()) 
						{
                            CtrlAttackOfOlympaid(pvp_target2);
                            if (pvp_target2.isAlikeDead()) 
							{
                                FakePlayerUtils.writeVictoryChat(this);
                            }
                            return;
                        }
                    }
                    if (!_plannedActions.isEmpty()) 
					{
                        servitorEffects();
                        final AbstractAction action = _plannedActions.get(0);
                        _lastActionTryCount++;
                        if (_lastActionTryCount <= 500) 
						{
                            if (!action.checkCondition(this, false)) 
							{
                                return;
                            }
                            if (!action.performAction(this)) 
							{
                                return;
                            }
                        }
                        else 
						{
                            _lastActionTryCount = 0;
                        }
                        _plannedActions.remove(action);
                    }
                    else if (player.isDead()) 
					{
                        _isInElves = false;
                        clearPlannedActions();
                        clearCurrentFarmZone();
                        _plannedActions.add(new ReviveAction());
                        _isInElves = false;
                        if (!player.isInZone(Zone.ZoneType.SIEGE)) 
						{
                            addTransformationEffect(player, 20, 5);
                            addElvesEffect(player, 20);
                        }
                    }
                    else if (_currentFarmZone != null && !player.isInTvT() && !player.isInGvG() && !player.isInCtF() && !player.isInZone(Zone.ZoneType.SIEGE)) 
					{
                        farm();
                    }
                    else 
					{
                        if (player.isInTvT() || player.isInGvG() || player.isInCtF() || player.isInZone(Zone.ZoneType.SIEGE) || player.getParty() != null) 
						{
                            return;
                        }
						
                        Location closestTownLoc = TeleportUtils.getRestartLocation(player, RestartType.TO_VILLAGE);
                        TownZoneTemplate townZone = null;
                        for (TownZoneTemplate t2 : FakePlayersHolder.getInstance().getTownZones()) 
						{
                            Territory territory = t2.getZoneTemplates().getTerritory();
                            if (territory.isInside(closestTownLoc.x, closestTownLoc.y, closestTownLoc.z)) 
							{
                                townZone = t2;
                                break;
                            }
                        }
                        if (townZone != null) 
						{
                            final Territory territory2 = townZone.getZoneTemplates().getTerritory();
                            if (territory2.isInside(player.getX(), player.getY(), player.getZ())) 
							{
                                planActions(townZone.getActions());
                                if (!player.isInZone(Zone.ZoneType.SIEGE)) 
								{
                                    addTransformationEffect(player, 20, 5);
                                    addElvesEffect(player, 20);
                                }
                                return;
                            }
                        }
						
                        FarmZoneTemplate farmZone = null;
						List<FarmZoneTemplate> farmZones = _aiTemplate.getFarmZones();
                        for (FarmZoneTemplate f : farmZones) 
						{
                            Territory territory3 = f.getZoneTemplates().getTerritory();
                            if (territory3.isInside(player.getX(), player.getY(), player.getZ())) 
							{
                                farmZone = f;
                                break;
                            }
                        }
                        if (farmZone != null) 
						{
                            if (farmZone.checkCondition(player)) 
							{
                                _currentFarmZone = farmZone;
                                if (_isInTransformation) 
								{
                                    removeTransformationEffect_Id(player);
                                }
                                performFarm();
                                return;
                            }
                            if (player.getLevel() >= farmZone.getMaxLevel()) 
							{
                                final OrdinaryActions actions = farmZone.getOnObtainMaxLevelAction();
                                if (actions != null) 
								{
                                    planActions(actions);
                                }
                            }
                            else 
							{
                                _plannedActions.add(new TeleportToClosestTownAction(100.0));
                                if (!player.isInZone(Zone.ZoneType.SIEGE)) 
								{
                                    addTransformationEffect(player, 20, 5);
                                    addElvesEffect(player, 20);
                                }
                            }
                        }
                        else if (townZone == null) 
						{
                            List<FarmZoneTemplate> availableFarmZones = new ArrayList<>();
                            for (FarmZoneTemplate f2 : farmZones) 
							{
                                if (f2.checkCondition(player)) 
								{
                                    availableFarmZones.add(f2);
                                }
                            }
                            farmZone = Rnd.get(availableFarmZones);
                            if (farmZone != null) 
							{
                                _currentFarmZone = farmZone;
                                if (_isInTransformation) 
						     	{
                                    removeTransformationEffect_Id(player);
                                }
                                if (player.isMounted()) 
							    {
                                    player.setMount(0, 0, 0);
                                }
                                if (player.getTransformation() != 0) 
							    {
                                    player.setTransformation(0);
                                }
                                performFarm();
                                return;
							}
                        }
                        else 
						{
                            _plannedActions.add(new TeleportToClosestTownAction(100.0));
                            if (!player.isInZone(Zone.ZoneType.SIEGE)) 
							{
                                addTransformationEffect(player, 20, 5);
                                addElvesEffect(player, 20);
                            }
                        }
                    }
                    if (Rnd.get(1, 1000) == 9 && _nextShoutChatTime < System.currentTimeMillis()) 
					{
                        FakePlayerUtils.writeToShoutChat(this);
                        _nextShoutChatTime = System.currentTimeMillis() + Rnd.get(60000, 600000);
                    }
                }
			}
        }
	}

    public boolean performFarm() 
    {
        Player player = getActor();

        if (_currentFarmZone == null) 
    	{
            for (FarmZoneTemplate f : _aiTemplate.getFarmZones()) 
	      	{
                if (!f.checkCondition(player)) 
	     		{
                    continue;
                }
                Territory territory = f.getZoneTemplates().getTerritory();
                if (territory.isInside(player.getX(), player.getY(), player.getZ())) 
		    	{
                    _currentFarmZone = f;
                    _lastAttackTime = System.currentTimeMillis();
                    clearPlannedActions();
                    return true;
                }
            }

            for (FarmZoneTemplate f : _aiTemplate.getFarmZones()) 
		    {
               if (f.checkCondition(player)) 
		    	{
                    _currentFarmZone = f;
                    _lastAttackTime = System.currentTimeMillis();
                    clearPlannedActions();
                    return true;
                }
            }
		
            deleteFake(player);
            //_log.warn("Cannot find farm zone from player RACE[" + player.getRace() + "], TYPE[" + player.getClassId().getType() + "], CLASS[" + player.getClassId() + "], LEVEL[" + player.getLevel() + "]!");
             return false;
        }

        clearPlannedActions();
        return true;
    }    

	private void farm()
	{
		if(isWait())
			return;

		Player player = getActor();

		if(player.isMoving || player.isMovementDisabled())
			return;

		if(!_currentFarmZone.checkCondition(player))
		{
			if(player.getLevel() >= _currentFarmZone.getMaxLevel() && !player.isInParty())
			{
				OrdinaryActions actions = _currentFarmZone.getOnObtainMaxLevelAction();
				if(actions != null)
					planActions(actions);
			}
			clearCurrentFarmZone();
			return;
		}

		GoToTownActions goToTownActions = _currentFarmZone.getGoToTownActions();
		if(goToTownActions != null)
		{
			if(_goToTownTime == -1L)
			{
				_goToTownTime = System.currentTimeMillis() + (Rnd.get(goToTownActions.getMinFarmTime(), goToTownActions.getMaxFarmTime()) * 1000L);
			}
			else if(_goToTownTime < System.currentTimeMillis())
			{
				planActions(goToTownActions);
				clearCurrentFarmZone();
				return;
			}
		}

        ZoneTemplate zoneTemplate = _currentFarmZone.getZoneTemplates();
        Reflection reflection = player.getReflection();
        String zoneName = zoneTemplate.getName();
        Zone zone = reflection.getZone(zoneName);
        if (zone == null) 
		{
            zone = new Zone(zoneTemplate);
            zone.setReflection(reflection);
            zone.setActive(true);
            reflection.addZone(zone);
        }
		
        List<NpcInstance> npcs = getNpcsForAttack(zone.getInsideNpcs());
        if (!npcs.isEmpty()) 
	    {
            npcs.sort(_distanceComparator);
            for (NpcInstance npc : npcs) 
		    {
                if (prepareAttack(npc)) 
		    	{
                    return;
                }
            }
        } 

		List<NpcInstance> arroundNpcs = getNpcsForAttack(player.getAroundNpc(2000, 1000));
        if (!arroundNpcs.isEmpty()) 
    	{
            arroundNpcs.sort(_distanceComparator);
            for (NpcInstance npc : arroundNpcs) 
	    	{
                if (prepareAttack(npc)) 
		     	{
                    return;
                }
            }
        }

		NpcInstance npc = npcs.isEmpty() ? null : npcs.get(0);
        Territory territory = zoneTemplate.getTerritory();

        long currentTime = System.currentTimeMillis();
		if((_lastAttackTime + ATTACK_WAIT_DELAY) < currentTime)
		{
			_lastAttackTime = currentTime;

			Location loc = (npc != null) ? npc.getLoc() : territory.getRandomLoc(player.getGeoIndex());
			player.teleToLocation(loc, 0, 0);
			return;
		}

        if (npc != null || !territory.isInside(player.getX(), player.getY(), player.getZ())) 
		{
            Location loc = (npc != null) ? npc.getLoc() : territory.getRandomLoc(player.getGeoIndex());
            if (player.getDistance3D(loc) > 5000.0 && player.moveToLocation(Location.findAroundPosition(loc, 0, player.getGeoIndex()), 0, true, 50)) 
			{
                Location restartLoc = null;
                if (restartLoc == null) 
		    	{
                    restartLoc = Rnd.get(zoneTemplate.getRestartPoints());
                    if (!territory.isInside(restartLoc.x, restartLoc.y, restartLoc.z) && PositionUtils.calculateDistance(restartLoc.x, restartLoc.y, loc.x, loc.y) > 5000.0) 
				    {
                        restartLoc = null;
                    }
                }			
                if (restartLoc == null) 
			    {
                   restartLoc = loc;
                }
				
                if (player.isInRange(restartLoc, 50)) 
			    {
                   restartLoc = loc;
                }				
                else
			    {
                    if (player.getDistance3D(restartLoc) > 5000.0 || !player.moveToLocation(Location.findAroundPosition(restartLoc, 50, 150, player.getGeoIndex()), 0, true, 50)) 
			     	{
                        player.teleToLocation(restartLoc, 0, 0);
                    }
                   return;
                }
            }
 			else
				return;
        }

		Location loc = Location.coordsRandomize(player.getLoc(), 100, 300);
		if(territory.isInside(loc.x, loc.y, loc.z) && player.moveToLocation(Location.findAroundPosition(loc, 0, player.getGeoIndex()), 0, true, 50))
		{
			startWait(1000, 10000);
		}
	}

	private List<NpcInstance> getNpcsForAttack(List<NpcInstance> avaialbleNpcs)
	{
		Player player = getActor();
        IntSet farmMonsters = _currentFarmZone.getFarmMonsters();
		List<NpcInstance> npcs = new ArrayList<>();
		
		for(NpcInstance n : avaialbleNpcs)
		{
            if (n.isAlikeDead() || n.isInvul() || !n.isVisible() || n.isInvisible()) 
	    	{
                continue;
            }

			if(player.getParty() == null && _currentFarmZone.isIgnoredMonster(n.getNpcId()))
			{
				continue;
            }
			
            if (!farmMonsters.isEmpty() && !farmMonsters.contains(n.getNpcId())) 
	     	{
                 continue;
            }

            if (farmMonsters.isEmpty() && Math.abs(player.getLevel() - n.getLevel()) > 10) 
		    {
                continue;
            }

            if (!n.isMonster() || n.isRaid() || n instanceof TreasureChestInstance || n.isServitor()) 
	    	{
                continue;
            }
			
            if (n.isMinion() && n instanceof MonsterInstance) 
			{
                MonsterInstance master = ((MonsterInstance)n).getLeader();
                if (master != null && (master.isBoss() || master.isRaid())) 
		     	{
                    continue;
                }
            }
            npcs.add(n);
        }
        return npcs;
	}

	protected boolean prepareAttack(Creature target)
	{
		Player player = getActor();

		if(player.getDistance(target) <= 10000 && GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), target.getX(), target.getY(), target.getZ(), player.getGeoIndex()))
		{
			if(Rnd.chance(80))
			{
				int distanceToTarget = (int)player.getDistance(target);
				for(Creature neighbor : target.getAroundCharacters(distanceToTarget, 250))
				{
					if(neighbor.isFakePlayer())
					{
						if(neighbor.getTarget() != target && neighbor.getAI().getAttackTarget() != target && neighbor.getAI().getCastTarget() != target)
					    {
                            return false;
                        }							
					}
				}
			}

			if(Rnd.chance(20))
			{
				player.setCurrentHp(player.getMaxHp(), true, true);
				player.setCurrentMp(player.getMaxMp());
			}

			if(Rnd.chance(10))
			{
                int minDistance = player.getClassId().isOfRace(Race.ORC) || !player.isMageClass() ? 80 : 160;
                int maxDistance = player.getClassId().isOfRace(Race.ORC) || !player.isMageClass() ? 180 : 360;
                player.moveToLocation(Location.findAroundPosition(target, minDistance, maxDistance), 0, true);
                player.setTarget(target);
                return true;
			}

			_lastAttackTime = System.currentTimeMillis();

			player.setTarget(target);
			return true;
		}
		return false;
	}
	
    public void clanPledge(Player player) 
	{
        if (player.getClan() == null) 
		{
            final List<String> clanName = FakePlayersTable.clanData();
            final String name = Rnd.get(clanName);
            final Clan clan = ClanTable.getInstance().createClan(player, name);
            if (clan != null) 
			{
                player.sendPacket(clan.listAll());
                player.sendPacket(new PledgeShowInfoUpdate(clan), Msg.CLAN_HAS_BEEN_CREATED);
                player.updatePledgeClass();
                player.sendUserInfo(true);
                player.store(false);
            }
        }
    }
    
    public void setClanLevel(final Player player) 
	{
        final int level = 6;
        final Clan clan = player.getClan();
        final int oldLevel = clan.getLevel();
        clan.setLevel(level);
        clan.updateClanInDB();
        clan.onLevelChange(oldLevel, clan.getLevel());
        savePledgeCrest(clan);
    }

    public void savePledgeCrest(Clan clan) 
	{
		int imageId = ImagesCache.getInstance().getImageId(Rnd.get(1, 81) + ".bmp");
		byte[] _data = ImagesCache.getInstance().getImage(imageId);
		int crestId = 0;

		if(_data != null)
			crestId = CrestCache.getInstance().savePledgeCrest(clan.getClanId(), _data);
		else if(clan.hasCrest())
			CrestCache.getInstance().removePledgeCrest(clan.getClanId());

		clan.setCrestId(crestId);
		clan.broadcastClanStatus(false, true, false);		
    }		

	public void attack(Creature target)
	{
		Player player = getActor();
        if (player.isOutOfControl() || target.isPeaceNpc()) 
		{
            return;
        }
		
        if (player.isSitting()) 
		{
            player.standUp();
        }		
 		
        if (player.isMounted()) 
		{
            player.setMount(0, 0, 0);
        }
		
        if (player.getTransformation() != 0) 
		{
            player.setTransformation(0);
        }

        if (player.isWeaponEquipBlocked() && Rnd.chance(5)) 
		{
            FakePlayerUtils.weaponIsequipped(this);
        }		
		
        if (target.isMonster() && !target.isDead() && !player.isInPvPEvent()) 
	    {
            RandomSkillSelfFt(player, target);
        }
		
        if (target.isAlikeDead()) 
		{
            if (!player.getClassId().isOfRace(Race.DWARF)) 
			{
                player.setTarget(null);
				return;
            }
			
            if (target.isMonster() && player.getLevel() >= 10 && target instanceof MonsterInstance && ((MonsterInstance)target).isSPOIL_ACTIVATED()) 
			{
                for (Skill skill_sweep : player.getAllSkills()) 
				{
                    if (skill_sweep.getSkillType() == Skill.SkillType.SWEEP) 
					{
                        Cast(skill_sweep, target, true, false);
                    }
                }
                player.setTarget(null);
                return;
            }
        }		
		
        for (int id : _supitemid) 
		{
            final ItemInstance item = player.getInventory().getItemByItemId(id); 
			if (item != null && Rnd.chance(50))
			{
				player.useSupItem(item); 
			}
        }		
		
        if (Rnd.chance(80) && tryRunOff(target)) 
	    {
            return;
        }
		
        if (!GeoEngine.canSeeTarget(player, target, false) && !player.isMoving) 
		{
            if (!player.moveToLocation(Location.findAroundPosition(target, 50, 150), 0, true, 50)) 
			{
                player.setTarget(null);
				return;
            }
        }
        else 
		{
            AutomaticHeal(player, target);
			
			Skill randomSkill = getRandomSkill(player, target);
            if (!player.siegeAttackble(player, randomSkill, target, target.isInZone(Zone.ZoneType.SIEGE))) 
			{
                return;
            }
			
            if (player.isInGvG() && player.isfakemember(target.getPlayer())) 
			{              
                if (randomSkill != null && randomSkill.getSkillType() == Skill.SkillType.BUFF) 
				{
                    Cast(randomSkill, player);
                }
            }
			
            if (player.isInParty() && (player.isMageClass() || isArcher(player)) && (target.isRaid() || target.isBoss()) && player.isInRange(target.getLoc(), 200L) && !player.isMoving) 
			{
                player.moveToLocation(target.getLocRandom(-400, 400), 0, true);
                return;
            }	

			Servitor servitor = player.getServitor();
            if (servitor != null) 
			{
                Player tp = target.getPlayer();
                if ((tp != null && !player.isInSameParty(tp)) || target.isMonster() || target.isSiegeGuard() || target.isDoor()) 
				{
                    servitorUseSkill(target);
                }
            }
			
            if (ElementalMaster(player)) 
			{
                if (servitor == null) 
				{
                    Skill eskill = ElementalSkills(player);
                    if (eskill != null) 
					{
                        if (player.is_siegeAttDef() == -1 && (eskill.getId() == 13 || eskill.getId() == 299) || eskill.getId() == 831) 
						{
                            return;
                        }				
                        Cast(eskill, player);
                        try 
					    {
                            Thread.sleep(4000L);
                            servitorEffects();
                        }
                        catch (InterruptedException e) 
						{
                            e.printStackTrace();
                        }
                    }
                }
				else                
				{
                    if (servitor.getCurrentHp() < servitor.getMaxHp() / 3.0) 
					{
                        int id = 1127;
                        int lvl = SkillTable.getInstance().getBaseLevel(id);
                        Skill HPskill = SkillTable.getInstance().getInfo(id, lvl);
                        Cast(HPskill, servitor, true, false);
                    }
                    if (target.isMonster()) 
					{
                        servitorUseSkill(target);
                    }
                    else 
					{
                        Player tp2 = target.getPlayer();
                        if (tp2 != null && player.isAutoAttackable(tp2)) 
					    {
                            servitorUseSkill(target);
                        }
                    }
                }
            }
		
            if (isPriest(player)) 
			{
                if (isPartyOver(player)) 
				{
                    Skill ultimateDefenseSkill = getUltimateDefenseSkill(player);
                    if (ultimateDefenseSkill != null) 
					{
                        Cast(ultimateDefenseSkill, player);
                    }
                }
                if (isFakeCpOver(player)) 
				{
                    Skill cpSkill = getCPSkill(player);
                    if (cpSkill != null) 
					{
                        Cast(cpSkill, player);
                        return;
                    }
                }
                if (isFakeLifeOver(player)) 
				{
                    Skill lifeHealSkill = getLifeHealSkill(player);
                    if (lifeHealSkill != null) 
					{
                        Cast(lifeHealSkill, player);
                        return;
                    }
                }
                if (servitorIsOver()) 
				{
                    Skill servitorLifeHealSkill = getLifeHealSkill(player);
                    if (servitorLifeHealSkill != null) 
				    {    
                        Cast(servitorLifeHealSkill, player);
                        return;
                    }
               }
               if (isFakeManaDepleted(player)) 
			   {
                    Skill manaHealSkill = getManaHealSkill(player);
                    if (manaHealSkill != null) 
					{
                        Cast(manaHealSkill, player);
                    }
                }
                if (target.isRaid() || target.isBoss()) 
				{
                    return;
                }				
            }
            if (isFakeKnight(player)) 
			{
                if (PriestIsOver()) 
			    {
                    final Skill skill_18 = skillExist(18);
					final Skill skill_19 = skillExist(368);
                    if (skill_18 != null) 
				    {
                        Cast(skill_18, target, false, false);
                    }
                    if (skill_19 != null) 
				    {
                        Cast(skill_19, target, false, false);
                    }					
                }
                if (player.getCurrentHp() < player.getMaxHp() - (player.getMaxHp() - (double)(player.getMaxHp() / 3))) 
				{
                    Skill ultimateDefenseSkill = getUltimateDefenseSkill(player);
                    if (ultimateDefenseSkill != null) 
				    {
                        Cast(ultimateDefenseSkill, player);
                    }
                }
					
                Skill provocationSkill = getProvocationSkill(player);
                if (provocationSkill != null) 
			    {
                    Cast(provocationSkill, target, false, false);
                }
				
                Skill impactShieldSkill = getImpactShieldSkill(player);
                if (impactShieldSkill != null) 
			    {
                    Cast(impactShieldSkill, target, false, false);
                }
            }
				
            if (randomSkill != null) 
	    	{
                if (player.isInParty() && player.getParty().getMemberCount() > 2 && player.isMageClass() && target.isMonster() && target.getCurrentHp() == target.getMaxHp()) 
	    	   	{
                    return;
                }
                if (randomSkill.getSkillType() == Skill.SkillType.BUFF || randomSkill.getSkillType() == Skill.SkillType.EFFECT || isChargeTypeSkill(randomSkill)) 
		    	{
                    Cast(randomSkill, player);
                } 
		    	else 
		    	{
                    if (randomSkill.getSkillType() == Skill.SkillType.DEBUFF && player.get1v1Attack() == null && (target.isPlayer() || target.isFakePlayer())) 
			    	{
                        Player targetPlayer = target.getPlayer();
                        if (targetPlayer.getAlliance() == player.getAlliance() || targetPlayer.getTeam() == player.getTeam()) 
			    		{
                           return;
                        }
                        Party targetParty = targetPlayer.getParty();
                        Party playerParty = player.getParty();
                        if (targetParty != null && playerParty != null && (targetParty.getCommandChannel() == playerParty.getCommandChannel() || targetPlayer.getParty() == player.getParty())) 
			    		{
                            return;
                        }
                    }
                    if (!target.isPeaceNpc() && (player.isAutoAttackable(target) || target.isDoor() || target.isSiegeGuard() || target.isInZone(Zone.ZoneType.SIEGE))) 
			    	{
                        Cast(randomSkill, target, true, false);
                    }
                }
            }
			
            if (!target.isPeaceNpc() && (player.getClassId().isOfRace(Race.ORC) || !player.isMageClass()) && (player.isAutoAttackable(target) || target.isDoor() || target.isSiegeGuard() || target.isInZone(Zone.ZoneType.SIEGE))) 
			{
                int chance = player.is_olympiad() ? 10 : 50;
                if (Rnd.chance(chance) && !target.isDoor() && !player.isMageClass() && player.isInRange(target, 80L) && !player.isMoving) 
		    	{
                    player.abortAttack(true, false);
                    player.moveToLocation(target.getLocRandom(-80, 80), 0, true);
                }
                Attack(target, true, false);
            }
        }
	}

	protected boolean tryRunOff(Creature target)
	{
		if(target.isAlikeDead() || target.isDoor())
			return false;

		Player player = getActor();
		if(!player.getClassId().isOfRace(Race.ORC) && player.isMageClass())
		{
			if(player.getDistance(target) <= 200 && !player.isMoving)
			{
				int posX = player.getX();
				int posY = player.getY();
				int posZ = player.getZ();

				int old_posX = posX;
				int old_posY = posY;
				int old_posZ = posZ;

				int signx = posX < target.getX() ? -1 : 1;
				int signy = posY < target.getY() ? -1 : 1;

				int range = Math.max((int) (player.getPhysicalAttackRange() * 0.9), 200);

				posX += signx * range;
				posY += signy * range;
				posZ = GeoEngine.getHeight(posX, posY, posZ, player.getGeoIndex());

				if(GeoEngine.canMoveToCoord(old_posX, old_posY, old_posZ, posX, posY, posZ, player.getGeoIndex()))
				{
					player.abortAttack(true, false);
					if(player.moveToLocation(Location.findAroundPosition(posX, posY, posZ, 0, 0, player.getGeoIndex()), 0, true))
						return true;
				}
			}
		}
		return false;
	}
	
    protected void CtrlAttackOfOlympaid(final Creature target) 
	{
        final Player player = getActor();
        if (player.isOutOfControl()) 
		{
            return;
        }
		
        if (player.isWeaponEquipBlocked() && Rnd.chance(5)) 
		{
            FakePlayerUtils.weaponIsequipped(this);
        }
		
        if (player.isMounted()) 
		{
            player.setMount(0, 0, 0);
        }
		
        if (player.getTransformation() != 0) 
		{
            player.setTransformation(0);
        }
		
        if (ElementalMaster(player)) 
		{
            final Servitor servitor = player.getServitor();
            if (servitor == null) 
			{
                final Skill eskill = ElementalSkills(player);
                if (eskill != null) 
				{
					int skillId = eskill.getId();
                    if (player.is_siegeAttDef() == -1 && (skillId == 13 || skillId == 299)) 
					{
                        return;
                    }
                    if (skillId == 831) 
					{
                        return;
                    }
                    Cast(eskill, player);
                    try 
					{
                        Thread.sleep(4000L);
                        servitorEffects();
                    }
                    catch (InterruptedException e) 
					{
                        e.printStackTrace();
						Thread.currentThread().interrupt();
                    }
                }
            }
            else 
			{
                servitorAttack(target);
            }
        }
		
        final Skill skill = getRandomSkill(player, target);
		
        if (skill != null && isValidSkillType(skill)) 
	    {
            Cast(skill, target, true, false);
        }

        if (player.getClassId().isOfRace(Race.ORC) || !player.isMageClass()) 
	    {
            if (Rnd.chance(20) && player.isInRange(target, 80L) && !player.isMoving) 
	        {
                player.abortAttack(true, false);
                player.moveToLocation(target.getLocRandom(-80, 80), 0, true);
                return;
            }
            Attack(target, true, false);
        }
    }

    private boolean isValidSkillType(Skill skill) 
    {
        Skill.SkillType skillType = skill.getSkillType();
        return skillType != Skill.SkillType.BUFF && skillType != Skill.SkillType.SPOIL && skillType != Skill.SkillType.SWEEP;
    }    	
	
    private void CtrlAttack(final Creature target) 
	{
        final Player player = getActor();
        if (player.isOutOfControl()) 
		{
            return;
        }
        if (player.isWeaponEquipBlocked() && Rnd.chance(5)) 
		{
            FakePlayerUtils.weaponIsequipped(this);
        }
        if (player.isMounted()) 
		{
            player.setMount(0, 0, 0);
        }
        if (player.getTransformation() != 0) 
		{
            player.setTransformation(0);
        }
        if (!GeoEngine.canSeeTarget(player, target, false) && !player.isMoving) 
		{
            if (!player.moveToLocation(Location.findAroundPosition(target, 50, 150), 0, true, 50)) 
			{
                player.setTarget(null);
            }
            return;
        }
        if (player.getServitor() != null) 
		{
            servitorUseSkill(target);
        }		
        final Skill skill = getRandomSkill(player, target);
        if (skill != null && skill.getSkillType() != Skill.SkillType.BUFF && Rnd.chance(30)) 
		{
            Cast(skill, target, true, false);
        }
        if (player.getClassId().isOfRace(Race.ORC) || !player.isMageClass()) 
		{
            int chance = 50;
            if (player.is_olympiad()) 
			{
                chance = 20;
            }
            if (Rnd.chance(chance) && !target.isDoor() && !player.isMageClass() && player.isInRange(target, 80L) && !player.isMoving) 
			{
                player.abortAttack(true, false);
                player.moveToLocation(target.getLocRandom(-80, 80), 0, true);
                return;
            }
            Attack(target, true, false);
        }
    }	
	
    private Skill getLifeHealSkill(Player player) 
	{
        final List<Skill> skillsLow = new ArrayList<Skill>();
        final List<Skill> skillsHigh = new ArrayList<Skill>();
        final Collection<Skill> AllSkills = player.getAllSkills();
        for (Skill skillNext : AllSkills) 
		{
            switch (skillNext.getId()) 
			{
                case 1011:
                case 1015:
                case 1027:
                case 1216:
                case 1229:
                case 1256: 
				{
                    skillsLow.add(skillNext);
                    continue;
                }
                case 1217:
                case 1218:
                case 1219:
                case 1258:
                case 1335:
                case 1401:
                case 1402:
                case 1505:
                case 1506:
                case 1553: 
				{
                    skillsHigh.add(skillNext);
                    continue;
                }
            }
        }
        return ((player.getLevel() >= 40) ? Rnd.get(skillsHigh) : (Rnd.get(skillsLow)));
    }
	
    private List<Skill> getBuffSkill(Player player) 
	{
        final Collection<Skill> allSkills = player.getAllSkills();
        final List<Skill> buffs = new ArrayList<Skill>();
        for (Skill skill : allSkills) 
		{
            if (skill != null && skill.getSkillType() == Skill.SkillType.BUFF) 
			{
                buffs.add(skill);
            }
        }
        return buffs;
    }

    public Skill skillExist(int skillId) 
	{
        final Iterable<Skill> skills = getActor().getAllSkills();
        for (final Skill skill : skills) 
		{
            if (skill != null && skill.getId() == skillId) 
			{
                return skill;
            }
        }
        return null;
    }	

    private Skill getSpoilSkill(Player player) 
	{
        final Collection<Skill> AllSkills = player.getAllSkills();
        Skill skillValue = null;
        for (Skill skillNext : AllSkills)  
		{
            switch (skillNext.getId()) 
			{
                case 42:
                case 444: 
				{
                    skillValue = skillNext;
                    continue;
                }
            }
        }
        return skillValue;
    }
	
    public Skill getAuraSkill(Player player) 
	{
        ClassId nclassId = player.getClassId();
        Skill skill = null;
        if (nclassId.isWinSummoner())
		{
            skill = SkillTable.getInstance().getInfo(1937, 1);
            player.addSkill(skill);
		}
		else if (nclassId.isAeoreHealer())
		{
            skill = SkillTable.getInstance().getInfo(1939, 1);
            player.addSkill(skill);
		}
		else if (nclassId.isSigelKnight())
		{
            skill = SkillTable.getInstance().getInfo(1927, 1);
            player.addSkill(skill);
		}
		else if (nclassId.isTyrrWarrior())
		{
            skill = SkillTable.getInstance().getInfo(1929, 1);
            player.addSkill(skill);
		}
		else if (nclassId.isOthellRogue())
		{
            skill = SkillTable.getInstance().getInfo(1931, 1);
            player.addSkill(skill);
		}
		else if (nclassId.isYulArcher())
		{
            skill = SkillTable.getInstance().getInfo(1933, 1);
            player.addSkill(skill);
		}
		else if (nclassId.isFeohWizard())
		{
            skill = SkillTable.getInstance().getInfo(1935, 1);
            player.addSkill(skill);
		}	
        player.updateStats();
        return skill;
    }			
  
    private Skill getManaHealSkill(Player player) 
	{
        final Collection<Skill> AllSkills = player.getAllSkills();
        for (Skill skill : AllSkills) 
		{
            if (skill.getId() == 1013) 
			{
                return skill;
            }
        }
        return null;
    }
	
    private Skill getImpactShieldSkill(Player player) 
	{
        final Collection<Skill> AllSkills = player.getAllSkills();
        for (Skill skill : AllSkills) 
		{
            if (skill.getId() == 92) 
			{
                return skill;
            }
        }
        return null;
    }	

    private Skill getUltimateDefenseSkill(Player player) 
	{
        final Iterator<Skill> AllSkills = player.getAllSkills().iterator();
        Skill skillNext = null;
        Skill skillValue = null;
        final List<Skill> skills = new ArrayList<Skill>();
        while (AllSkills.hasNext()) 
		{
            skillNext = AllSkills.next();
            switch (skillNext.getId()) 
			{
                case 110: 
				{
                    skillValue = skillNext;
                    continue;
                }
                case 1427: 
                case 1418: 
				{
                    skills.add(skillNext);
                    continue;
                }
            }
        }
         return player.isMageClass() ? (skills.isEmpty() ? null : (Rnd.get(skills))) : skillValue;
    }

  
    private Skill getProvocationSkill(Player player) 
	{
        final Collection<Skill> allSkill = player.getAllSkills();
        Skill skill_18 = null;
        Skill skill_19 = null;
        Skill skill_20 = null;
        Skill skill_21 = null;
        for (final Skill skill : allSkill) 
		{
            if (skill_18 != null && skill_19 != null && skill_20 != null && skill_21 != null) 
			{
                break;
            }
            switch (skill.getId()) 
			{
                case 18: 
				{
                    skill_18 = skill;
                    continue;
                }
                case 28: 
				{
                    skill_19 = skill;
                    continue;
                }
                case 985: 
				{
                    skill_20 = skill;
                    continue;
                }
                case 368: 
				{
                    skill_21 = skill;
                    continue;
                }
            }
        }
        final List<NpcInstance> NPCs = player.getAroundNpc(200, 10);
        if (NPCs.size() > 1) 
		{
            if (skill_21 != null) 
			{
                return skill_21;
            }
            if (skill_18 != null) 
			{
                return skill_18;
            }
        }
        else 
		{
            if (skill_20 != null) 
			{
                return skill_20;
            }
            if (skill_19 != null) 
			{
                return skill_19;
            }
        }
        return null;
    }
  	
	private Skill getRandomSkillSelf()
	{
		List<Skill> skills = new ArrayList<Skill>();
		loop: for(Skill skill : getActor().getAllSkills())
		{
			if(!skill.isActive() && !skill.isToggle())
				continue;

			if(skill.hasEffect(EffectType.Transformation))
				continue;

			if(getActor().isSkillDisabled(skill))
				continue;

			if(skill.getSkillType() == Skill.SkillType.BUFF)
			{
				for(Effect e : getActor().getEffectList().getAllEffects())
				{
					if(checkEffect(e, skill))
						continue loop;
				}

				switch(skill.getTargetType())
				{
                    case TARGET_ONE:
                    case TARGET_SELF:
                    case TARGET_CLAN:
                    case TARGET_PARTY: 
						skills.add(skill);
						break;
				}
			}
		}
		return skills.isEmpty() ? null : skills.get(Rnd.get(skills.size()));
	}
	
    public void waitCP(final Player player) 
	{
        if (isPriest(player)) 
		{
            for (final Creature targetCharacter : player.getAroundCharacters(1000, 250)) 
			{
                if (targetCharacter.isPlayer()) 
				{
                    final Player tc = targetCharacter.getPlayer();
                    if (!isTeammate(player, tc)) 
					{
                        continue;
                    }
					
                    if (tc.getCurrentCp() < tc.getMaxCp()) 
					{
                        final Skill skillCp = getCPSkill(player);
                        if (skillCp != null) 
						{
                            Cast(skillCp, player, false, false);
                            return;
                        }
                    }
					
                    if (tc.getCurrentHp() >= tc.getMaxHp() - tc.getMaxHp() / 10.0) 
					{
                        continue;
                    }
					
                    final Skill skillLh = getLifeHealSkill(player);
                    if (skillLh != null) 
					{
                        Cast(skillLh, player);
                        return;
                    }
                    continue;
                }
            }
        }
    }
	
	
    private boolean isTeammate(Player player, Player target) 
	{
        return target.getClan() != null && player.getClan() != null && player.isClanMember(player, target);
    }	
	
    private boolean KnightIsOver() 
	{
        final Player player = getActor();
        final Party party = player.getParty();
        if (party != null) 
		{
            for (final Player member : party.getPartyMembers()) 
			{
                if (member != null && isFakeKnight(member) && member.getCurrentHp() <= member.getMaxHp() * 0.3) 
				{
                    return true;
                }
            }
        }
        return false;
    }
    
    private boolean servitorIsOver() 
	{
        final Player player = getActor();
        if (player.is_siegeAttDef() != 0 && Rnd.chance(95)) 
		{
            return false;
        }		
        final Party party = player.getParty();
        if (party != null) 
		{
            for (final Player member : party.getPartyMembers()) 
			{
                if (member != null && member.getServitor() != null && member.getServitor().getCurrentHp() <= member.getServitor().getMaxHp() * 0.5) 
				{
                    return true;
                }
            }
        }
        return false;
    }
    
    private boolean PriestIsOver() 
	{
        final Player player = getActor();
        final Party party = player.getParty();
        if (party != null) 
		{
            for (final Player member : party.getPartyMembers()) 
			{
                if (member != null && isPriest(member) && member.getCurrentHp() <= member.getMaxHp() * 0.5) 
				{
                    return true;
                }
            }
        }
        return false;
    }

    protected boolean KamaelAssault(Creature target, Skill skill) 
	{
        if (!isKamael() || target.isAlikeDead() || target.isDoor()) 
		{
            return false;
        }
        int id = skill.getId();
        if (id == 484 || id == 493 || id == 494 || id == 793) 
		{
            Player player = getActor();
            if (player.isInRange(target, 80L)) 
			{
                int posX = player.getX();
                int posY = player.getY();
                int posZ = player.getZ();
                int signx = posX < target.getX() ? -1 : 1;
                int signy = posY < target.getY() ? -1 : 1;
                int posX2 = posX + (signx * 400);
                int posY2 = posY + (signy * 400);
                int posZ2 = GeoEngine.getHeight(posX2, posY2, posZ, player.getGeoIndex());
                if (GeoEngine.canMoveToCoord(posX, posY, posZ, posX2, posY2, posZ2, player.getGeoIndex())) 
				{
                    player.abortAttack(true, false);
                    if (!player.isMoving) 
					{
                        player.moveToLocation(Location.findAroundPosition(posX2, posY2, posZ2, 0, 0, player.getGeoIndex()), 0, true);
                    }
                }
                return true;
            }
        }
        return false;
    }	
	
    protected Skill ElementalSkills(final Player player) 
	{
        final Collection<Skill> skills = player.getAllSkills();
        final List<Skill> results = new ArrayList<Skill>();
        for (Skill skill : skills) 
		{
            if (skill.getSkillType() == Skill.SkillType.SUMMON) 
			{
                results.add(skill);
            }
        }
        return Rnd.get(results);
    }	

    private Skill getCPSkill(final Player player) 
	{
        final Iterator<Skill> AllSkills = player.getAllSkills().iterator();
        Skill result = null;
        while (AllSkills.hasNext()) 
		{
            final Skill skillNext = AllSkills.next();
            if (skillNext.getId() == 1305) 
			{
                result = skillNext;
            }
            if (skillNext.getId() == 1306) 
			{
                result = skillNext;
            }
            if (skillNext.getId() == 1416) 
			{
                result = skillNext;
                break;
            }
        }
        return result;
    }	

	/**
	 * Возвращает true если эффект для скилла уже есть и заново накладывать не надо
	 */
	private boolean checkEffect(Effect ef, Skill skill)
	{
		if(ef == null)
			return false;

		if(ef.getPeriod() <= 0)
			return true;

		EffectTemplate[] effectTemplates = skill.getEffectTemplates();
		if(effectTemplates.length == 0)
			return false;

		EffectTemplate effectTemplate = effectTemplates[0];
		if(!EffectList.checkStackType(ef.getTemplate(), effectTemplate)) // такого скилла нет
			return false;
		if(ef.getStackOrder() < effectTemplate._stackOrder) // старый слабее
			return false;
		if(ef.getTimeLeft() > 10) // старый не слабее и еще не кончается - ждем
			return true;
		if(ef.getNext() != null) // старый не слабее но уже кончается - проверить рекурсией что там зашедулено
			return checkEffect(ef.getNext(), skill);
		return false;
	}
	
    private boolean isKamael() 
	{
        Player player = getActor();
        return player.getClassId().getId() == 127 || player.getClassId().getId() == 131;
    }	

	protected Skill getRandomSkill(Player player, Creature target)
	{
		final List<Skill> weakSkills = new ArrayList<Skill>();
		List<Skill> skills = new ArrayList<Skill>();
		for(Skill skill : player.getAllSkills())
		{
			if(!skill.isActive())
				continue;	

			if(player.isSkillDisabled(skill))
				continue;

			if(!skill.checkCondition(player, target, false, false, true))
				continue;

            if (player.getLevel() >= 20) 
			{
                if (skill.getId() == 1183 || skill.getId() == 1184) 
				{
                    continue;
                }
                if (skill.getId() == 1177) 
				{
                    continue;
                }
            }

			double chance = 0;

			switch(skill.getSkillType())
			{
                case MDAM:
                case DRAIN: 
				{
                    chance = (player.isMageClass() ? Config.FAKE_PLAYER_MYSTIC : Config.FAKE_PLAYER_NON_MYSTIC);
                    break;
                }
                case SWEEP:
                case SPOIL: 
				{
                    chance = Config.FAKE_PLAYER_DWARF_SPOIL;
                    if (target.getPlayer() != null) 
					{
                        chance = 0.0;
                        break;
                    }
                    break;
                }
                case PDAM:
                case STUN:
                case LETHAL_SHOT: 
				{
                    chance = Config.FAKE_PLAYER_PHYSICAL;
                    break;
                }
                case BUFF: 
				{
                    chance = Config.FAKE_PLAYER_BUFF;
                    break;
                }
                case MANAHEAL: 
				{
                    chance = Config.FAKE_PLAYER_MP;
                    break;
                }
                case DEBUFF:
                case BLEED:
                case PARALYZE:
                case ROOT:
                case STEAL_BUFF:
                case DOT:
                case AIEFFECTS:
                case CPDAM:
                case DELETE_HATE:
                case MDOT:
                case DECOY:
                case AGGRESSION:
                case CHARGE:
                case POISON:
                case SLEEP:
                case CHARGE_SOUL:
                case DESTROY_SUMMON:
                case SHIFT_AGGRESSION:
                case DISCORD:
                case MANADAM:
                case MUTE:
                case SUMMON: 
				{
                    chance = Config.FAKE_PLAYER_DEBUFF;
                    if (isPriest(player) && player.is_siegeAttDef() > 0) 
					{
                        chance *= 30.0;
                        break;
                    }
                    break;
                }
            }
            switch (skill.getTargetType()) 
			{
                case TARGET_AURA:
                case TARGET_AREA:
                case TARGET_MULTIFACE:
                case TARGET_MULTIFACE_AURA: 
				{
                    chance /= 10.0;
                    break;
                }
            }
            if (!Rnd.chance(chance)) 
			{
                continue;
            }			
			
            if (skill.getSkillType() == Skill.SkillType.BUFF) 
			{
                switch (skill.getTargetType()) 
				{
                    case TARGET_CLAN:
                    case TARGET_PARTY: 
					{
                        weakSkills.add(skill);
                        continue;
                    }
                }
            }
			
			if(skill.getMagicLevel() < (player.getLevel() - 10))
				weakSkills.add(skill);
			else
				skills.add(skill);
		}

		if(skills.isEmpty())
			skills = weakSkills;

		return Rnd.get(skills);
	}
	
	protected Skill getRandomSkillOly(Player player, Creature target)
	{
		final List<Skill> weakSkills = new ArrayList<Skill>();
		List<Skill> skills = new ArrayList<Skill>();
		for(Skill skill : player.getAllSkills())
		{
			if(!skill.isActive())
				continue;	

			if(player.isSkillDisabled(skill))
				continue;

			if(!skill.checkCondition(player, target, false, false, true))
				continue;

            if (player.getLevel() >= 20) 
			{
                if (skill.getId() == 1183 || skill.getId() == 1184) 
				{
                    continue;
                }
                if (skill.getId() == 1177) 
				{
                    continue;
                }
            }

			double chance = 0;

			switch(skill.getSkillType())
			{
                case DEBUFF:
                case BLEED:
                case PARALYZE:
                case ROOT:
                case STEAL_BUFF:
                case DOT:
                case AIEFFECTS:
                case CPDAM:
                case DELETE_HATE:
                case MDOT:
                case DECOY:
                case AGGRESSION:
                case CHARGE:
                case POISON:
                case SLEEP:
                case CHARGE_SOUL:
                case DESTROY_SUMMON:
                case SHIFT_AGGRESSION:
                case DISCORD:
                case MANADAM:
                case SUMMON: 
				case MUTE:
					chance = 5.;
					break;
				case DRAIN:
					chance = (5. + ((100. - getActor().getCurrentCpPercents()) / 5.)) / (player.isMageClass() ? 1. : 3.);
					break;
				case MDAM:
					chance = !player.getClassId().isOfRace(Race.ORC) && player.isMageClass() ? 100 : 5;
					break;
				case PDAM:
				case STUN:
				case LETHAL_SHOT:
					chance = 15.;
					break;
                case SWEEP:
                case SPOIL:
                    chance = 50;
                    if (target.getPlayer() != null) 
					{
                        chance = 0.0;
                        break;
                    }					
                    break;	
                case BUFF:
                    chance = 5;
                    break;         
                case MANAHEAL:
                    chance = 5;
                    break;					
			}

			switch(skill.getTargetType())
			{
				case TARGET_AURA:
				case TARGET_AREA:
				case TARGET_MULTIFACE:
				case TARGET_MULTIFACE_AURA:
					chance /= 10.;
					break;
			}
            if (!Rnd.chance(chance)) 
			{
                continue;
            }			
			
            if (skill.getSkillType() == Skill.SkillType.BUFF) 
			{
                switch (skill.getTargetType()) 
				{
                    case TARGET_CLAN:
                    case TARGET_PARTY: 
					{
                        weakSkills.add(skill);
                        continue;
                    }
                }
            }
			
			if(skill.getMagicLevel() < (player.getLevel() - 10))
				weakSkills.add(skill);
			else
				skills.add(skill);
		}

		if(skills.isEmpty())
			skills = weakSkills;

		return Rnd.get(skills);
	}	

	@Override
	protected void onEvtAttacked(Creature attacker, int damage)
	{
        synchronized (this) 
		{
            if (damage > 0) 
			{
                final Player player = this.getActor();
                if (attacker.isNpc() && Rnd.chance(25)) 
				{
                    player.setCurrentHp(player.getCurrentHp() + player.getMaxHp() / 5, true, true);
                    player.setCurrentMp(player.getCurrentMp() + player.getMaxMp() / 5);
                }
                double chance = 25.0;
                final GameObject target = player.getTarget();
                if (target != null) 
				{
                    if (target == attacker) 
					{
                        return;
                    }
                    if (!(target instanceof Creature)) 
					{
                        return;
                    }
                    final Creature creatureTarget = (Creature)target;
                    if (creatureTarget.getAI().getAttackTarget() != player && creatureTarget.getAI().getCastTarget() != player) 
					{
                        chance = 80.0;
                    }
                    else 
					{
                        chance = 5.0;
                    }
                }
                if (attacker.isPlayable()) 
				{
                    chance = 30.0;
                }
                if (attacker.getLevel() - player.getLevel() >= 10) 
				{
                    chance /= 5.0;
                }
                if (Rnd.chance(chance)) 
				{
                    player.setTarget(attacker);
                    stopWait();
                }
            }
        }
	}

	@Override
	public void onDeath(Creature actor, Creature killer)
	{
        synchronized (this) 
		{
            startWait(10000, 15000);
            clearPlannedActions();
            clearCurrentFarmZone();
            _plannedActions.add(new ReviveAction());
        }
        if (ElementalMaster(getActor()) && !actor.isInTvT()) 
		{
            final Servitor servitor = getActor().getServitor();
            if (servitor != null) 
			{
                servitor.doDie(servitor);
            }
        }
        getActor().set_underAttack(false);
        getActor().set_PVP_HELP(false);
	}
	
    public List<Integer> getSkillIdsByTemplateId(final int templateId) 
	{
        final List<Integer> skillIds = new ArrayList<Integer>();
        Connection con = null;
        PreparedStatement statement = null;
        ResultSet rset = null;
        try 
		{
            con = DatabaseFactory.getInstance().getConnection();
            final String sql = "SELECT skillId FROM pets_skills WHERE templateId = ?";
            statement = con.prepareStatement(sql);
            statement.setInt(1, templateId);
            rset = statement.executeQuery();
            while (rset.next()) 
			{
                final int skillId = rset.getInt("skillId");
                skillIds.add(skillId);
            }
        }
        catch (final Exception e) 
		{
            _log.error("Error while retrieving skill IDs for pet template ID " + templateId, (Throwable)e);
        }
        finally 
		{
            DbUtils.closeQuietly(con, statement, rset);
        }
        return skillIds;
    }	
	
    private void servitorUseSkill(Creature target) 
	{
        final Player activeChar = getActor();
        final Servitor servitor = activeChar.getServitor();
        final Party party = activeChar.getParty();
        final Player curr_target = target.getPlayer();
        Party target_party = null;
        if (curr_target != null) 
		{
            target_party = curr_target.getParty();
        }
        if (target_party != null && party != null) 
		{
            final CommandChannel nearest_channel = target_party.getCommandChannel();
            final CommandChannel activeChar_channel = party.getCommandChannel();
            if (nearest_channel != null && activeChar_channel != null && nearest_channel == activeChar_channel) 
			{
                servitor.setTarget(null);
                servitor.abortAttack(true, false);
                servitor.abortCast(true, false);
                servitor.getAI().setIntention(CtrlIntention.AI_INTENTION_FOLLOW, activeChar, Config.FOLLOW_RANGE);
                return;
            }
        }
        if (party != null && !activeChar.get_isChannelType() && party.getPartyLeader().getTarget() == null) 
		{
            target = null;
            servitor.abortAttack(true, false);
            servitor.abortCast(true, false);
            servitor.getAI().setIntention(CtrlIntention.AI_INTENTION_FOLLOW, activeChar, Config.FOLLOW_RANGE);
        }
        if (servitor.getCurrentMp() < servitor.getMaxMp() / 2.0) 
		{
            servitor.setCurrentMp(servitor.getMaxMp());
        }
        if (!Config.DISALLOW_PET_ACTIONS_IF_MASTER_DEAD || !activeChar.isDead()) 
		{
            if (servitorSkills.isEmpty()) 
			{
                servitorSkills = getSkillIdsByTemplateId(servitor.getNpcId());
            }
            if (!servitorSkills.isEmpty()) 
			{
                final int skill_id = (int)Rnd.get(servitorSkills);
                final int skill_level = SkillTable.getInstance().getBaseLevel(skill_id);
                final Skill skill = SkillTable.getInstance().getInfo(skill_id, skill_level);
                if (skill != null) 
				{
                    if (skill.getSkillType() == Skill.SkillType.BUFF && Rnd.chance(10)) 
					{
                        if (!servitor.isMoving) 
						{
                            servitor.moveToLocation(activeChar.getLocRandom(-100, 100), 0, true);
                        }
                        servitor.getAI().Cast(skill, activeChar, false, false);
                    }
                    else if (target != null && !target.isAlikeDead()) 
					{
                        if (!servitor.isMoving) 
						{
                            servitor.moveToLocation(target.getLocRandom(-100, 100), 0, true);
                        }
                        servitor.getAI().Cast(skill, target, false, false);
                    }
                }
            }
            if (target != null && !target.isAlikeDead()) 
			{
                if (!servitor.isMoving) 
				{
                    servitor.moveToLocation(target.getLoc(), 100, true);
                }
                servitor.getAI().Attack(target, false, false);
            }
        }
    }

    protected void servitorAttack(Creature target) 
	{
        final Player activeChar = getActor();
        final Servitor servitor = activeChar.getServitor();
        if (!Config.DISALLOW_PET_ACTIONS_IF_MASTER_DEAD || !activeChar.isDead()) 
		{
            final List<Integer> skills = getSkillIdsByTemplateId(servitor.getNpcId());
            if (!skills.isEmpty()) 
			{
                final int skill_id = (int)Rnd.get(skills);
                final int skill_level = SkillTable.getInstance().getBaseLevel(skill_id);
                final Skill skill = SkillTable.getInstance().getInfo(skill_id, skill_level);
                if (skill != null) 
				{
                    if (skill.getSkillType() == Skill.SkillType.BUFF) 
					{
                        if (Rnd.chance(10)) {
                            if (!servitor.isMoving) 
							{
                                servitor.moveToLocation(activeChar.getLoc(), 100, true);
                            }
                            servitor.getAI().Cast(skill, activeChar, true, false);
                        }
                    }
                    else if (target != null && !target.isAlikeDead()) 
					{
                        if (target.getPlayer() == activeChar) 
						{
                            return;
                        }
                        if (!servitor.isMoving) 
						{
                            servitor.moveToLocation(target.getLoc(), 100, true);
                        }
                        servitor.getAI().Cast(skill, target, false, false);
                    }
                }
            }
            if (target != null && !target.isAlikeDead()) 
			{
                if (!servitor.isMoving) 
				{
                    servitor.moveToLocation(target.getLoc(), 100, true);
                }
                if (target.getPlayer() == activeChar) 
				{
                    return;
                }
                servitor.getAI().Attack(target, false, false);
            }
        }
    }

    protected void servitorUseSkill1(Player activeChar, Creature target) 
	{
        final Servitor servitor = activeChar.getServitor();
        if (servitor.getCurrentMp() < servitor.getMaxMp() / 2.0) 
		{
            servitor.setCurrentMp(servitor.getMaxMp());
        }
        if (!Config.DISALLOW_PET_ACTIONS_IF_MASTER_DEAD || !activeChar.isDead()) 
		{
            final List<Integer> skills_id = getSkillIdsByTemplateId(servitor.getNpcId());
            if (!skills_id.isEmpty()) 
			{
                final int skill_id = (int)Rnd.get(skills_id);
                final int skill_level = SkillTable.getInstance().getBaseLevel(skill_id);
                final Skill skill = SkillTable.getInstance().getInfo(skill_id, skill_level);
                if (skill != null) 
				{
                    if (skill.getSkillType() == Skill.SkillType.BUFF && Rnd.chance(10)) 
					{
                        servitor.getAI().Cast(skill, servitor, false, false);
                    }
                    else if (target != null && !target.isAlikeDead()) 
					{
                        servitor.setTarget(target);
                        servitor.getAI().Cast(skill, target, false, false);
                    }
                }
            }
            if (target != null && !target.isAlikeDead()) 
			{
                servitor.setTarget(target);
                servitor.getAI().Attack(target, false, false);
            }
        }
    }	
	
    private boolean isFakeCpOver(Player player) 
	{
        if (player.is_siegeAttDef() != 0 && Rnd.chance(95)) 
		{
            return false;
        }
		
        final Party party = player.getParty();
        if (party != null) 
		{
            for (Player member : party.getPartyMembers()) 
			{
                if (member != null && !member.isDead() && member.isInRange(player, 2000L) && member.getCurrentCp() < member.getMaxCp() * 0.8 && player.isInRange(member, 2000L)) 
				{
                    return true;
                }
            }
        }
        if (player.getClan() != null && !player.is_olympiad()) 
		{
            for (Creature targetCharacter : getActor().getAroundCharacters(1000, 250)) 
			{
                if (targetCharacter.isPlayer()) 
				{
                    final Player tc = targetCharacter.getPlayer();
                    if (tc.getClan() != null && player.getClan() == tc.getClan() && !tc.isDead() && tc.getCurrentCp() < tc.getMaxCp() * 0.8 && player.isInRange(tc, 2000L)) 
					{
                        return true;
                    }
                    continue;
                }
            }
        }
        return false;
    }
	
    protected void fakeAutoBBsBuff(final Player player) 
	{
        if (_paryt_lastCheckInventoryTime + Config.FAKE_PLAYER_UPDATE_FREQUENCY < System.currentTimeMillis()) 
		{
            FakePlayerUtils.checkInventory(this);
            buffPlayer(player);
        }
    }	 
	
    public boolean isChargeTypeSkill(Skill skill) 
	{
        switch (skill.getId()) 
		{
            case 8:
            case 50:
            case 502:
            case 918:
            case 919:
            case 953:
            case 6813:
            case 6814: 
			{
                return true;
            }
            default: 
			{
                return false;
            }
        }
    }	

    private void RandomSkillSelfWait(Player player) 
	{
        if (Rnd.chance(1)) 
		{
            final List<Skill> buffs = getBuffSkill(player);
            if (!buffs.isEmpty()) 
			{
                final Skill skill = buffs.get(Rnd.get(buffs.size()));
                if (skill != null && shouldCastSkill(skill.getId())) 
				{
                    Cast(skill, player);
                }
            }
        }
    }
    
    private boolean shouldCastSkill(int skillId) 
	{
        switch (skillId) 
		{
            case 110:
            case 454:
            case 455:
            case 456:
            case 457:
            case 458:
            case 459:
            case 460:
            case 760:
            case 1418:
            case 1419:
            case 1420:
            case 1421:
            case 1422:
            case 1423:
            case 1424:
            case 1425:
            case 1426:
            case 1427:
            case 1540: 
			{
                return false;
            }
            default: 
			{
                return true;
            }
        }
    }
	
    private void RandomBuffSkill(final Player player) 
	{
        final List<Skill> buffs = this.getBuffSkill(player);
        if (buffs.isEmpty()) 
		{
            return;
        }
        final Skill skill = buffs.get(Rnd.get(buffs.size()));
        if (skill != null) 
		{
            switch (skill.getId()) 
			{
                case 110:
                case 454:
                case 455:
                case 456:
                case 457:
                case 458:
                case 459:
                case 460:
                case 760:
                case 1418:
                case 1419:
                case 1420:
                case 1421:
                case 1422:
                case 1423:
                case 1424:
                case 1425:
                case 1426:
                case 1427:
                case 1540: 
				{
                    break;
                }
                default: 
				{
                    Cast(skill, player);
                    break;
                }
            }
        }
    }	

    private void RandomSkillSelfFt(Player player, Creature target) 
    {
        if (Rnd.chance(5)) 
		{
            Skill skill = getRandomSkillSelf();
            if (skill != null) 
			{
                switch (skill.getId()) 
			    {
                    case 110:
                    case 1418:
                    case 1427:
                    case 1540:
					{
                        break;
                    }
                    default: 
					{
                        Cast(skill, player);
                        break;
                    }
                } 
            } 
        } 
    }
		
    private void AutomaticHeal(Player player, GameObject target) 
	{
        if (player.get1v1Attack() != null) 
		{
            return;
        }
        if (!player.isInParty() && target != null && target.isMonster() && player.isInZone(Zone.ZoneType.FARM_ZONE) && player.getCurrentHp() < player.getMaxHp() * 0.9) 
		{
            player.setCurrentHp(player.getMaxHp(), true, true);
        }
        if (player.getCurrentMp() < player.getMaxMp() * 0.5 && Config.FAKE_PLAYER_AUTO_MP) 
		{
            player.setCurrentMp(player.getMaxMp());
        }
        if (player.getCurrentHp() < player.getMaxHp() * 0.8 && Config.FAKE_PLAYER_AUTO_HP) 
		{
            player.setCurrentHp(player.getMaxHp(), true, true);
        }
        if (player.getCurrentCp() < player.getMaxCp() * 0.8 && Config.FAKE_PLAYER_AUTO_HP) 
		{
            player.setCurrentCp(player.getMaxCp());
        }
    }
	
    private void AutomaticHealHP_MP(Player player) 
	{
        if (player.getCurrentMp() < player.getMaxMp() / 2) 
		{
            player.setCurrentMp(player.getMaxMp());
        }
        if (player.getCurrentHp() < player.getMaxHp() / 2) 
		{
            player.setCurrentHp(player.getMaxHp(), true, true);
        }
        if (player.getCurrentCp() < player.getMaxCp() / 2) 
		{
            player.setCurrentCp(player.getMaxCp());
        }
    }	
 
    private void AutomaticHealHP(Player player) 
	{
        if (player.getCurrentHp() < player.getMaxHp()) 
		{
            player.setCurrentHp(player.getMaxHp(), true, true);
        }
    }

    private boolean isFakeLifeOver(Player player) 
	{
        if (player.is_siegeAttDef() != 0 && Rnd.chance(95)) 
		{
            return false;
        }
        final Party party = player.getParty();
        if (party != null) 
		{
            for (final Player member : party.getPartyMembers()) 
			{
                if (member != null && !member.isDead() && member.isInRange(player, 2000L) && member.getCurrentHp() < member.getMaxHp() * 0.8 && player.isInRange(member, 2000L)) 
				{
                    return true;
                }
            }
        }
        if (player.getClan() != null && !player.is_olympiad()) 
		{
            for (final Creature targetCharacter : getActor().getAroundCharacters(1000, 250)) 
			{
                if (targetCharacter.isPlayer()) 
				{
                    final Player tc = targetCharacter.getPlayer();
                    if (tc.getClan() != null && player.getClan() == tc.getClan() && !tc.isDead() && tc.getCurrentHp() < tc.getMaxHp() * 0.8 && player.isInRange(tc, 2000L)) 
					{
                        return true;
                    }
                    continue;
                }
            }
        }
        return false;
    }
	
    private boolean isPartyOver(Player player) 
	{
        final Party party = player.getParty();
        int i = 0;
        if (party != null) 
		{
            for (final Player member : party.getPartyMembers()) 
			{
                if (member != null && !member.isDead() && member.isInRange(player, 2000L) && member.getCurrentHp() < member.getMaxHp() * 0.5 && i++ > 3) 
				{
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isFakeManaDepleted(Player player) 
	{
        Party party = player.getParty();
        if (party != null) 
		{
            for (Player member : party.getPartyMembers()) 
			{
                if (member != null && member.getCurrentMp() < (member.getMaxMp() / 2)) 
				{
                    return true;
                }
            } 
        }   
        return false;
    }	
	
    private int isPartyMemberCount() 
	{
        int i = 0;
        final Player player = getActor();
        final Party party = player.getParty();
        if (party != null) 
		{
            for (final Player member : party.getPartyMembers()) 
			{
                if (member != null) 
				{
                    i++;
                }
            }
        }
        return i;
    }

	@Override
	public void onLevelChange(Player player, int oldLvl, int newLvl)
	{
		synchronized(this)
		{
			if(player.isFakePlayer())
			{
				FakePlayerUtils.setProf(player);
                FakePlayerUtils.checkInventory(this);
                debuff_skills.clear();				
			}
		}
	}
	
    private void fakeSeller(final Player player) 
	{
        if (!Config.FakeDwarfPrivateStore && !player.isInStoreMode() && !_fake_store_mode && Rnd.get(1, 100) < 75) 
		{
            if (player.getClassId().isOfRace(Race.DWARF)) 
			{
                fakePCManufacturer.startManufacturing(player);   
            }
            else 
			{
                privateStoreScript.startSeller(player);
            }
			
            _fake_store_mode = true;
            if (player.isInStoreMode()) 
			{
                player.offline();
                player.startKickTask(Rnd.get(1200000, 1800000));
            }
        }
    }
    
    public void endStore(final Player player) 
	{
        if (player.getPrivateStoreType() == Player.STORE_PRIVATE_SELL) 
		{
            privateStoreScript.stopSeller(player);
            if (player.isInPKCZone()) 
			{
                if (VarPublic.manufactureLoc != null) 
				{
                    VarPublic.manufactureLoc.add(player.getPKCLocation());
                }
                if (player.get_MSGroups() != null) 
				{
                    VarPublic.sellerGroups.add(player.get_MSGroups());
                }
                player.setInPKCZone(false);
            }
            delItem(player);
        }
        else if (player.getPrivateStoreType() == Player.STORE_PRIVATE_MANUFACTURE) 
		{
            fakePCManufacturer.stopManufacturing(player);
            if (player.isInPKCZone()) 
			{
                if (VarPublic.manufactureLoc != null) 
				{
                    VarPublic.manufactureLoc.add(player.getPKCLocation());
                }
                if (player.get_MSGroups() != null) 
				{
                    VarPublic.recipeGroups.add(player.get_MSGroups());
                }
                player.setInPKCZone(false);
            }
            delItem(player);
        }
    }
    
    public void sellerStartOrStop(final Player player) 
	{
        if (player.isInParty()) 
		{
            endStore(player);
            return;
        }
        if (_rndSellerTime == 0L) 
		{
            _rndSellerTime = System.currentTimeMillis() + Rnd.get(600000, 2400000);
            rnd = Rnd.get(1, 100);
        }
        if (_rndSellerTime < System.currentTimeMillis()) 
		{
            rnd = Rnd.get(1, 100);
            if (!player.isInStoreMode()) 
			{
                _fake_store_mode = false;
            }
            _rndSellerTime = System.currentTimeMillis() + Rnd.get(600000, 2400000);
        }
        if (player.getClassId().isOfRace(Race.DWARF) && Config.FakeDwarfPrivateStore) {
            if (!player.isInStoreMode() && !_fake_store_mode && rnd < Config.RND_FAKEPLAYER_PRIVATESTORE && _StopPrivateStoreTime + Rnd.get(600000, 2400000) < System.currentTimeMillis()) 
			{
                if (Rnd.get(1, 2) == 1) 
				{
                    privateStoreScript.startSeller(player);
                }
                else 
				{
                    fakePCManufacturer.startManufacturing(player);
                }
                if (player.isInStoreMode()) 
				{
                    _StartPrivateStoreTime = System.currentTimeMillis();
                }
                _fake_store_mode = true;
                return;
            }
            if (player.isInStoreMode() && _fake_store_mode && _StartPrivateStoreTime + Rnd.get(600000, 2400000) < System.currentTimeMillis()) 
			{
                if (player.getPrivateStoreType() == Player.STORE_PRIVATE_SELL) 
				{
                    privateStoreScript.stopSeller(player);
                    if (player.isInPKCZone()) {
                        if (VarPublic.manufactureLoc != null) 
						{
                            VarPublic.manufactureLoc.add(player.getPKCLocation());
                        }
                        if (player.get_MSGroups() != null) 
						{
                            VarPublic.sellerGroups.add(player.get_MSGroups());
                        }
                        player.setInPKCZone(false);
                    }
                }
                else if (player.getPrivateStoreType() == Player.STORE_PRIVATE_MANUFACTURE) 
				{
                    fakePCManufacturer.stopManufacturing(player);
                    if (player.isInPKCZone()) 
					{
                        if (VarPublic.manufactureLoc != null) 
						{
                            VarPublic.manufactureLoc.add(player.getPKCLocation());
                        }
                        if (player.get_MSGroups() != null) 
						{
                            VarPublic.recipeGroups.add(player.get_MSGroups());
                        }
                        player.setInPKCZone(false);
                    }
                }
                if (!player.isInStoreMode()) 
				{
                    _StopPrivateStoreTime = System.currentTimeMillis();
                    rnd = Rnd.get(1, 100);
                    _fake_store_mode = false;
                }
            }
        }
        if (!Config.FakeDwarfPrivateStore) 
		{
            if (!player.isInStoreMode() && !_fake_store_mode && rnd < Config.RND_FAKEPLAYER_PRIVATESTORE && _StopPrivateStoreTime + Rnd.get(600000, 2400000) < System.currentTimeMillis()) 
			{
                if (player.getClassId().isOfRace(Race.DWARF)) 
				{
                    fakePCManufacturer.startManufacturing(player);
                }
                else 
				{
                    privateStoreScript.startSeller(player);
                }
                if (player.isInStoreMode()) 
				{
                    _StartPrivateStoreTime = System.currentTimeMillis();
                }
                _fake_store_mode = true;
                return;
            }
            if (player.isInStoreMode() && _fake_store_mode && _StartPrivateStoreTime + Rnd.get(600000, 2400000) < System.currentTimeMillis()) 
			{
                if (player.getClassId().isOfRace(Race.DWARF)) 
				{
                    fakePCManufacturer.stopManufacturing(player);
                    delItem(player);
                    if (player.isInPKCZone()) 
					{
                        if (player.get_MSGroups() != null) 
						{
                            VarPublic.recipeGroups.add(player.get_MSGroups());
                        }
                        if (VarPublic.manufactureLoc != null) 
						{
                            VarPublic.manufactureLoc.add(player.getPKCLocation());
                        }
                        player.setInPKCZone(false);
                    }
                }
                else 
				{
                    privateStoreScript.stopSeller(player);
                    delItem(player);
                    if (player.isInPKCZone()) 
					{
                        if (player.get_MSGroups() != null) 
						{
                            VarPublic.sellerGroups.add(player.get_MSGroups());
                        }
                        if (VarPublic.manufactureLoc != null) 
						{
                            VarPublic.manufactureLoc.add(player.getPKCLocation());
                        }
                        player.setInPKCZone(false);
                    }
                }
                if (!player.isInStoreMode()) 
				{
                    _StopPrivateStoreTime = System.currentTimeMillis();
                    rnd = Rnd.get(1, 100);
                    _fake_store_mode = false;
                }
            }
        }
    }
    
    public void delItem(final Player player) 
	{
        FakePlayerUtils.checkInventory(this);
        buffPlayer(player);
    }		
	
    public Player getClanLeader() 
	{
        final Player player = getActor();
        final Clan playerClan = player.getClan();
        if (playerClan == null) 
		{
            return null;
        }
        Player pcl = null;
        final UnitMember clanLeader = playerClan.getLeader();
        if (clanLeader != null) 
		{
            pcl = clanLeader.getPlayer();
        }
        for (final Creature targetCharacter : player.getAroundCharacters(1000, 250)) 
		{
            if (targetCharacter != null && targetCharacter.isPlayer()) 
			{
                final Player tc = targetCharacter.getPlayer();
                if (tc != null && tc == pcl) 
				{
                    return tc;
                }
                continue;
            }
        }
        return null;
    }	

	private static void deleteFake(Player player)
	{
		if(!player.isFakePlayer())
			return;

		int objectId = player.getObjectId();
		player.kick();
		CharacterDAO.getInstance().deleteCharByObjId(objectId);

		// Remove character from olympiad nobles
		OlympiadNobleDAO.getInstance().delete(objectId);

		// Clear history for this character
		OlympiadHistoryDAO.getInstance().clearHistory(objectId);

		FakePlayersTable.spawnNewFakePlayer();
	}

	@Override
	public void onTeleport(Player player, int x, int y, int z, Reflection reflection)
	{
		synchronized(this)
		{
			startWait(2000, 5000);
		}
	}
	
    public FakePCFortressSiegeEventAI get_fortressSiege() 
	{
        return _fortressSiege;
    }

    public void set_fortressSiege(FakePCFortressSiegeEventAI fortressSiege) 
	{
        _fortressSiege = fortressSiege;
    }
	
    public FakeAI getFakeAI() 
	{
        return this;
    }	

    public SiegeWarAI get_siegeWar() 
	{
        return _siegeWar;
    }

    public void set_siegeWar(SiegeWarAI siegeWar) 
	{
        _siegeWar = siegeWar;
    }

    public boolean is_isInElves() 
	{
        return _isInElves;
    }
    
    public void set_isInElves(boolean isInElves) 
	{
        _isInElves = isInElves;
    }	

	@Override
	public void onChatMessageReceive(Player player, ChatType type, String charName, String text)
	{
        if (type == ChatType.TELL) 
		{
            final String msg = CharRequestExample.OnCharRequest(text);
            if (Config.CHAT_BOT) 
			{
                FakePlayerUtils.writeInPrivateChat(this, charName, msg);
            }
            else 
			{
                FakePlayerUtils.writeInPrivateChat(this, charName, "");
            }
        }
	}
	
    private boolean nextAttack(final Creature target) 
	{
        final Player player = getActor();
        if (player.getDistance(target) <= 10000.0 && GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), target.getX(), target.getY(), target.getZ(), player.getGeoIndex()) && Rnd.chance(80)) 
		{
            final int distanceToTarget = (int)player.getDistance(target);
            final Iterable<Creature> aroundCharacters = target.getAroundCharacters(distanceToTarget + 5000, 250);
            for (final Creature neighbor : aroundCharacters) 
			{
                if (neighbor.isFakePlayer()) 
				{
                    continue;
                }
                if (neighbor.getTarget() != target && neighbor.getAI().getAttackTarget() != target && neighbor.getAI().getCastTarget() != target) 
				{
                    return false;
                }
            }
            return true;
        }
        return false;
    }	
	
    public static void mageBuff(Player player) 
	{
        if (player.getLevel() > 5 && player.getLevel() < 76)
	    {
	   	    final int[] mage_buff = new int[] { 4322, 4323, 4328, 4329, 4330, 4331, 4338, 5637, 13412 };
            for (int mageBuff : mage_buff) 
	    	{
                final Skill buff = SkillTable.getInstance().getInfo(mageBuff, 1);
                if (buff == null) 
		    	{
                    return;
                }
                buff.getEffects(player, player, false, false);
            }
	    }
	    else if (player.getLevel() >= 76)
		{
	   	    final int[] mage_buffs = new int[] { 1500, 1501, 1504, 4355, 1303, 1389, 1461, 4346, 4350, 4351, 4352, 1397, 1460, 264, 267, 268, 304, 364, 363, 349, 276, 273, 365 };
            for (int mageBuff : mage_buffs) 
	    	{
                final Skill buff = SkillTable.getInstance().getInfo(mageBuff, 1);
                if (buff == null) 
		    	{
                    return;
                }
                buff.getEffects(player, player, false, false);
            }		
		}
    }
    
    public static void fighterBuff(Player player) 
	{
        if (player.getLevel() > 5 && player.getLevel() < 76)
	    {	
            final int[] fighter_buff = new int[] { 4322, 4323, 4324, 4325, 4326, 4327, 4338, 5632, 5637, 13412 };
            for (int fighterBuff : fighter_buff) 
	    	{
                final Skill buff = SkillTable.getInstance().getInfo(fighterBuff, 1);
                if (buff == null) 
	    		{
                    return;
                }
                buff.getEffects(player, player, false, false);
            }
        }
	    else if (player.getLevel() >= 76)
		{
            final int[] fighter_buffs = new int[] { 1499, 1519, 1501, 1502, 1503, 1504, 4358, 1388, 4349, 4346, 4352, 264, 267, 268, 269, 304, 364, 349, 271, 275, 274 };
            for (int fighterBuff : fighter_buffs) 
	    	{
                final Skill buff = SkillTable.getInstance().getInfo(fighterBuff, 1);
                if (buff == null) 
	    		{
                    return;
                }
                buff.getEffects(player, player, false, false);
            }				
        }
    }		
    public void buffPlayer(final Player player) 
	{
        if (player.isMageClass()) 
		{
            mageBuff(player);
        }
        else 
		{
            fighterBuff(player);
        }
        AutomaticHealHP_MP(player);
    }	

	@Override
	public void runImpl() throws Exception
	{
		Player actor = getActor();
		if(actor == null)
		{
			stopActionTask();
			return;
		}
		performNextAction();
	}

	private synchronized void startActionTask()
	{
		if(_actionTask == null)
			_actionTask = ThreadPoolManager.getInstance().scheduleAtFixedDelay(this, 500L, 500L);
	}

	private synchronized void stopActionTask()
	{
		if(_actionTask != null)
		{
			_actionTask.cancel(true);
			_actionTask = null;
		}
	}

	private static Location getRandomLoc(List<ZoneTemplate> zoneTemplates, int geoIndex)
	{
		ZoneTemplate zoneTemplate = Rnd.get(zoneTemplates);
		if(zoneTemplate != null)
			return zoneTemplate.getTerritory().getRandomLoc(geoIndex);
		return new Location();
	}

	private static boolean isInside(List<ZoneTemplate> zoneTemplates, int x, int y, int z)
	{
		for(ZoneTemplate zoneTemplate : zoneTemplates)
		{
			if(zoneTemplate.getTerritory().isInside(x, y, z))
				return true;
		}
		return false;
	}
	
    protected boolean isPriest(Player player) 
    {
        switch (player.getClassId().getId()) 
		{
            case 10:
            case 15:
            case 16:
            case 17:
            case 25:
            case 29:
            case 30:
            case 38:
            case 42:
            case 43:
            case 50:
            case 51:
            case 52:
            case 97:
            case 98:
            case 105:
            case 112:
            case 115:
            case 116:
  			{
                return true;
            }
            default: 
			{
                return false;
            }
        } 
    }
	
    protected boolean isArcher(final Player player) 
	{
        switch (player.getClassId().getId()) 
		{
            case 9:
            case 24:
            case 37:
            case 92:
            case 102:
            case 109:
            case 126:
            case 130:
            case 134: 
			{
                return true;
            }
            default: 
			{
                return false;
            }
        }
    }	
	
    private boolean isFakeKnight(Player player) 
    {
        switch (player.getClassId().getId()) 
		{
            case 4:
            case 5:
            case 6:
            case 19:
            case 20:
            case 32:
            case 33:
            case 90:
            case 91:
            case 99:
            case 106:
			{
                return true;
            }
            default: 
			{
                return false;
            }
        } 
    }

    protected boolean ElementalMaster(Player player) 
	{
        switch (player.getClassId().getId()) 
		{
            case 13:
            case 14:
            case 28:
            case 41:
            case 91:
            case 95:
            case 96:
            case 104:
            case 111: 
			{
                return true;
            }
            default: 
			{
                return false;
            }
        }
    }

    public boolean isInTransformation(final Player player) 
	{
        final List<Effect> effects = player.getEffectList().getAllEffects();
        if (!effects.isEmpty()) 
		{
            for (final Effect effect : effects) 
			{
                if (effect.getSkill().getSkillType() == Skill.SkillType.TRANSFORMATION) {
                    return true;
                }
            }
        }
        return false;
    }
	
    private boolean playerNextAttack(Player player, int dropCount) 
	{
        final GameObject getTarget = player.getTarget();
        if (getTarget instanceof Creature && Rnd.chance(95)) 
		{
            final Creature getCreatureTarget = (Creature)getTarget;
            boolean attackable = getCreatureTarget.isAutoAttackable(player);
            final Player getTargetPlayer = getCreatureTarget.getPlayer();
            if (getTargetPlayer != null) 
			{
                attackable = getTargetPlayer.isCtrlAttackable(player, getTargetPlayer.isPK() || getTargetPlayer.getPvpFlag() > 0, false);
            }
            if (!attackable || getCreatureTarget.isAlikeDead() || !getCreatureTarget.isVisible() || getCreatureTarget.isInvisible() || player.getDistance(getCreatureTarget) > 10000.0 || !GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), getCreatureTarget.getX(), getCreatureTarget.getY(), getCreatureTarget.getZ(), player.getGeoIndex())) 
			{
                player.setTarget(null);
                player.abortAttack(true, false);
                player.abortCast(true, false);
                startWait(100, (dropCount == 0) ? 2000 : 700);
                return true;
            }
            if ((player.getAI().getAttackTarget() != getCreatureTarget && player.getAI().getCastTarget() != getCreatureTarget) || getIntention() != CtrlIntention.AI_INTENTION_ATTACK || Rnd.chance(5)) 
			{
                if (getTargetPlayer != null && getTargetPlayer.isFakePlayer() && isFakeKnight(player)) 
				{
                    CtrlAttack(getTargetPlayer);
                    return true;
                }
                attack(getCreatureTarget);
                return true;
            }
        }
        return false;
    }	
    
    public void addTransformationEffect(final Player player, final int chance1, final int chance2) 
	{
        if (Rnd.chance(chance1) && !_isInTransformation) 
		{
            final int[] skills = { 8247, 8262, 21171 };
            final Skill buff = SkillTable.getInstance().getInfo(Rnd.get(skills), 1);
            if (buff != null) 
			{
                buff.getEffects(player, player, false, false);
                _isInTransformation = true;
                return;
            }
        }
        if (Rnd.chance(chance2) && !_isInTransformation) 
		{
            final int[] skills = { 8263, 8264, 8265, 8244, 8246, 8247, 543, 544, 545, 546, 547, 548, 549, 550, 551, 552, 553, 554, 555, 556, 557, 558, 617, 618, 619, 656, 657, 658, 659, 660, 661, 662, 663, 664, 665, 666, 667, 668, 669, 670, 671 };
            final Skill buff = SkillTable.getInstance().getInfo(Rnd.get(skills), 1);
            if (buff != null) 
			{
                buff.getEffects(player, player, false, false);
                _isInTransformation = true;
            }
        }
    }
	
    public void servitorEffects() 
	{
        final Player player = getActor();
        final Servitor servitor = player.getServitor();
        if (servitor == null || servitor.isDead()) 
		{
            return;
        }
        final List<Effect> EffectList = player.getEffectList().getAllEffects();
        if (EffectList != null && !EffectList.isEmpty()) 
		{
            for (final Effect effect : EffectList) 
			{
                final Skill skill = effect.getSkill();
                if (skill == null) 
				{
                    continue;
                }
                if (skill.isMusic()) 
				{
                    skill.getEffects(servitor, servitor, false, false, 3600000L, 20.0, false);
                }
                else if (skill.getId() == 1355 || skill.getId() == 1356 || skill.getId() == 1357 || skill.getId() == 1363 || skill.getId() == 1413 || skill.getId() == 1414) 
				{
                    skill.getEffects(servitor, servitor, false, false, 3600000L, 20.0, false);
                }
                else 
				{
                    skill.getEffects(servitor, servitor, false, false, 3600000L, 2.0, false);
                }
            }
        }
    }	
    
    public void addElvesEffect(final Player player, final int chance) 
	{
        if (Rnd.chance(chance) && !_isInElves) 
		{
            final int[] skills = { 3423, 3424, 3425, 8327, 21008, 21009, 21010, 21031, 21032, 21033, 21034, 21035, 21036, 21037, 21038, 21039, 21040, 21041, 21043, 21044, 21045, 21046, 21047, 21048, 21049, 21050, 21085, 21091, 21105, 21106, 21107, 21108, 21109, 21110, 21133, 21134, 21135, 21142, 21143, 21144, 21145, 21146, 21147, 21148, 21149, 21150, 21151, 21157, 21158, 21159, 21160, 21161, 21162, 21163, 21164, 21165, 21166, 21167, 21168, 21191, 21194, 21202, 21203, 21204, 21205, 21206, 21207, 21208, 21209, 21210, 21212, 21213, 21214, 21215, 21216, 21217, 21218, 21219, 21220, 21249, 21259, 3268, 3269, 3270, 3361, 8245, 8254, 8255, 8256, 8257, 8258, 8259, 8260, 8275, 8314, 8328, 8330, 8515, 8516, 8517, 8521, 21000, 21001, 21002, 21003, 21233, 21234 };
            final Skill skill = SkillTable.getInstance().getInfo(Rnd.get(skills), 1);
            if (skill != null) 
			{
                Cast(skill, player, false, false);
                _isInElves = true;
            }
        }
    }
    
    public void removeTransformationEffect_Id(final Player player) 
	{
        final List<Effect> effects = player.getEffectList().getAllEffects();
        final List<Integer> skills = Arrays.asList(8247, 8262, 21171, 8263, 8264, 8265, 8244, 8246, 8247, 543, 544, 545, 546, 547, 548, 549, 550, 551, 552, 553, 554, 555, 556, 557, 558, 617, 618, 619, 656, 657, 658, 659, 660, 661, 662, 663, 664, 665, 666, 667, 668, 669, 670, 671);
        if (!effects.isEmpty()) 
		{
            for (final Effect effect : effects) 
			{
                if (skills.contains(effect.getSkill().getId())) 
				{
                    effect.exit();
                }
            }
        }
        _isInTransformation = false;		
    }
    
    public void removeRidingEffect(final Player player) 
	{
        final List<Effect> effects = player.getEffectList().getAllEffects();
        if (!effects.isEmpty()) 
		{
            for (final Effect effect : effects) 
			{
                if (effect.getSkill().getSkillType() == Skill.SkillType.TRANSFORMATION) 
				{
                    effect.exit();
                    break;
                }
            }
        }
    }
	
    public void equipmentWeapons(final Player player) 
	{
        final Inventory inventory = player.getInventory();
        final boolean checkWeapon = inventory.getPaperdollItem(Inventory.PAPERDOLL_RHAND) == null;
        if (checkWeapon) 
		{
            final IntList equip = (IntList)new ArrayIntList();
            int expertiseIndex = player.getExpertiseIndex();
            if (expertiseIndex == 7) 
			{
                expertiseIndex = 6;
            }
            equip.addAll(FakeItemHolder.getInstance().getRandomItems(player, "Weapon", expertiseIndex));
        }
    }	

	
    public void resurrection(final Player player) 
	{
        if (player.getParty() != null) 
		{
            if (_reviveTask != null && !_reviveTask.isDone()) 
			{
                return;
            }
            if (_reviveTask != null && _reviveTask.isDone()) 
			{
                _reviveTask = null;
            }
            final List<Player> partyM = player.getParty().getPartyMembers();
            for (final Player member1 : partyM) 
			{
                final Player member2 = Rnd.get(partyM);
                if (!member2.isAlikeDead() && member2.isFakePlayer() && member2 != player) 
				{
                    final Skill skill = SkillTable.getInstance().getInfo(1016, 9);
                    member2.getAI().Cast(skill, player, true, false);
                    if (!player.isFakePlayer()) 
					{
                        member2.reviveRequest(player, 100.0, false);
                        break;
                    }
                    _reviveTask = ThreadPoolManager.getInstance().schedule(new reviveTask(player), 6000L);
                    break;
                }
            }
        }
    }
	
    public void clan_Resurrection(final Player player) 
	{
        final List<Creature> clanMs = player.getAroundCharacters(1000, 100);
        if (clanMs.isEmpty()) 
		{
            return;
        }
        for (final Creature m : clanMs) 
		{
            if (m != null && m.isPlayer() && m.isFakePlayer() && !m.isAlikeDead() && m.getClan() != null && player.isInSameClan(m.getPlayer())) 
			{
                final Skill skill = SkillTable.getInstance().getInfo(1016, 9);
                Say2C.writeToChat(m.getPlayer(), "我来复活。", ChatType.ALL, null);
                m.abortAttack(true, false);
                m.abortCast(true, false);
                m.setTarget(player);
                m.moveToLocation(player.getLoc(), 100, true);
                m.altUseSkill(skill, player);
                if (player.isFakePlayer()) 
				{
                    try 
					{
                        Thread.sleep(5000L);
                    }
                    catch (final InterruptedException e) 
					{
                        Thread.currentThread().interrupt();
                        e.printStackTrace();
                    }
                    player.restoreExp();
                    player.setCurrentCp(player.getMaxCp());
                    player.setCurrentHp(player.getMaxHp(), true);
                    player.setCurrentMp(player.getMaxMp());
                    player.broadcastPacket(new Revive(player));
                    return;
                }
                continue;
            }
        }
    }	
	
    private void waitActions(final Player player) 
	{
        if (shouldRecoverCp(player)) 
		{
            recoverCp(player);
        }
        else if (shouldRecoverHp(player)) 
		{
            recoverHp(player);
        }
        else if (shouldRecoverMp(player))
		{
           recoverMp(player);
        }
    }
    
    private boolean shouldRecoverCp(Player player) 
	{
        return isFakeCpOver(player) && (isPriest(player) || player.getClassId().isOfRace(Race.ORC));
    }
    
    private void recoverCp(Player player) 
	{
        final Skill skill = getCPSkill(player);
        if (skill != null) 
		{
            Cast(skill, player);
        }
    }
    
    private boolean shouldRecoverHp(final Player player) 
	{
        return isFakeLifeOver(player) && player.isMageClass();
    }
    
    private void recoverHp(Player player) 
	{
        final Skill skill = getLifeHealSkill(player);
        if (skill != null)
		{
            Cast(skill, player);
        }
    }
    
    private boolean shouldRecoverMp(Player player) 
	{
        return isFakeManaDepleted(player) && player.isMageClass();
    }
    
    private void recoverMp(Player player) 
	{
        final Skill skill = getManaHealSkill(player);
        if (skill != null) 
		{
            Cast(skill, player, false, false);
        }
    }	
	
    private boolean channelEvent(final Player player) 
	{
        if (!player.get_isChannelType()) 
		{
            return false;
        }
        final Party party = player.getParty();
        if (party == null) 
		{
            player.set_channelType(false);
            return false;
        }
        final CommandChannel channel = party.getCommandChannel();
        if (channel == null) 
		{
            player.set_channelType(false);
            player.leaveParty();
            return false;
        }
        if (player.isInStoreMode()) 
		{
            TradeHelper.addPartyStopPSS(player);
        }
        if (player.isSitting()) 
		{
            player.standUp();
        }
        if (_isInTransformation) 
		{
            removeTransformationEffect_Id(player);
        }
        if (player.isMounted()) 
		{
            player.setMount(0, 0, 0);
        }
        if (player.getTransformation() != 0) 
		{
            player.setTransformation(0);
        }
        final Player channelLeader = channel.getChannelLeader();
        if (channelLeader.isFakePlayer()) 
		{
            player.set_channelType(false);
            player.leaveParty();
        }
        if (player.isAlikeDead()) 
		{
            resurrection(player);
            return true;
        }
        final Creature channelTarget = (Creature)channelLeader.getTarget();
        if (!player.isInRange(channelLeader, 500L)) 
		{
            player.setTarget(null);
            player.abortAttack(true, false);
            player.abortCast(true, false);
            if (!player.isMoving) {
                player.moveToLocation(channelLeader.getLocRandom(-100, 100), 0, true);
            }
            return true;
        }
        final Creature target = (Creature)player.getTarget();
        if (target instanceof Player && player.isInSameChannel(target.getPlayer()) && !target.isAlikeDead()) 
		{
            player.abortAttack(true, false);
            player.abortCast(true, false);
            player.setTarget(null);
            return true;
        }
        if (target == null || target.isAlikeDead()) 
		{
            if (target == null || target.isAlikeDead()) 
			{
                if (channelTarget != null) 
				{
                    if (channelTarget instanceof Player && player.isInSameChannel(channelTarget.getPlayer()) && !channelTarget.isAlikeDead()) 
					{
                        player.abortAttack(true, false);
                        player.abortCast(true, false);
                        player.setTarget(null);
                        return true;
                    }
                    attack(channelTarget);
                    return true;
                }
                else 
				{
                    moveAccordingToLeaderDistance1(player, channelLeader);
                    final List<NpcInstance> Npcs = getNpcsForAttack1(player.getAroundNpc(1000, 250));
                    if (!Npcs.isEmpty()) 
					{
                        Npcs.sort(_distanceComparator);
                        final Iterator<NpcInstance> iterator = Npcs.iterator();
                        if (iterator.hasNext()) 
						{
                            final NpcInstance npc = iterator.next();
                            attack(npc);
                            return true;
                        }
                    }
                    else 
					{
                        moveAccordingToLeaderDistance1(player, channelLeader);
                    }
                }
            }
            return true;
        }
        if (channelTarget == null) 
		{
            attack(target);
            return true;
        }
        attack(channelTarget);
        return true;
    }
	
    public Player enemyFlagBearer() 
	{
        for (final Player CtFtargetPlayer : enemyTeamMembers(10000, 250)) 
		{
            final ItemInstance targetPlayer_item_7 = CtFtargetPlayer.getInventory().getPaperdollItem(7);
            final boolean targetPlayer_flag = targetPlayer_item_7 != null && (targetPlayer_item_7.getItemId() == 13560 || targetPlayer_item_7.getItemId() == 13561);
            if (targetPlayer_flag) 
			{
                return CtFtargetPlayer;
            }
        }
        return null;
    }
    
    public Player sameFlagBearer() 
	{
        final Player player = getActor();
        for (final Player CtFtargetPlayer : sameTeamMember(10000, 250)) 
		{
            final ItemInstance targetPlayer_item_7 = CtFtargetPlayer.getInventory().getPaperdollItem(7);
            final boolean targetPlayer_flag = targetPlayer_item_7 != null && (targetPlayer_item_7.getItemId() == 13560 || targetPlayer_item_7.getItemId() == 13561);
            if (targetPlayer_flag) 
			{
                return CtFtargetPlayer;
            }
        }
        return null;
    }
    
    public void obtainFlag(final int npcId, final int createItem) 
	{
        final Player player = getActor();
        for (final Creature creature : player.getAroundCharacters(2000, 250)) 
		{
            if (creature.isNpc() && creature.getNpcId() == npcId && creature.isVisible()) 
			{
                player.setTarget(creature);
                if (!player.isMoving) 
				{
                    player.moveToLocation(creature.getLoc(), 100, true);
                }
                if (player.isInRange(creature, 200L)) 
				{
                    creature.decayMe();
                    final ItemInstance FlagItem = ItemFunctions.createItem(createItem);
                    FlagItem.setCustomType1(77);
                    FlagItem.setCustomFlags(39);
                    player.getInventory().addItem(FlagItem);
                    player.getInventory().equipItem(FlagItem);
                    player.sendChanges();
                    player.sendPacket(Msg.YOU_VE_ACQUIRED_THE_WARD_MOVE_QUICKLY_TO_YOUR_FORCES__OUTPOST);
                    player.setTarget(null);
                    break;
                }
                continue;
            }
        }
    }
    
    public List<Player> enemyTeamMembers(final int radius, final int height) 
	{
        final Player player = getActor();
        final List<Player> result = new ArrayList<Player>();
        for (final Creature pk : player.getAroundCharacters(radius, height)) 
		{
            if (pk.isPlayer() || pk.isFakePlayer()) 
			{
                final Player targetPlayer = pk.getPlayer();
                if (targetPlayer.getTeam() == player.getTeam() || targetPlayer.isAlikeDead() || !targetPlayer.isVisible() || targetPlayer.isInvisible() || player.getDistance(targetPlayer) > 10000.0 || !GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), targetPlayer.getX(), targetPlayer.getY(), targetPlayer.getZ(), player.getGeoIndex())) {
                    continue;
                }
                result.add(targetPlayer);
            }
        }
        return result;
    }
    
    public List<Player> sameTeamMember(final int radius, final int height) 
	{
        final Player player = getActor();
        final List<Player> result = new ArrayList<Player>();
        for (final Creature pk : player.getAroundCharacters(radius, height)) 
		{
            if (pk.isPlayer() || pk.isFakePlayer()) 
			{
                final Player targetPlayer = pk.getPlayer();
                if (targetPlayer.getTeam() != player.getTeam() || targetPlayer.isAlikeDead() || !targetPlayer.isVisible() || targetPlayer.isInvisible() || player.getDistance(targetPlayer) > 10000.0 || !GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), targetPlayer.getX(), targetPlayer.getY(), targetPlayer.getZ(), player.getGeoIndex())) {
                    continue;
                }
                result.add(targetPlayer);
            }
        }
        return result;
    }
	
    private boolean GvGEvent(Player player) 
	{
        if (player.isInGvG() && player.getGvGStart() && player.isInParty() && _lastSearchGVGTime + 2000L < System.currentTimeMillis()) 
		{
            if (player.getParty().getPartyLeader().isFakePlayer() && !_attack_target) 
			{
                final List<Creature> GVGtargets = player.getAroundCharacters(500, 20);
                final Location Loc = Rnd.get(_boxes);
                boolean flag = true;
                if (GVGtargets.isEmpty()) 
				{
                    if (player.getParty().isLeader(player)) 
					{
                        for (Player member : player.getParty().getPartyMembers()) 
						{
                            member.teleToLocation(Loc);
                        }
                    }
                }
                else 
				{
                    for (Creature GVGtarget : GVGtargets) 
					{
                        if (GVGtarget.isMonster() || GVGtarget.getNpcId() == 25655) 
						{
                            flag = false;
                        }
                    }
                    if (flag && player.getParty().isLeader(player)) 
					{
                        for (Player member : player.getParty().getPartyMembers()) 
						{
                            member.teleToLocation(Loc);
                        }
                    }
                }
            }
            if (_GvG_attack != null && _GvG_attack.isDead()) 
			{
                _GvG_attack = null;
                if (player.getParty().isLeader(player)) 
				{
                    final Location Loc2 = Rnd.get(_boxes);
                    if (player.getParty().isLeader(player)) 
					{
                        for (Player member2 : player.getParty().getPartyMembers()) 
						{
                            member2.teleToLocation(Loc2);
                        }
                    }
                }
            }
            if (_GvG_attack != null && !_GvG_attack.isDead()) 
			{
                attack(_GvG_attack);
            }
            for (Creature GVGtarget2 : player.getAroundCharacters(200, 50)) 
			{
                if (GVGtarget2.isPlayer() || GVGtarget2.isFakePlayer()) 
				{
                    final Player GvGtargetPlayer = GVGtarget2.getPlayer();
                    if (GvGtargetPlayer.getTeam() == player.getTeam() || GvGtargetPlayer.isAlikeDead() || !GvGtargetPlayer.isVisible() || GvGtargetPlayer.isInvisible() || player.getDistance(GvGtargetPlayer) > 10000.0 || !GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), GVGtarget2.getX(), GVGtarget2.getY(), GVGtarget2.getZ(), player.getGeoIndex())) {
                        continue;
                    }
                    boolean attackable = GvGtargetPlayer.isCtrlAttackable(player, false, false);
                    if (attackable) 
					{
                        _attack_target = true;
                        _GvG_attack = GvGtargetPlayer;
                        player.moveToLocation(GvGtargetPlayer.getLocRnd(), 100, true);
                        startWait(500, 1000);
                        attack(GvGtargetPlayer);
                        return true;
                    }
                    attackable = GvGtargetPlayer.isCtrlAttackable(player, true, false);
                    if (attackable)
					{
                        _attack_target = true;
                        _GvG_attack = GvGtargetPlayer;
                        player.moveToLocation(GvGtargetPlayer.getLocRnd(), 100, true);
                        startWait(500, 1000);
                        attack(GvGtargetPlayer);
                        return true;
                    }
                    continue;
                }
                else if (GVGtarget2.isMonster() || GVGtarget2.getNpcId() == 25655) 
				{
                    if (!GVGtarget2.isAlikeDead() && GVGtarget2.isVisible() && !GVGtarget2.isInvisible() && player.getDistance(GVGtarget2) <= 10000.0 && GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), GVGtarget2.getX(), GVGtarget2.getY(), GVGtarget2.getZ(), player.getGeoIndex())) {
                        _attack_target = true;
                        _GvG_attack = GVGtarget2;
                        player.moveToLocation(GVGtarget2.getLocRnd(), 100, true);
                        startWait(500, 1000);
                        attack(GVGtarget2);
                        return true;
                    }
                    continue;
                }
                else 
				{
                    _attack_target = false;
                }
            }
            _lastSearchGVGTime = System.currentTimeMillis();
            if (player.getParty().getPartyLeader().isFakePlayer()) 
			{
                return true;
            }
        }
        return false;
    }
    
    private void moveAccordingToLeaderDistance1(Player player, Player parytLeader) 
	{
        if (!player.isInRange(parytLeader, 300L)) 
		{
            if (!player.isMageClass() && !player.isMoving) 
			{
                player.moveToLocation(parytLeader.getLocRandom(-200, 200), 0, true);
            }
            if (player.isMageClass() && !player.isMoving) 
			{
                player.moveToLocation(parytLeader.getLocRandom(-250, -250), 0, true);
            }			
        }
        else if (Rnd.chance(2) && player.isFakePlayer() && !player.isMoving) 
		{
            player.moveToLocation(parytLeader.getLocRandom(-200, 200), 0, true);
        }
    }
	
    private boolean isValidTarget(final Player player, final Player target) 
	{
        return target.isPlayer() || (target.isFakePlayer() && !target.isAlikeDead() && target.isVisible() && !target.isInvisible() && player.getDistance(target) <= 10000.0 && GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), target.getX(), target.getY(), target.getZ(), player.getGeoIndex()));
    }
    
    private boolean TvTEvent(Player player) 
	{
        if (!player.isInTvT()) 
		{
            return false;
        }
        if (_isInTransformation) 
		{
            removeTransformationEffect_Id(player);
        }
        if (player.isMounted()) 
		{
            player.setMount(0, 0, 0);
        }
        if (player.getTransformation() != 0) 
		{
            player.setTransformation(0);
        }
        if (_TvT_Attack == null && !player.isMoving)
		{
            player.moveToLocation(player.getLocRandom(), 100, true);
        }
        final GameObject t = player.getTarget();
        if (t != null) 
		{
            final Player p = t.getPlayer();
            if (p != null && (p.getAI().getAttackTarget() == player || p.getAI().getCastTarget() == player)) 
			{
                player.setTarget(_TvT_Attack = p);
                CtrlAttack(_TvT_Attack);
            }
        }
        if (_TvT_Attack != null && !_TvT_Attack.isDead()) 
		{
            if (!player.isMoving) 
			{
                player.moveToLocation(_TvT_Attack.getLoc(), 100, true);
            }
            if (player.isInRange(_TvT_Attack.getLoc(), 100L)) 
			{
                CtrlAttack(_TvT_Attack);
                return true;
            }
        }
        if (_TvT_Attack != null && _TvT_Attack.isDead()) 
		{
            player.setTarget(null);
            _TvT_Attack = null;
        }
        if (player.isDead()) 
		{
            _TvT_Attack = null;
            player.setTarget(null);
            _isInElves = false;
            return true;
        }
        final List<Player> enemyChars = enemyTeamMembers(2000, 250);
        if (enemyChars != null) 
		{
            _TvT_Attack = Rnd.get(enemyChars);
            if (_TvT_Attack != null) 
			{
                player.setTarget(_TvT_Attack);
                CtrlAttack(_TvT_Attack);
            }
        }
        return true;
    }
    
    private boolean CtfEvent(Player player) 
	{
        if (!player.isInCtF() || _lastSearchCtFTime + 2000L >= System.currentTimeMillis()) {
            return false;
        }
        if (_isInTransformation) 
		{
            removeTransformationEffect_Id(player);
        }
        if (player.isMounted()) 
		{
            player.setMount(0, 0, 0);
        }
        if (player.getTransformation() != 0) 
		{
            player.setTransformation(0);
        }
        if (player.isDead()) 
		{
            _isInElves = false;
            AutomaticHealHP_MP(player);
        }
        if (Rnd.chance(10)) 
		{
            FakePlayerUtils.writeCtFOtherChat(this);
        }
        final ItemInstance item_7 = player.getInventory().getPaperdollItem(7);
        if (item_7 == null) 
		{
            FakePlayerUtils.checkInventory(this);
        }
        final boolean isInFlag = item_7 != null && (item_7.getItemId() == 13560 || item_7.getItemId() == 13561);
        if (isInFlag) 
		{
            if (player.getTeam() == TeamType.BLUE && !player.isMoving) 
			{
                player.moveToLocation(new Location(150760, 45848, -3408), 100, false);
            }
            if (player.getTeam() == TeamType.RED && !player.isMoving) 
			{
                player.moveToLocation(new Location(148232, 47688, -3408), 100, false);
            }
            FakePlayerUtils.writeCtFChat(this);
            return true;
        }
        final GameObject t = player.getTarget();
        if (t != null) 
		{
            final Player p = t.getPlayer();
            if (p != null && p != player && (p.getAI().getAttackTarget() == player || p.getAI().getCastTarget() == player)) {
                player.setTarget(_CtF_Attack = p);
                CtrlAttack(_CtF_Attack);
            }
        }
        if (_CtF_Attack != null && !_CtF_Attack.isDead()) 
		{
            CtrlAttack(_CtF_Attack);
        }
        if (_CtF_Attack == null) 
		{
            final List<Player> enemyChars = enemyTeamMembers(2000, 250);
            if (enemyChars != null) 
			{
                _CtF_Attack = Rnd.get(enemyChars);
                if (_CtF_Attack != null) 
				{
                    player.setTarget(_CtF_Attack);
                    CtrlAttack(_CtF_Attack);
                    if (Rnd.chance(50)) 
					{
                        return true;
                    }
                }
            }
        }
        if (Rnd.chance(50)) 
		{
            final Player EnemyFlagBearer = enemyFlagBearer();
            if (EnemyFlagBearer != null) 
			{
                CtrlAttack(_CtF_Attack = EnemyFlagBearer);
            }
        }
        else 
		{
            final Player SameFlagBearer = sameFlagBearer();
            if (SameFlagBearer != null) 
			{
                final GameObject team_target = SameFlagBearer.getTarget();
                if (team_target != null) 
				{
                    final Creature tt = (Creature)team_target;
                    CtrlAttack(_CtF_Attack = tt.getPlayer());
                }
            }
        }
        if (player.getTeam() == TeamType.BLUE) 
		{
            obtainFlag(35423, 13560);
        }
        if (player.getTeam() == TeamType.RED) 
		{
            obtainFlag(35426, 13561);
        }
        _lastSearchCtFTime = System.currentTimeMillis();
        return true;
    }
    
    private boolean RndPvPPkEvent(Player player) 
	{
        if (!canInitiatePvPPkEvent(player)) 
		{
            return false;
        }
        Creature target = getValidTarget(player);
        if (target != null) 
		{
            CtrlAttack(target);
            return true;
        }
        if (Rnd.chance(15)) 
		{
            for (Creature potentialTarget : player.getAroundCharacters(1000, 250)) 
			{
                target = getValidTarget(player, potentialTarget);
                if (target != null) 
				{
                    CtrlAttack(target);
                    break;
                }
            }
        }
        _lastSearchPvPPKTime = System.currentTimeMillis();
        return true;
    }
    
    private boolean canInitiatePvPPkEvent(Player player) 
	{
        return Rnd.chance(Config.FAKE_PLAYER_PVP_ATTACK) && !player.isInTvT() && !player.isInGvG() && !player.isInCtF() && !player.isInZone(Zone.ZoneType.peace_zone) && _lastSearchPvPPKTime + Config.PVPRND * 1000L < System.currentTimeMillis();
    }
    
    private Creature getValidTarget(Player player) 
	{
        return getValidTarget(player, player.getTarget());
    }
    
    private Creature getValidTarget(Player player, GameObject potentialTarget) 
	{
        if (potentialTarget != null) 
		{
            final Creature target = (Creature)potentialTarget;
            if (!target.isDead() && isValidPvPPkTarget(player, target)) 
			{
                return target;
            }
        }
        return null;
    }
    
    private boolean isValidPvPPkTarget(Player player, Creature target) 
	{
        final Player targetPlayer = target.getPlayer();
		if(targetPlayer == null)
		{
		    return false;
		}
        return targetPlayer.isPlayer() || (targetPlayer.isFakePlayer() && !targetPlayer.isAlikeDead() && targetPlayer.isVisible() && !targetPlayer.isInvisible() && player.getDistance(targetPlayer) <= 10000.0 && GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), target.getX(), target.getY(), target.getZ(), player.getGeoIndex()) && (targetPlayer.getClan() == null || player.getClan() == null || targetPlayer.getClan() != player.getClan()) && !player.isInParty());
    }
	
    private boolean clanWarEvent(final Player player) 
	{
        if (!canInitiateClanWar(player)) 
		{
            return false;
        }
        final Player target = findClanWarTarget(player);
        if (target != null) 
		{
            if (shouldAttack(player, target)) 
			{
                CtrlAttack(target);
            }
            else if (shouldHeal(player, target)) 
			{
                healClanMember(player, target);
            }
            return true;
        }
        _lastSearchClanPKTime = System.currentTimeMillis();
        return false;
    }

    private boolean canInitiateClanWar(Player player) 
	{
        return Rnd.chance(Config.FAKE_PLAYER_CLAN_WAR_ATTACK) && !player.isInTvT() && !player.isInGvG() && !player.isInCtF() && !player.isInZone(Zone.ZoneType.peace_zone) && _lastSearchClanPKTime + 20000L < System.currentTimeMillis();
    }
    
    private Player findClanWarTarget(final Player player) 
	{
        Player target = null;
        if (player.getTarget() != null) 
		{
            target = getValTarget(player, player.getTarget().getPlayer());
        }
        if (target == null) 
		{
            for (Creature targetCharacter : player.getAroundCharacters(1000, 250)) 
			{
                target = getValTarget(player, targetCharacter.getPlayer());
                if (target != null) 
				{
                    break;
                }
            }
        }
        return target;
    }
	
    private Player getValTarget(final Player player, final Player potentialTarget) 
	{
        if (potentialTarget != null && isValTarget(player, potentialTarget)) 
		{
            return potentialTarget;
        }
        return null;
    }
    
    private boolean isValTarget(final Player player, final Player target) 
	{
        return target.isPlayer() || (target.isFakePlayer() && !target.isAlikeDead() && target.isVisible() && !target.isInvisible() && player.getDistance(target) <= 10000.0 && GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), target.getX(), target.getY(), target.getZ(), player.getGeoIndex()));
    }	

    private boolean shouldAttack(final Player player, final Player target) 
	{
        return player.atMutualWarWith1(target) && target.getPvpFlag() < 1;
    }
    
    private boolean shouldHeal(final Player player, final Player target) 
	{
        return player.isClanMember(player, target) && !target.isDead() && isPriest(player);
    }
    
    private void healClanMember(final Player player, final Player target) 
	{
        if (target.getCurrentCp() < target.getMaxCp()) 
		{
            final Skill skillCp = getCPSkill(player);
            if (skillCp != null) 
			{
                Cast(skillCp, player);
                return;
            }
        }
        if (target.getCurrentHp() < target.getMaxHp() - target.getMaxHp() / 10.0) 
		{
            final Skill skillLh = getLifeHealSkill(player);
            if (skillLh != null) 
			{
                Cast(skillLh, player);
            }
        }
    }	

    public boolean partyIsInRealPlayer(Player player) 
	{
        if (!player.isInParty()) 
		{
            return false;
        }
		
        CommandChannel channel = player.getParty().getCommandChannel();
        if (channel != null && !channel.getChannelLeader().isFakePlayer()) 
		{
            return true;
        }
		
        final List<Player> members = player.getParty().getPartyMembers();
        for (final Player member : members) 
		{
            if (!member.isFakePlayer()) 
			{
                return true;
            }
        }
        return false;
    }

    protected void AutoStartClanWar(final Clan targetClan) 
	{
        final Player activeChar = getActor();
        if (activeChar == null) 
		{
            return;
        }
        final Clan clan = activeChar.getClan();
        if (clan == null) 
		{
            return;
        }
        if ((activeChar.getClanPrivileges() & 0x20) != 0x20) 
		{
            return;
        }
        if (clan.getWarsCount() >= 30) 
		{
            return;
        }
        if (clan.getLevel() < 3 || clan.getAllSize() < 15) 
		{
            return;
        }
        if (targetClan == null) 
		{
            return;
        }
        if (clan.equals(targetClan)) 
		{
            return;
        }
        if (clan.isAtWarWith(targetClan.getClanId())) 
		{
            return;
        }
        if (clan.getAllyId() == targetClan.getAllyId() && clan.getAllyId() != 0) 
		{
            return;
        }
        if (targetClan.getLevel() < 3 || targetClan.getAllSize() < 15) 
		{
            return;
        }
        ClanTable.getInstance().startClanWar(activeChar.getClan(), targetClan);
    }	
	
    private List<NpcInstance> getNpcsForAttack1(final List<NpcInstance> avaialbleNpcs) 
	{
        final Player player = getActor();
        boolean channel = false;
        final Party party = player.getParty();
        if (party != null && party.getCommandChannel() != null) 
		{
            channel = true;
        }
        final List<NpcInstance> npcs = new ArrayList<NpcInstance>();
        for (final NpcInstance n : avaialbleNpcs) 
		{
            if (n.isAlikeDead()) 
			{
                continue;
            }
            if (n.isInvul()) 
			{
                continue;
            }
            if (!n.isVisible()) 
			{
                continue;
            }
            if (n.isInvisible()) 
			{
                continue;
            }
            if (n.isMinion()) 
			{
                final MonsterInstance l = n.getLeader();
                if (l.isBoss()) 
				{
                    continue;
                }
                if (l.isRaid()) 
				{
                    continue;
                }
            }
            if (!channel) 
			{
                if (!n.isMonster()) 
				{
                    continue;
                }
                if (n.isRaid()) 
				{
                    continue;
                }
            }
            else if (!n.isMonster()) 
			{
                continue;
            }
            if (n instanceof TreasureChestInstance) 
			{
                continue;
            }
            npcs.add(n);
        }
        return npcs;
    }	
	
    private void teleportTo(final Player activeChar, final Player target, final Location loc, final int refId) 
	{
        final Reflection ref = ReflectionManager.getInstance().get(refId);
        if (ref == null) 
		{
            activeChar.sendMessage("找不到记录ID: " + refId + " 用于传送!");
        }
        else 
		{
            if (!target.equals(activeChar)) 
			{
                target.sendMessage("正在传送中.");
            }
			
            loc.correctGeoZ(ref.getGeoIndex());
            target.getAI().setIntention(CtrlIntention.AI_INTENTION_ACTIVE);
            target.teleToLocation(loc, ref);
			
            if (target.equals(activeChar)) 
			{
                activeChar.sendMessage("你已经被传送到 " + loc + ", 记录id: " + refId);
            }
        }
    }

    private class resurrectionTask implements Runnable
    {
        @Override
        public void run() 
		{
            final Player player = getActor();
            final List<Player> members = player.getParty().getPartyMembers();
        }
    }
    
    public class reviveTask implements Runnable
    {
        Player player;
        
        public reviveTask(final Player actor) 
		{
            player = actor;
        }
        
        @Override
        public void run() 
		{
            player.doRevive(100.0);
            buffPlayer(player);
        }
    }	
}