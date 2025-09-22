package l2s.gameserver.ai;


import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import org.napile.primitive.sets.IntSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import l2s.commons.listener.Listener;
import l2s.commons.util.Rnd;
import l2s.gameserver.Config;
import l2s.gameserver.ThreadPoolManager;
import l2s.gameserver.dao.CharacterDAO;
import l2s.gameserver.dao.OlympiadHistoryDAO;

import l2s.gameserver.ai.CtrlIntention;
import l2s.gameserver.ai.FakeAI;
import l2s.gameserver.ai.PlayerAI;
import l2s.gameserver.data.xml.holder.FakePlayersHolder;
import l2s.gameserver.data.xml.holder.SkillHolder;
import l2s.gameserver.cache.CrestCache;
import l2s.gameserver.cache.ImagesCache;
import l2s.gameserver.geodata.GeoEngine;
import l2s.gameserver.instancemanager.ReflectionManager;
import l2s.gameserver.listener.actor.OnDeathListener;
import l2s.gameserver.listener.actor.player.OnLevelChangeListener;
import l2s.gameserver.listener.actor.player.OnPlayerChatMessageReceive;
import l2s.gameserver.listener.actor.player.OnTeleportListener;
import l2s.gameserver.model.Creature;
import l2s.gameserver.model.CommandChannel;
import l2s.gameserver.model.GameObject;
import l2s.gameserver.model.Party;
import l2s.gameserver.model.Playable;
import l2s.gameserver.model.Player;
import l2s.gameserver.model.Skill;
import l2s.gameserver.model.Territory;
import l2s.gameserver.model.World;
import l2s.gameserver.model.Zone;
import l2s.gameserver.model.actor.instances.creature.Abnormal;
import l2s.gameserver.model.actor.instances.creature.AbnormalList;
import l2s.gameserver.model.base.ClassId;
import l2s.gameserver.model.base.Race;
import l2s.gameserver.model.base.RestartType;
import l2s.gameserver.model.entity.Reflection;
import l2s.gameserver.model.instances.NpcInstance;
import l2s.gameserver.model.items.ItemInstance;
import l2s.gameserver.model.pledge.Clan;
import l2s.gameserver.model.Servitor;
import l2s.gameserver.network.l2.components.ChatType;
import l2s.gameserver.network.l2.s2c.PledgeShowInfoUpdatePacket;
import l2s.gameserver.network.l2.s2c.RevivePacket;
import l2s.gameserver.skills.EffectType;
import l2s.gameserver.skills.EffectUseType;
import l2s.gameserver.skills.SkillEntry;
import l2s.gameserver.tables.ClanTable;
import l2s.gameserver.tables.FakePlayersTable;
import l2s.gameserver.templates.ZoneTemplate;
import l2s.gameserver.templates.fakeplayer.FakePlayerAITemplate;
import l2s.gameserver.templates.fakeplayer.FarmZoneTemplate;
import l2s.gameserver.templates.fakeplayer.TownZoneTemplate;
import l2s.gameserver.templates.fakeplayer.actions.AbstractAction;
import l2s.gameserver.templates.fakeplayer.actions.GoToTownActions;
import l2s.gameserver.templates.fakeplayer.actions.OrdinaryActions;
import l2s.gameserver.templates.fakeplayer.actions.ReviveAction;
import l2s.gameserver.templates.fakeplayer.actions.TeleportToClosestTownAction;
import l2s.gameserver.templates.fakeplayer.actions.UseCommunityAction; 
import l2s.gameserver.utils.FakePlayerUtils;
import l2s.gameserver.utils.ItemFunctions;
import l2s.gameserver.utils.Location;
import l2s.gameserver.utils.PositionUtils;
import l2s.gameserver.utils.TeleportUtils;

public class FakeAI extends PlayerAI implements OnDeathListener, OnLevelChangeListener, OnTeleportListener, OnPlayerChatMessageReceive
{
	private class DistanceComparator implements Comparator<GameObject>
	{
		@Override
		public int compare(GameObject o1, GameObject o2)
		{
			Player player = getActor();
			if(player != null)
				return (int) (o1.getDistance(player) - o2.getDistance(player));
			return 0;
		}
	}

	private static final Logger _log = LoggerFactory.getLogger(FakeAI.class);

	private static final int MAX_ACTION_TRY_COUNT = 500;

	private static final int GIVE_CONSUMABLE_ITEMS_DELAY = 600000;

	private static final int SEARCH_PVP_PK_DELAY = 60000;
	private static final int CHECK_INVENTORY_DELAY = 900000; // 15 分钟.	
	private static final int ATTACK_WAIT_DELAY = 180000;
	private static final int SHOUT_CHAT_MIN_DELAY = 60000;
	private static final int SHOUT_CHAT_MAX_DELAY = 600000;
	private final FakePlayerAITemplate _aiTemplate;
	private final DistanceComparator _distanceComparator = new DistanceComparator();

	private ScheduledFuture<?> _actionTask;

	private final List<AbstractAction> _plannedActions = new ArrayList<AbstractAction>();
	private List<AbstractAction> _party_plannedActions = new ArrayList<AbstractAction>();
	
	private AbstractAction _lastPerformedAction = null;
	private int _lastActionTryCount = 0;

	private FarmZoneTemplate _currentFarmZone = null;

	private long _waitEndTime = 0;
	private long _goToTownTime = -1;
	private long _lastGiveConsumableItemsTime = 0;
	private long _lastCheckInventoryTime = 0L;	
	private long _lastSearchPvPPKTime = 0;
	private long _lastSearchClanPKTime = 0L;		
	private long _lastAttackTime = 0;
	private long _nextShoutChatTime = 0;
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

	public FakeAI(Player player, FakePlayerAITemplate aiTemplate)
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

		if(actor.entering)
		{
			if(actor.getOnlineTime() == 0)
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

    private static boolean isInDifferentPartyOrNoParty(Player targetPlayer, Player player) 
    {
        Party targetParty = targetPlayer.getParty();
        if (targetParty != null) 
		{
            Player partyLeader = targetParty.getPartyLeader();
            return player.getClanId() != partyLeader.getClanId();
        }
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
		return _waitEndTime > System.currentTimeMillis() || getIntention() == CtrlIntention.AI_INTENTION_PICK_UP;
	}

	private boolean planActions(OrdinaryActions action)
	{
        if (action == null) 
		{
            return false;
        }
		
        try 
		{
            List<AbstractAction> actions = makeActionsList(action.makeActionsList());
            if (actions.isEmpty()) 
			{
                return false;
            }

            clearPlannedActions();
            _plannedActions.addAll(actions);
            return true;
        } 
		catch (Exception e) 
		{
            _log.error("规划行动时发生异常: ", e);
            return false;
        }
	}

	private List<AbstractAction> makeActionsList(List<AbstractAction> actions)
	{
        if (actions.isEmpty()) 
		{
            return Collections.emptyList();
        }
		
        List<AbstractAction> actionsList = new ArrayList<>();
        for (AbstractAction action : actions) 
		{
            double chance = action.getChance();
            if (chance <= 0 || chance >= 100 || Rnd.chance(chance)) 
			{
                try 
				{
                    List<AbstractAction> tempList = action.makeActionsList();
                    if (tempList == null) 
					{
                        actionsList.add(action);
                    } 
					else 
					{
                        actionsList.addAll(makeActionsList(tempList));
                    }
                } 
				catch (Exception e) 
				{
                    _log.error("生成行动列表时发生异常: ", e);
                }
            }
        }
        return actionsList;
	}

	private void clearPlannedActions()
	{
		_plannedActions.clear();
		_lastPerformedAction = null;
		_lastActionTryCount = 0;
	}

	private void clearCurrentFarmZone()
	{
		getActor().setTarget(null);
		_currentFarmZone = null;
		_goToTownTime = -1;
	}
	
    public void buffPlayer(Player player) 
	{
        int[] buffList;
        if (player.isMageClass()) 
		{
            buffList = getMageBuffs();
        } 
		else if (isFakeKnight(player)) 
		{
            buffList = getKnightBuffs();
        } 
    	else 
    	{
            buffList = getFighterBuffs();
        }
        applyBuffs(player, buffList);
        AutomaticHealHP_MP(player);
    }

    private static int[] getMageBuffs() 
	{
        return new int[]{15642, 15643, 15644, 15645, 15646, 15647, 15651, 15652, 15653, 15650};
    }

    private static int[] getFighterBuffs() 
	{
        return new int[]{15642, 15643, 15644, 15645, 15646, 15647, 15651, 15652, 15653, 15649};
    }

    private static int[] getKnightBuffs() 
	{
        return new int[]{15642, 15643, 15644, 15645, 15646, 15647, 15651, 15652, 15653, 15648};
    }

    private static void applyBuffs(Player player, int[] buffIds) 
	{
        for (int buffId : buffIds) 
		{
            final Skill buff = SkillHolder.getInstance().getSkill(buffId, 1);
            if (buff != null) 
			{
                buff.getEffects(player, player);
            } 
	    	else 
			{
                System.out.println("Skill with ID " + buffId + " is null.");
            }
        }
    }

    private boolean performNextAction(boolean force) 
    {
        synchronized (this) 
    	{
            long currentTime = System.currentTimeMillis();

            if (_nextShoutChatTime < currentTime && Rnd.get(1, 1000) == 9) 
    		{
                FakePlayerUtils.writeToShoutChat(this);
                _nextShoutChatTime = currentTime + Rnd.get(SHOUT_CHAT_MIN_DELAY, SHOUT_CHAT_MAX_DELAY);
            }

            Player player = getActor();
            if (isWait()) 
	    	{
                waitActions(player);
                waitCP(player);
                RandomSkillSelfWait(player);

                if (player.getClan() != null) 
	    		{
                    if (player.getClan().getLevel() < 6) 
	    			{
                        setClanLevel(player);
                    }
                    if (player.isClanLeader()) 
    				{
                        int crestId = CrestCache.getInstance().getPledgeCrestId(player.getClan().getClanId());
                        byte[] data = CrestCache.getInstance().getPledgeCrest(crestId);
                        if (data == null) 
    					{
                            savePledgeCrest(player.getClan());
                        }
                    }
                }

                if (player.getClan() == null && Player.getAllClanIds().size() < 15 && Rnd.chance(1) && player.getLevel() >= 20) 
		    	{
                    clanPledge(player);
                }
                if (!player.isClanLeader() && player.getClan() == null && player.getLevel() >= 20 && _addClanTime + 300000L < currentTime && Rnd.chance(1)) 
	    		{
                    player.addClanMemberFake(player);
                    _addClanTime = currentTime;
                }
                return false;
            }

            boolean clanUp = false;
            Player partyLeader = null;
            Player clanLeader = null;

            if (player.getClan() != null && !player.isDead() && !player.isClanLeader()) 
    		{
                clanLeader = getClanLeader();
                if (clanLeader != null && clanLeader.isVisible() && !clanLeader.isInvisible(player)) 
    			{
                    player.setFollowTarget(clanLeader);
                    player.setRunning();
                    player.getAI().setIntention(CtrlIntention.AI_INTENTION_FOLLOW, clanLeader, Config.FOLLOW_RANGE);
                    clanUp = true;
                }
            }

            if (!player.isInParty()) 
	    	{
                if (player.isInStoreMode()) 
    			{
                    return false;
                }
				
                if (player.getClan() != null && !player.isDead() && !player.isInZone(Zone.ZoneType.SIEGE) && !player.isInZone(Zone.ZoneType.peace_zone) && !player.isClanLeader()) 
				{
                    if (clanLeader == null) 
    				{
                        clanLeader = getClanLeader();
                    }
                    if (clanLeader != null && clanLeader.isVisible() && !clanLeader.isInvisible(player)) 
    				{
                        player.setFollowTarget(clanLeader);
                        player.setRunning();
                        player.getAI().setIntention(CtrlIntention.AI_INTENTION_FOLLOW, clanLeader, Config.FOLLOW_RANGE);
                       clanUp = true;
                    }
                }
            }

            if (player.isInParty() && player.isFakePlayer() && !partyIsInRealPlayer(player)) 
    		{
                for (Player pm : player.getParty().getPartyMembers()) 
    			{
                    if (pm != null) 
    				{
                        pm.leaveParty();
                    }
                }
            }

            if ((player.isInParty() && !player.getParty().isLeader(player)) || clanUp) 
		    {
                GameObject target = null;

                if (player.isMounted()) 
			    {
                    player.setMount(0, 0, 0, -1);
                }
                if (player.isTransformed()) 
			    {
                    player.setTransform(null);
                }

                if (player.getClassId().isAwaked()) 
			    {
                    Skill skill = getAuraSkill(player);
                    if (skill != null) 
			    	{
                        for (Abnormal e : player.getAbnormalList()) 
			    		{
                            if (e.getSkill().getId() != skill.getId()) 
			    			{
                                Cast(skill, player);
                                break;
                            }
                        }
                    }
                }
    
                if (player.isInParty() && player.isDead()) 
	    		{
                    if (isPriest(player) || Rnd.chance(1)) 
	    			{
                        resurrection(player);
                    }
                }

                if (Rnd.chance(1)) 
	    		{
                    FakePlayerUtils.writeToPartyChat(this);
                }

                Party playerParty = player.getParty();
                if (playerParty != null) 
	    		{
                    partyLeader = playerParty.getPartyLeader();
                    target = partyLeader.getTarget();
                }

                if (player.getClan() != null && clanUp) 
	    		{
                    if (clanLeader == null) 
	    			{
                        clanLeader = getClanLeader();
                    }
                    if (clanLeader != null) 
    				{
                        GameObject tmpTarget = clanLeader.getTarget();
                        if (tmpTarget != null) 
    					{
                            Player targetPlayer = tmpTarget.getPlayer();
                            if (targetPlayer != null) 
    						{
                                if (targetPlayer.isInParty() && targetPlayer.getParty().getPartyLeader() != clanLeader) 
    							{
                                    target = targetPlayer;
                                } 
    							else if (!targetPlayer.isInParty() && (targetPlayer.getClan() == null || targetPlayer.getClan() != player.getClan())) 
    							{
                                    target = targetPlayer;
                                    }
                            } 
    						else 
    						{
                                target = tmpTarget;
                            }
                        }
                    }
                }

                Creature creatureTarget = (Creature) target;
                if ((partyLeader != null && target == null) || (creatureTarget != null && creatureTarget.isDead())) 
    			{
                    player.setFollowTarget(partyLeader);
                    player.setRunning();
                    player.getAI().setIntention(CtrlIntention.AI_INTENTION_FOLLOW, partyLeader, Config.FOLLOW_RANGE);
                }

                if (target != null) 
    			{
                    if (player.isDead()) 
    				{
                        player.setTarget(null);
                        return _isInElves = false;
                    }
                    if (player.getCurrentHp() < player.getMaxHp() * 0.30) 
    				{
                        FakePlayerUtils.writeHelpChat(this);
                    }
                    if ((player.getAI().getAttackTarget() != creatureTarget && player.getAI().getCastTarget() != creatureTarget) || getIntention() != CtrlIntention.AI_INTENTION_ATTACK) 
    				{
                        attack(creatureTarget);
                        return true;
                    }
                    player.getAI().setIntention(CtrlIntention.AI_INTENTION_ATTACK, target, null);
                    player.getAI().setIntention(CtrlIntention.AI_INTENTION_FOLLOW, partyLeader, Config.FOLLOW_RANGE * 10);
                } 
    			else 
    			{
                    if (player.getDistance(partyLeader) >= 5000) 
    				{
                        if (partyLeader != null && !player.isMoving) 
    					{
                            teleportTo(partyLeader, player, partyLeader.getLocRnd(), partyLeader.getReflectionId());
                        }
                    } 
    				else 
    				{
                        if (partyLeader != null && !player.isMoving) 
    					{
                            player.moveToLocation(partyLeader.getLocRnd(), 100, true);
                        }
                    }

                    AutomaticHeal(player);
                    waitActions(player);
                    RandomSkillSelfWait(player);

                    if (_paryt_lastCheckInventoryTime + Config.FAKE_PLAYER_UPDATE_FREQUENCY < currentTime) 
    				{
                        if (!_party_plannedActions.isEmpty()) 
    					{
                            for (AbstractAction action : _party_plannedActions) 
    						{
                                if (action.checkCondition(this, force)) 
        						{
                                    action.performAction(this);
                                }
                            }
                            _party_plannedActions.clear();
                        }
                        buffPlayer(player);
                        _paryt_lastCheckInventoryTime = currentTime;
                    }
                }
                return false;
            } 
    		else 
    		{
                if ((_lastCheckInventoryTime + CHECK_INVENTORY_DELAY) < currentTime) 
    			{
                    if (FakePlayerUtils.checkInventory(this)) 
    				{
                        startWait(200, 5000);
                        return true;
                    }
                    buffPlayer(player);
                    servitorEffects();
                    _lastCheckInventoryTime = currentTime;
                }

                if (!player.isAlikeDead() && !player.isInCtF()) 
    			{
                    int dropCount = 0;
                    ItemInstance dropItem = null;
                    if (!Config.AUTO_LOOT) 
    				{
                        for (GameObject object : World.getAroundObjects(player, 2000, 1000)) 
    					{
                            if (object instanceof ItemInstance) 
    						{
                                ItemInstance item = (ItemInstance) object;
                                if (item.getItemId() != 8190 && item.getItemId() != 8689) 
    							{
                                    if (player.getDistance(item) > 10000 || !GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), item.getX(), item.getY(), item.getZ(), player.getGeoIndex())) {
                                        continue;
                                    }
                                    if (ItemFunctions.checkIfCanPickup(player, item)) 
    								{
                                        if (dropItem == null || player.getDistance(item) < player.getDistance(dropItem)) 
    									{
                                            dropItem = item;
                                        }
                                        dropCount++;
                                    }
                                }
                            }
                        }
                    }

                    if (playerNextAttack(player, dropCount)) 
    				{
                        return false;
                    }
                    if ((_plannedActions.isEmpty() && getIntention() == CtrlIntention.AI_INTENTION_ACTIVE) || Rnd.chance(5)) 
    				{
                        if (dropItem != null && !player.isMoving && !player.isMovementDisabled()) 
    					{
                            dropItem.onAction(player, false);
                            startWait(500, (dropCount == 1) ? 3000 : 1000);
                        }
                    }
                }
            }

            if (RndPvPPkEvent(player)) 
    		{
                return false;
            }

            if (!_plannedActions.isEmpty()) 
    		{
                servitorEffects();
                AbstractAction action = _plannedActions.get(0);

                _lastActionTryCount++;
                if (_lastActionTryCount <= MAX_ACTION_TRY_COUNT) 
	    		{
                    if (!action.checkCondition(this, force)) 
	    			{
                        return false;
                    }
                    if (!action.performAction(this)) 
	    			{
                        return false;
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
                clearPlannedActions();
                clearCurrentFarmZone();
                _isInElves = false;
                _plannedActions.add(new ReviveAction());
                addTransformationEffect(player, 20, 5);
                addElvesEffect(player, 20);
            } 
    		else if (_currentFarmZone != null && !player.isInZone(Zone.ZoneType.SIEGE)) 
    		{
                farm();
            } 
    		else 
	    	{
                if (player.isInZone(Zone.ZoneType.SIEGE) || player.getParty() != null) 
	    		{
                    return false;
                }

                Location closestTownLoc = TeleportUtils.getRestartPoint(player, RestartType.TO_VILLAGE).getLoc();

                TownZoneTemplate townZone = null;
                for (TownZoneTemplate t : FakePlayersHolder.getInstance().getTownZones()) 
    			{
                    for (ZoneTemplate zoneTemplate : t.getZoneTemplates()) 
	    			{
                        if (zoneTemplate.getTerritory().isInside(closestTownLoc.x, closestTownLoc.y, closestTownLoc.z)) 
	    				{
                            townZone = t;
                            break;
                        }
                    }
                    if (townZone != null) 
    				{
                        break;
                    }
                }

                if (townZone != null) 
    			{
                    for (ZoneTemplate zoneTemplate : townZone.getZoneTemplates()) 
    				{
                        Territory territory = zoneTemplate.getTerritory();
                        if (territory.isInside(player.getX(), player.getY(), player.getZ())) 
    					{
                            planActions(townZone.getActions());
                            return true;
                        }
                    }
                }

                FarmZoneTemplate farmZone = null;
                for (FarmZoneTemplate f : _aiTemplate.getFarmZones()) 
    			{
                    for (ZoneTemplate zoneTemplate : f.getZoneTemplates()) 
    				{
                        if (zoneTemplate.getTerritory().isInside(player.getX(), player.getY(), player.getZ())) 
    					{
                            farmZone = f;
                            break;
                        }
                    }
                    if (farmZone != null) 
    				{
                        break;
                    }
                }

                if (farmZone != null) 
    			{
                    if (!farmZone.checkCondition(player)) 
    				{
                        if (player.getLevel() >= farmZone.getMaxLevel()) 
    					{
                            OrdinaryActions actions = farmZone.getOnObtainMaxLevelAction();
                            if (actions != null) 
    						{
                                planActions(actions);
                            }
                        } 
    					else 
    					{
                            _plannedActions.add(new TeleportToClosestTownAction(100));
                        }
                    } 
    				else 
    				{
                        _currentFarmZone = farmZone;
                        return performFarm();
                    }
                } 
    			else 
    			{
                    if (townZone == null) 
    				{
                        List<FarmZoneTemplate> availableFarmZones = new ArrayList<FarmZoneTemplate>();
                        for (FarmZoneTemplate f : _aiTemplate.getFarmZones()) 
    					{
                            if (f.checkCondition(player))
    						{
                                availableFarmZones.add(f);
                            }
                        }
                        farmZone = Rnd.get(availableFarmZones);
                        if (farmZone != null) 
    					{
                            _currentFarmZone = farmZone;
                            return performFarm();
                        }
                    }
                    _plannedActions.add(new TeleportToClosestTownAction(100));
                }
            }

            return true;
        }
    }    

	public boolean performFarm()
	{
		Player player = getActor();

		if(_currentFarmZone == null)
		{
			List<FarmZoneTemplate> availableFarmZones = new ArrayList<FarmZoneTemplate>();
			loop: for (FarmZoneTemplate f : _aiTemplate.getFarmZones())
			{
				if (!f.checkCondition(player))
					continue;

				for(ZoneTemplate zoneTemplate : f.getZoneTemplates())
				{
					if(!zoneTemplate.getTerritory().isInside(player.getX(), player.getY(), player.getZ()))
						continue;

					availableFarmZones.add(f);
					break loop;
				}
			}

			if(availableFarmZones.isEmpty())
			{
				for(FarmZoneTemplate f : _aiTemplate.getFarmZones())
				{
					if(f.checkCondition(player))
						availableFarmZones.add(f);
				}
			}
			FarmZoneTemplate farmZone = Rnd.get(availableFarmZones);
			if(farmZone == null)
			{
				deleteFake(player);

				return false;
			}

			_currentFarmZone = farmZone;
			_lastAttackTime = System.currentTimeMillis();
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
			if(player.getLevel() >= _currentFarmZone.getMaxLevel())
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
			if(_goToTownTime == -1)
				_goToTownTime = System.currentTimeMillis() + Rnd.get(goToTownActions.getMinFarmTime(), goToTownActions.getMaxFarmTime()) * 1000L;
			else if(_goToTownTime < System.currentTimeMillis())
			{
				planActions(goToTownActions);
				clearCurrentFarmZone();
				return;
			}
		}

		List<NpcInstance> npcs = new ArrayList<NpcInstance>();

		for(ZoneTemplate zoneTemplate : _currentFarmZone.getZoneTemplates())
		{
			Reflection reflection = player.getReflection();
			Zone zone = reflection.getZone(zoneTemplate.getName());
			if(zone == null)
			{
                try 
				{
                    zone = new Zone(zoneTemplate);
                    zone.setReflection(reflection);
                    zone.setActive(true);
                    reflection.addZone(zone);
                } 
				catch (Exception e) 
				{
                    e.printStackTrace();
                }
			}
			npcs.addAll(getNpcsForAttack(zone.getInsideNpcs()));
		}

		Collections.sort(npcs, _distanceComparator);

		for (NpcInstance npc : npcs)
		{
			if(prepareAttack(npc))
				return;
		}
		List<NpcInstance> arroundNpcs = getNpcsForAttack(player.getAroundNpc(2000, 1000));
		Collections.sort(arroundNpcs, _distanceComparator);

		for(NpcInstance npc : arroundNpcs)
		{
			if(prepareAttack(npc))
				return;
		}
		NpcInstance npc = npcs.isEmpty() ? null : npcs.get(0);

		if(_lastAttackTime + ATTACK_WAIT_DELAY < System.currentTimeMillis())
		{
			_lastAttackTime = System.currentTimeMillis();

			Location loc = npc != null ? npc.getLoc() : getRandomLoc(_currentFarmZone.getZoneTemplates(), player.getGeoIndex());
			player.teleToLocation(loc, 0, 0);
			return;
		}

		if(npc != null || !isInside(_currentFarmZone.getZoneTemplates(), player.getX(), player.getY(), player.getZ()))
		{
			Location loc = npc != null ? npc.getLoc() : getRandomLoc(_currentFarmZone.getZoneTemplates(), player.getGeoIndex());
			if(player.getDistance(loc) > 10000 || !player.moveToLocation(Location.findAroundPosition(loc, 0, player.getGeoIndex()), 0, true, 50))
			{
				Location restartLoc = Rnd.get(_currentFarmZone.getSpawnPoints());
				if(!isInside(_currentFarmZone.getZoneTemplates(), restartLoc.x, restartLoc.y, restartLoc.z))
				{
					if(PositionUtils.calculateDistance(restartLoc.x, restartLoc.y, loc.x, loc.y) > 10000)
						restartLoc = null;
				}
				if(restartLoc == null)
					restartLoc = loc;
				if(player.isInRange(restartLoc, 50))
					restartLoc = loc;
				if(!player.isInRange(restartLoc, 50))
				{
					if(player.getDistance(restartLoc) > 10000 || !player.moveToLocation(Location.findAroundPosition(restartLoc, 50, 150, player.getGeoIndex()), 0, true, 50))
						player.teleToLocation(restartLoc, 0, 0);
					return;
				}
			}
			else
				return;
		}
		Location loc = Location.coordsRandomize(player.getLoc(), 100, 300);
		if(isInside(_currentFarmZone.getZoneTemplates(), loc.x, loc.y, loc.z) && player.moveToLocation(Location.findAroundPosition(loc, 0, player.getGeoIndex()), 0, true, 50))
			startWait(1000, 10000);
	}

	private List<NpcInstance> getNpcsForAttack(List<NpcInstance> avaialbleNpcs)
	{
		Player player = getActor();

		List<NpcInstance> npcs = new ArrayList<NpcInstance>();
		for(NpcInstance n : avaialbleNpcs)
		{
			if (n.isAlikeDead())
				continue;

			if (n.isInvulnerable())
				continue;

			if (!n.isVisible())
				continue;

			if (n.isInvisible(player))
				continue;

			if (_currentFarmZone.isIgnoredMonster(n.getNpcId()))
				continue;

			IntSet farmMonsters = _currentFarmZone.getFarmMonsters();
			if (farmMonsters.isEmpty())
			{
				if (Math.abs(player.getLevel() - n.getLevel()) > 10)
					continue;
			}
			else if (!farmMonsters.contains(n.getNpcId()))
				continue;

			if (!n.isMonster())
				continue;

			if (n.isRaid())
				continue;

			if (((n.getAI().getAttackTarget() != null && n.getAI().getAttackTarget() != player) || (n.getAI().getCastTarget() != null && n.getAI().getCastTarget() != player)) && Rnd.chance(95))
				continue;

			npcs.add(n);
		}
		return npcs;
	}

	private boolean prepareAttack(Creature target)
	{
		Player player = getActor();

		if(player.getDistance(target) <= 10000 && GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), target.getX(), target.getY(), target.getZ(), player.getGeoIndex()))
		{
			if(Rnd.chance(80))
			{
				int distanceToTarget = (int) player.getDistance(target);
				for(Creature neighbor : target.getAroundCharacters(distanceToTarget + 5000, 250))
				{
					if (!neighbor.isFakePlayer())
						continue;

					if (neighbor.getTarget() != target && neighbor.getAI().getAttackTarget() != target && neighbor.getAI().getCastTarget() != target)
						continue;

					return false;
				}
			}
			if(Rnd.chance(20))
			{
				player.setCurrentHp(player.getMaxHp(), true, true);
				player.setCurrentMp(player.getMaxMp());
			}

			if(Rnd.chance(10))
			{
				if(player.getClassId().isOfRace(Race.ORC) || !player.isMageClass())
					player.moveToLocation(Location.findAroundPosition(target, 80, 180), 0, true);
				else
					player.moveToLocation(Location.findAroundPosition(target, 160, 360), 0, true);
				player.setTarget(target);
				startWait(500, 3000);
				return true;
			}

			_lastAttackTime = System.currentTimeMillis();

			player.setTarget(target);
			startWait(1000, 3000);
			return true;
		}
		return false;
	}
	
    public boolean partyIsInRealPlayer(Player player) 
	{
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
	

	private void attack(Creature target)
	{
		Player player = getActor();
				
        if (player.isMounted()) 
		{
            player.setMount(0, 0, 0, -1);
        }
		
        if (player.isTransformed()) 
		{
            player.setTransform(null);
        }				
		
        if (target.isMonster() && !target.isDead() && !player.isInPvPEvent()) 
	    {
            RandomSkillSelfFt(player, target);
        }

        if (target.isDead() && (isPriest(player) || player.getClassId().isOfRace(Race.ORC))) 
		{
            player.setTarget(null);
        }		

		if(Rnd.chance(80))
		{
			if(tryRunOff(target))
				return;
		}
		if(Rnd.chance(5))
		{
			Skill skill = getRandomSkillSelf();
			if(skill != null)
			{
				Cast(skill, player);
				return;
			}
		}

		if(!GeoEngine.canSeeTarget(player, target, false))
		{
			if(!player.isMoving)
			{
				if(!player.moveToLocation(Location.findAroundPosition(target, 50, 150), 0, true, 50))
					player.setTarget(null);
				return;
			}
		}
        else 
		{
            AutomaticHeal(player);
            if (!target.isMonster() && target.isPlayer()) 
			{
                if (player.getClan() != null && target.getClan() != null && player.getClan() == target.getClan()) 
				{
                    final Skill skill = getRandomSkill(player, target);
                    if (skill != null && skill.getSkillType() == Skill.SkillType.BUFF) 
					{
                        Cast(skill, player);
                    }
                }
                if (target.getPlayer().isInParty() && player.getClan() != null  && target.getPlayer().getParty().getPartyLeader() == player.getClan().getLeader().getPlayer()) 
				{
                    final Skill skill = getRandomSkill(player, target);
                    if (skill != null && skill.getSkillType() == Skill.SkillType.BUFF) 
				    {
                        Cast(skill, player);
                    }
                }
                if (player.isInParty()  && player.getParty().getPartyLeader().getClan() == target.getClan()) 
				{
                    final Skill skill = getRandomSkill(player, target);
                    if (skill != null && skill.getSkillType() == Skill.SkillType.BUFF) 
					{
                        Cast(skill, player);
                    }
                }
            }
				
            if (ElementalMaster(player)) 
			{
                if ((!player.hasServitor() || player.getPet() == null))
		    	{
                    if (player.getLevel() >= 85)
                    {
					    final Skill e1skill = getAwkenElementalSkills(player);
                        if (e1skill != null) 
				     	{
                           Cast(e1skill, player);
                           servitorEffects();
                        }				
					}					
	                else
					{
					    final Skill eskill = ElementalSkills(player);
                        if (eskill != null) 
				     	{
                           Cast(eskill, player);
                           servitorEffects();
                        }									
					}
                }
					
				if (player.getLevel() >= 85 && player.hasServitor() && player.getAvailableSummonPoints() > 0)
				{
                    final Skill eskill = getAwkenElementalSkills(player);
                    if (eskill != null) 
					{
                        Cast(eskill, player);
                        servitorEffects();
                    }							
				}
                else 
				{
                    final Player tp2 = target.getPlayer();
                    if ((tp2 != null && !isfakemember(tp2)) || target.isMonster()) 
					{
                        servitorUseSkill(target);
                    }
                }
            }
            if (player.hasServitor() || player.getPet() != null) 
			{
                final Player tp = target.getPlayer();
                if ((tp != null && !isfakemember(tp)) || target.isMonster()) 
				{
                    servitorUseSkill(target);
                }
            }			
			
            if (isPartyOver(player) && isPriest(player)) 
			{
                final Skill skill = getUltimateDefenseSkill(player);
                if (skill != null) 
				{
                     Cast(skill, player);
                }
            }
			
            if (isFakeCpOver(player) && (isPriest(player) || player.getClassId().isOfRace(Race.ORC))) 
			{
                final Skill skill = getCPSkill(player);
                if (skill != null) 
				{
                    Cast(skill, player, false, false);
                    return;
                }
            }
			
            if (isFakeLifeOver(player) && (isPriest(player) || player.getClassId().isOfRace(Race.ORC))) 
			{
                final Skill skill = getLifeHealSkill(player);
                if (skill != null) 
				{
                    Cast(skill, player);
                    return;
                }
            }
				
            if (isFakeManaDepleted(player) && isPriest(player)) 
			{
                final Skill skill = getManaHealSkill(player);
                if (skill != null) 
				{
                    Cast(skill, player);
                 }
            }
				
            if (isFakeKnight(player)) 
			{
                if (player.getCurrentHp() < player.getMaxHp() - (player.getMaxHp() - (double)(player.getMaxHp() / 3))) 
				{
                    final Skill skill = getUltimateDefenseSkill(player);
                    if (skill != null) 
					{
                         Cast(skill, player);
                    }
                }
                Skill skill = getProvocationSkill(player);
                if (skill != null) 
				{
                    Cast(skill, target, false, false);
                }
                skill = getImpactShieldSkill(player);
                if (skill != null) 
				{
                    Cast(skill, target, false, false);
                }
            }
				
	        Skill skill = getRandomSkill(player, target);
            if (skill != null) 
			{
                if (player.isInParty() && player.getParty().getMemberCount() > 2 && player.isMageClass() && target.isMonster() && target.getCurrentHp() == target.getMaxHp()) 
				{
                    return;
                }
                Cast(skill, target, false, false);
            }
            else if (target.isMonster() && (player.getClassId().isOfRace(Race.ORC) || !player.isMageClass())) 
			{
                Attack(target, true, false);
            }
        }
	}

	private boolean tryRunOff(Creature target)
	{
		if(target.isAlikeDead())
			return false;

		Player player = getActor();
		if(player.getPhysicalAttackRange() > 100 || (!player.getClassId().isOfRace(Race.ORC) && player.isMageClass()))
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
	
    private void CtrlAttack(final Creature target) 
	{
        final Player player = getActor();
        if (Rnd.chance(80) && tryRunOff(target)) 
		{
            return;
        }
        if (!GeoEngine.canSeeTarget(player, target, false) && !player.isMoving) 
		{
            if (!player.moveToLocation(Location.findAroundPosition(target, 50, 150), 0, true, 50)) 
			{
                player.setTarget(null);
            }
            return;
        }
        final Skill skill = getRandomSkill(player, target);
        if (skill == null && player.isMageClass() && !player.getClassId().isOfRace(Race.ORC) && Rnd.chance(90)) 
		{
            return;
        }
        if (skill != null && Rnd.chance(80)) 
		{
            Cast(skill, target, false, false);
            return;
        }
        if (player.getClassId().isOfRace(Race.ORC) || !player.isMageClass()) 
		{
            Attack(target, true, false);
        }
    }

    private Skill getLifeHealSkill(final Player player) 
	{
        final List<Skill> skillsLow = new ArrayList<Skill>();
        final List<Skill> skillsHigh = new ArrayList<Skill>();
 		for(SkillEntry skillEntry : player.getAllSkills())
		{
            Skill skillNext = skillEntry.getTemplate();
            switch (skillNext.getId()) 
			{
                case 1256: 
                case 1229: 
                case 1011: 
                case 1015: 
                case 1027: 
                case 1216: 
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
                    skillsLow.add(skillNext);
					continue;
                }
				
                case 11752: 
                case 11754: 
                case 11755: 
                case 11756: 
                case 11757: 
                case 11761: 
                case 11762:
                case 11768:				
                case 11806: 
                case 11815: 
                case 11856: 
                case 11857: 
				{
                    skillsHigh.add(skillNext);
                    continue;
                }
            }
        }
        return (skillsHigh.isEmpty() ? Rnd.get(skillsLow) : (Rnd.get(skillsHigh)));
    }	
	
	private Skill getRandomSkillSelf()
	{
		List<Skill> skills = new ArrayList<Skill>();
		loop: for(SkillEntry skillEntry : getActor().getAllSkills())
		{
			Skill skill = skillEntry.getTemplate();
			if (!skill.isActive() && !skill.isToggle())
				continue;

			if (skill.hasEffect(EffectUseType.NORMAL, EffectType.Transformation))
				continue;

			if(getActor().isSkillDisabled(skill))
				continue;

			if(skill.getSkillType() != Skill.SkillType.BUFF)
				continue;

			for(Abnormal e : getActor().getAbnormalList())
			{
				if(checkAbnormal(e, skill))
					continue loop;
			}

			switch(skill.getTargetType())
			{
				case TARGET_ONE:
				case TARGET_SELF:
					skills.add(skill);
					break;
			}
		}

		return skills.isEmpty() ? null : skills.get(Rnd.get(skills.size()));
	}
	
    private List<Skill> getBuffSkill(final Player player) 
	{
        final List<Skill> Buffs = new ArrayList<Skill>();
		for(SkillEntry skillEntry : player.getAllSkills())
		{	
            final Skill skillNext = skillEntry.getTemplate();
            if (skillNext.getSkillType() == Skill.SkillType.BUFF) 
			{
                Buffs.add(skillNext);
            }
        }
        return Buffs;
    }

    private Skill getSpoilSkill(Player player) 
	{
		Skill skillValue = null;
		for(SkillEntry skillEntry : player.getAllSkills())
		{	
            final Skill skillNext = skillEntry.getTemplate();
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
            skill = SkillHolder.getInstance().getSkill(1937, 1); 
		}
		else if (nclassId.isAeoreHealer())
		{
            skill = SkillHolder.getInstance().getSkill(1939, 1);
		}
		else if (nclassId.isSigelKnight())
		{
            skill = SkillHolder.getInstance().getSkill(1927, 1);
		}
		else if (nclassId.isTyrrWarrior())
		{
            skill = SkillHolder.getInstance().getSkill(1929, 1);
		}
		else if (nclassId.isOthellRogue())
		{
            skill = SkillHolder.getInstance().getSkill(1931, 1);
		}
		else if (nclassId.isYulArcher())
		{
            skill = SkillHolder.getInstance().getSkill(1933, 1);
   
		}
		else if (nclassId.isFeohWizard())
		{
            skill = SkillHolder.getInstance().getSkill(1935, 1);
     
		}	
		else if (nclassId.isHatredVortex())
		{
            skill = SkillHolder.getInstance().getSkill(30602, 1);
          
		}	
		else if (nclassId.isSaihaSeer())
		{
            skill = SkillHolder.getInstance().getSkill(30605, 1);

		}			
        return skill;
    }

    private Skill getManaHealSkill(Player player) 
	{
		Skill skillValue = null;
		for(SkillEntry skillEntry : player.getAllSkills())
		{	
            final Skill skillNext = skillEntry.getTemplate();
            switch (skillNext.getId()) 
			{
                case 1013:
                case 11064: 
                case 11264:
                case 11760: 				
				{
                    skillValue = skillNext;
                    continue;
                }
            }			
        }
        return skillValue;
    }	
	
    private Skill getImpactShieldSkill(Player player) 
	{
		Skill skillValue = null;
		for(SkillEntry skillEntry : player.getAllSkills())
		{	
            final Skill skillNext = skillEntry.getTemplate();
            switch (skillNext.getId()) 
			{
                case 92:
                case 10008: 
                case 10009:
                case 10020: 
                case 10021: 				
                case 10045: 	
                case 10046:
                case 10047: 
                case 10048:
                case 10049: 	
                case 10050: 
                case 10059: 				
				{
                    skillValue = skillNext;
                    continue;
                }
            }						
            if (skillNext.getId() == 92 || skillNext.getId() == 10008 || skillNext.getId() == 10009) 
			{
                skillValue = skillNext;
                break;
            }
        }
        return skillValue;
    }	

    private Skill getUltimateDefenseSkill(Player player) 
	{
        final List<Skill> skills = new ArrayList<Skill>();
		Skill skillValue = null;
		for(SkillEntry skillEntry : player.getAllSkills())
		{	
            final Skill skillNext = skillEntry.getTemplate();
            switch (skillNext.getId()) 
			{
                case 110: 
				case 10017:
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
        Skill skill_18 = null;
        Skill skill_19 = null;
		for(SkillEntry skillEntry : player.getAllSkills())
		{	
            final Skill skillNext = skillEntry.getTemplate();
            switch (skillNext.getId()) 
			{
                case 18: 
                case 10027: 			   
				{
                    skill_18 = skillNext;
					continue;
                }
                case 10026:				
                case 28:
				{
                    skill_19 = skillNext;
                    continue;
                }
            }
        }
        final List<NpcInstance> NPCs = player.getAroundNpc(200, 10);
        return (NPCs.size() > 1 && skill_18 != null) ? skill_18 : skill_19;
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
            if (!attackable || getCreatureTarget.isAlikeDead() || !getCreatureTarget.isVisible() || getCreatureTarget.isInvisible(player) || player.getDistance(getCreatureTarget) > 10000.0 || !GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), getCreatureTarget.getX(), getCreatureTarget.getY(), getCreatureTarget.getZ(), player.getGeoIndex())) 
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

    public void waitCP(final Player player) 
	{
        if (isPriest(player)) 
		{
            for (final Creature targetCharacter : player.getAroundCharacters(1000, 250)) 
			{
                if (targetCharacter.isPlayer()) 
				{
                    final Player tc = targetCharacter.getPlayer();
                    if (tc.getClan() == null || player.getClan() == null || !player.isClanMember(player, tc)) 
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
                    final Skill skillLh = this.getLifeHealSkill(player);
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
	
   private Skill getAwkenElementalSkills(final Player player) 
	{
        final List<Skill> awkenskills = new ArrayList<Skill>();
        final List<Skill> awken101skills = new ArrayList<Skill>();		
 		for(SkillEntry skillEntry : player.getAllSkills())
		{
            Skill skillNext = skillEntry.getTemplate();
            switch (skillNext.getId()) 
			{
                case 11256: 
                case 11257: 
                case 11258: 
                case 11320: 
                case 11321: 
                case 11322: 
                case 11329: 
                case 11330: 
                case 11331: 
                case 11338: 
                case 11339: 
                case 11340: 	
				{
                    awkenskills.add(skillNext);
					continue;
                }
                case 11369: 
                case 11370: 
                case 11371: 
                case 11372: 	
                case 11373: 
                case 11374: 			
				{
                    awken101skills.add(skillNext);
					continue;
                }				
	        }		
        }
        return (player.getLevel() > 100 ? Rnd.get(awken101skills) : (Rnd.get(awkenskills)));
    }		

    private Skill ElementalSkills(final Player player) 
	{
        final List<Skill> skills = new ArrayList<Skill>();
		for(SkillEntry skillEntry : player.getAllSkills())
		{	
            final Skill skillNext = skillEntry.getTemplate();
            if (skillNext.getSkillType() == Skill.SkillType.SUMMON) 
			{
                skills.add(skillNext);
            }
        }
        if (skills.isEmpty()) 
		{
            return null;
        }
        if (skills.size() > 1) 
		{
            return skills.get(Rnd.get(skills.size() - 2, skills.size() - 1));
        }
        return skills.get(0);
    }	

    private Skill getCPSkill(final Player player) 
	{
        Skill result = null;
		for(SkillEntry skillEntry : player.getAllSkills())
		{	
            final Skill skillNext = skillEntry.getTemplate();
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

	
    private void servitorUseSkill(Creature target) 
	{
        final Player activeChar = getActor();
		List<Skill> skills = new ArrayList<>();
        if (!activeChar.isDead()) 
		{
			for(Servitor servitor : activeChar.getServitors())
			{
				for (SkillEntry skillEntry : servitor.getAllSkills())
				{
					final Skill skill = skillEntry.getTemplate();
				    if (!skill.isPassive() && !skill.isToggle() && !skills.contains(skill))
					{
						skills.add(skill);
					}
				}
				
                if (!skills.isEmpty()) 
		    	{
                    final Skill skill = SkillHolder.getInstance().getSkill(Rnd.get(skills.size()), 1);
                    if (skill != null) 
			    	{
                        if (skill.getSkillType() == Skill.SkillType.BUFF && Rnd.chance(20)) 
				    	{
                            if (!servitor.isMoving) 
				    		{
                                servitor.moveToLocation(target.getLoc(), 200, true);
                            }
                            servitor.getAI().Cast(skill, servitor);
                        }
                        else 
				    	{
                            if (!servitor.isMoving) 
					    	{
                                servitor.moveToLocation(target.getLoc(), 200, true);
                            }
                            servitor.getAI().Cast(skill, target, false, false);
                        }
                    }
                    if (!servitor.isMoving) 
				    {
                        servitor.moveToLocation(target.getLoc(), 200, true);
                    }
                    servitor.getAI().Attack(target, false, false);
                }				
			}
        }
    }	
		
    private boolean isFakeCpOver(Player player) 
	{
        final Party party = player.getParty();
        if (party != null) 
		{
            for (Player member : party.getPartyMembers()) 
			{
                if (member != null && !member.isDead() && member.isInRange(player, 2000L) && member.getCurrentCp() < member.getMaxCp() - member.getMaxCp() / 10.0 && player.moveToLocation(member.getLocRnd(), 100, true)) 
				{
                    return true;
                }
            }
        }
        if (player.getClan() != null) 
		{
            for (Creature targetCharacter : getActor().getAroundCharacters(1000, 250)) 
			{
                if (targetCharacter.isPlayer()) 
				{
                    final Player tc = targetCharacter.getPlayer();
                    if (tc.getClan() != null && player.getClan() == tc.getClan() && !tc.isDead() && tc.getCurrentCp() < tc.getMaxCp() - tc.getMaxCp() / 10.0) 
					{
                        return true;
                    }
                    continue;
                }
            }
        }
        return false;
    }	
	
	
	private boolean checkAbnormal(Abnormal abnormal, Skill skill)
	{
		if(skill.getAbnormalTime() <= 0)
			return true;

		if(abnormal == null)
			return false;

		if(!skill.hasEffects(EffectUseType.NORMAL))
			return false;

		if(abnormal.checkBlockedAbnormalType(skill.getAbnormalType()))
			return true;

		if(!AbnormalList.checkAbnormalType(abnormal.getSkill(), skill))
			return false;
		if(abnormal.getAbnormalLvl() < skill.getAbnormalLvl())
			return false;
		if(abnormal.getTimeLeft() > 10)
			return true;
		return false;
	}

	private Skill getRandomSkill(Player player, Creature target)
	{
		List<Skill> weakSkills = new ArrayList<Skill>();
		List<Skill> skills = new ArrayList<Skill>();
		for(SkillEntry skillEntry : player.getAllSkills())
		{
			Skill skill = skillEntry.getTemplate();
			if (!skill.isActive())
				continue;

			switch(skill.getId())
			{
				case 11030:
				case 30546:
				case 30547:
					continue;
				default:
					if(player.isSkillDisabled(skill))
						continue;

					if(!skill.checkCondition(player, target, false, false, true))
						continue;

					double chance = 0;

					switch(skill.getSkillType())
					{
						case DEBUFF:
						case PARALYZE:
						case ROOT:
						case STEAL_BUFF:
						case DOT:
						case AIEFFECTS:
						case CPDAM:
						case DELETE_HATE:
						case MDOT:
						case DECOY:
						case CHARGE:
						case POISON:
						case SLEEP:
						case CHARGE_SOUL:
						case DESTROY_SUMMON:
						case SHIFT_AGGRESSION:
						case DISCORD:
						case MANADAM:
						case MUTE:
							chance = 5;
							break;
						case DRAIN:
							chance = (5 + (100 - getActor().getCurrentCpPercents()) / 5) / (player.isMageClass() ? 1.0 : 3.0);
							break;
						case MDAM:
							chance = (!player.getClassId().isOfRace(Race.ORC)) && (player.isMageClass()) ? 100 : 5;
							break;
						case PDAM:
						case STUN:
						case LETHAL_SHOT:
							chance = 15;
							break;
					}

					switch (skill.getTargetType())
					{
						case TARGET_AURA:
						case TARGET_AREA:
						case TARGET_MULTIFACE:
						case TARGET_MULTIFACE_AURA:
							chance /= 10;
							break;
					}

					if(!Rnd.chance(chance))
						continue;

					if(skill.getMagicLevel() < player.getLevel() - 10)
						weakSkills.add(skill);
					else
						skills.add(skill);
			}
			continue;
		}
		if(skills.isEmpty())
			skills = weakSkills;

		return Rnd.get(skills);
	}
	
    private void RandomSkillSelfWait(Player player) 
	{
        if (Rnd.chance(5)) 
		{
            final List<Skill> buffs = getBuffSkill(player);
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
        return Rnd.chance(Config.FAKE_PLAYER_PVP_ATTACK) && !player.isInCtF() && !player.isInZone(Zone.ZoneType.peace_zone) && _lastSearchPvPPKTime + Config.PVPRND * 1000L < System.currentTimeMillis();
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
		if (targetPlayer == null) 
		{
	    	return false;
		}
        return targetPlayer.isPlayer() || (targetPlayer.isFakePlayer() && !targetPlayer.isAlikeDead() && targetPlayer.isVisible() && !targetPlayer.isInvisible(player) && player.getDistance(targetPlayer) <= 10000.0 && GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), target.getX(), target.getY(), target.getZ(), player.getGeoIndex()) && (targetPlayer.getClan() == null || player.getClan() == null || targetPlayer.getClan() != player.getClan()) && !player.isInParty());
    }
		
		
    private void AutomaticHeal(Player player) 
	{
        if (player.getCurrentMp() < (player.getMaxMp() / 2) && true) 
		{
           player.setCurrentMp(player.getMaxMp());
        }
		
        if (player.getCurrentHp() < (player.getMaxHp() / 2) && true) 
		{
            player.setCurrentHp(player.getMaxHp(), true, true);
        }
        if (player.getCurrentCp() < player.getMaxCp() / 2 && true) 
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
        Party party = player.getParty();
        if (party != null) 
	    {
            for (Player member : party.getPartyMembers()) 
		    {
                if (member != null && !member.isDead() && member.isInRange((GameObject)player, 2000L))
                {
                    if (member.getCurrentHp() < (member.getMaxHp() - member.getMaxHp() / 10)) 
					{
                       return true;
                    }
                }
            } 
        }
        if (player.getClan() != null) 
		{
            for (final Creature targetCharacter : this.getActor().getAroundCharacters(1000, 250)) 
			{
                if (targetCharacter.isPlayer()) 
				{
                    final Player tc = targetCharacter.getPlayer();
                    if (tc.getClan() != null && player.getClan() == tc.getClan() && !tc.isDead() && tc.getCurrentHp() < tc.getMaxHp() - tc.getMaxHp() / 10.0) 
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
        Party party = player.getParty();
        int i = 0;
        if (party != null) 
		{
            for (Player member : party.getPartyMembers()) 
			{
                if (member != null && !member.isDead() && member.isInRange((GameObject)player, 2000L))
                {
                    if (member.getCurrentHp() < (member.getMaxHp() - member.getMaxHp() / 10)) 
					{
                        i++;
                    }
                }
            } 
        }  
        return (i > 3);
    }

    private boolean isFakeManaDepleted(Player player) 
	{
        Party party = player.getParty();
        if (party != null) 
		{
            for (Player member : party.getPartyMembers()) 
			{
                if (member != null && 
                member.getCurrentMp() < (member.getMaxMp() / 2)) 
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
    
    private boolean isfakemember(final Player target) 
	{
        final Player Actor = getActor();
        final Party party = Actor.getParty();
        return party != null && party.containsMember(target);
    }

    public void resurrection(final Player player) 
	{
        if (player.getParty() != null) 
		{
            final List<Player> partyM = player.getParty().getPartyMembers();
            for (final Player m : partyM) 
			{
                if (m != null && m.isAlikeDead()) 
				{
                    final Skill skill = SkillHolder.getInstance().getSkill(1016, 9);
                    Cast(skill, m, false, false);
                    if (m.isFakePlayer()) 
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
                        m.restoreExp();
                        m.setCurrentCp(m.getMaxCp());
                        m.setCurrentHp(m.getMaxHp(), true);
                        m.setCurrentMp(m.getMaxMp());
                        m.broadcastPacket(new RevivePacket(m));
                        buffPlayer(m);
                        break;
                    }
                    continue;
                }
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
	
	@Override
	protected void onEvtAttacked(Creature attacker, Skill skill, int damage)
	{
		synchronized(this)
		{
			if(Rnd.chance(60))
			{
				if(tryRunOff(attacker))
					return;
			}
			if(damage > 0)
			{
				Player player = getActor();
				if(attacker.isNpc())
				{
					if(Rnd.chance(25))
					{
						player.setCurrentHp(player.getCurrentHp() + player.getMaxHp() / 5, true, true);
						player.setCurrentMp(player.getCurrentMp() + player.getMaxMp() / 5);
					}
				}

				double chance = 25;

				GameObject target = player.getTarget();
				if(target != null)
				{
					if(target == attacker)
						return;

					if(target instanceof Creature)
					{
						Creature creatureTarget = (Creature) target;
						if(creatureTarget.getAI().getAttackTarget() != player && creatureTarget.getAI().getCastTarget() != player)
							chance = 80;
						else
							chance = 5;
					}
					else
						return;
				}
				if(attacker.isPlayable())
					chance = 30;

				if(attacker.getLevel() - player.getLevel() >= 10)
					chance /= 5;

				if(Rnd.chance(chance))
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
		synchronized(this)
		{
			clearPlannedActions();
			clearCurrentFarmZone();

			startWait(2000, 15000);
			_plannedActions.add(new ReviveAction());
		}
	}

	@Override
	public void onLevelChange(Player player, int oldLvl, int newLvl)
	{
		synchronized(this)
		{
			if(player.isFakePlayer())
			{
				FakePlayerUtils.setProf(player);

				if(FakePlayerUtils.checkInventory(this))
					startWait(200, 5000);
			}
			if(player.getLevel() == Config.ALT_MAX_LEVEL)
				deleteFake(player);
		}
	}

	private static void deleteFake(Player player)
	{
		if(!player.isFakePlayer())
			return;

		int objectId = player.getObjectId();
		player.kick();
		CharacterDAO.getInstance().deleteCharByObjId(objectId);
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
	
    public Player getClanLeader() 
	{
        final Player player = getActor();
        Player result = null;
        for (Creature targetCharacter : player.getAroundCharacters(1000, 250)) 
		{
            if (targetCharacter.isPlayer())
			{
                final Player tc = targetCharacter.getPlayer();
                if (player.getClan().getLeader().getPlayer() != tc) 
				{
                    continue;
                }
                result = tc;
            }
        }
        return result;
    }		

	@Override
	public void onChatMessageReceive(Player player, ChatType type, String charName, String text)
	{
		if(type == ChatType.TELL)
			FakePlayerUtils.writeInPrivateChat(this, charName);
	}

	public void runImpl() throws Exception
	{
		Player actor = getActor();
		if(actor == null)
		{
			stopActionTask();
			return;
		}
		performNextAction(false);
	}

	private synchronized void startActionTask()
	{
		if(_actionTask == null)
			_actionTask = ThreadPoolManager.getInstance().scheduleAtFixedDelay(this, 500, 500);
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
	
    public void clanPledge(Player player) 
	{
        final List<String> clanName = FakePlayersTable.clanData();
        final List<String> currClanName = player.getAllClanNames();
        for (int i = 0; i < 15; ++i) 
		{
            final String name = Rnd.get(clanName);
            if (!currClanName.contains(name) && !player.isClanLeader()) 
			{
                final Clan clan = ClanTable.getInstance().createClan(player, name);
                if (clan != null) 
				{
                    player.sendPacket(clan.listAll());
                    player.sendPacket(new PledgeShowInfoUpdatePacket(clan));
                    player.updatePledgeRank();
                    player.broadcastCharInfo();
                }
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
    }

    private boolean isPriest(Player player) 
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
            case 179:
            case 180:
            case 181:		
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
            case 148:
            case 149:
            case 150:
            case 151:			
			{
                return true;
            }
            default: 
			{
                return false;
            }
        } 
    }

    private boolean ElementalMaster(Player player) 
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
            case 176:
            case 177:
            case 178:		
			{
                return true;
            }
            default: 
			{
                return false;
            }
        }
    }
    
    public void addTransformationEffect(final Player player, final int chance1, final int chance2) 
	{
        if (Rnd.chance(chance1) && !_isInTransformation) 
		{
            final int[] skills = { 8247, 8262, 21171 };
            final Skill buff = SkillHolder.getInstance().getSkill(Rnd.get(skills), 1);
            if (buff != null) 
			{
                buff.getEffects(player, player);
                _isInTransformation = true;
                return;
            }
        }
        if (Rnd.chance(chance2) && !_isInTransformation) 
		{
            final int[] skills = { 8263, 8264, 8265, 8244, 8246, 8247, 543, 544, 545, 546, 547, 548, 549, 550, 551, 552, 553, 554, 555, 556, 557, 558, 617, 618, 619, 656, 657, 658, 659, 660, 661, 662, 663, 664, 665, 666, 667, 668, 669, 670, 671 };
            final Skill buff = SkillHolder.getInstance().getSkill(Rnd.get(skills), 1);
            if (buff != null) 
			{
                buff.getEffects(player, player);
                _isInTransformation = true;
            }
        }
    }
	
    public void servitorEffects() 
	{
        final Player player = getActor();
        for(Servitor servitor : player.getServitors())
		{
			if (servitor.isDead()) 
		    {
                return;
            }
			
			for(Abnormal e : servitor.getAbnormalList())
			{
				final Skill skill = e.getSkill();
                if (skill == null) 
				{
                    continue;
                }
                if (skill.isMusic()) 
				{
                    skill.getEffects(servitor, servitor);
                }
                else if (skill.getId() == 1355 || skill.getId() == 1356 || skill.getId() == 1357 || skill.getId() == 1363 || skill.getId() == 1413 || skill.getId() == 1414) 
				{
                    skill.getEffects(servitor, servitor);
                }
                else 
				{
                    skill.getEffects(servitor, servitor);
                }							
			}						
		}
    }	
    
    public void addElvesEffect(final Player player, final int chance) 
	{
        if (Rnd.chance(chance) && !_isInElves) 
		{
            final int[] skills = { 3423, 3424, 3425, 8327, 21008, 21009, 21010, 21031, 21032, 21033, 21034, 21035, 21036, 21037, 21038, 21039, 21040, 21041, 21043, 21044, 21045, 21046, 21047, 21048, 21049, 21050, 21085, 21091, 21105, 21106, 21107, 21108, 21109, 21110, 21133, 21134, 21135, 21142, 21143, 21144, 21145, 21146, 21147, 21148, 21149, 21150, 21151, 21157, 21158, 21159, 21160, 21161, 21162, 21163, 21164, 21165, 21166, 21167, 21168, 21191, 21194, 21202, 21203, 21204, 21205, 21206, 21207, 21208, 21209, 21210, 21212, 21213, 21214, 21215, 21216, 21217, 21218, 21219, 21220, 21249, 21259, 3268, 3269, 3270, 3361, 8245, 8254, 8255, 8256, 8257, 8258, 8259, 8260, 8275, 8314, 8328, 8330, 8515, 8516, 8517, 8521, 21000, 21001, 21002, 21003, 21233, 21234 };
            final Skill skill = SkillHolder.getInstance().getSkill(Rnd.get(skills), 1);
            if (skill != null) 
			{
                Cast(skill, player, false, false);
                _isInElves = true;
            }
        }
    }
    
    public void removeTransformationEffect_Id(Player player) 
	{
        final List<Integer> skills = Arrays.asList(8247, 8262, 21171, 8263, 8264, 8265, 8244, 8246, 8247, 543, 544, 545, 546, 547, 548, 549, 550, 551, 552, 553, 554, 555, 556, 557, 558, 617, 618, 619, 656, 657, 658, 659, 660, 661, 662, 663, 664, 665, 666, 667, 668, 669, 670, 671);
        for(Abnormal e : player.getAbnormalList()) 
		{
            if (skills.contains(e.getSkill().getId())) 
		    {			
                e.exit();
                _isInTransformation = false;
                break;
			}
        }
          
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
}