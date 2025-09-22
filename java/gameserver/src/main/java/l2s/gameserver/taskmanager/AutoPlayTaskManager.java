package l2s.gameserver.taskmanager;

import java.awt.event.KeyEvent;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;


import l2s.gameserver.Config;
import l2s.gameserver.ThreadPoolManager;
import l2s.gameserver.ai.CtrlIntention;
import l2s.gameserver.geodata.GeoEngine;
import l2s.gameserver.model.base.Race;
import l2s.gameserver.model.Creature;
import l2s.gameserver.model.GameObject;
import l2s.gameserver.model.Skill;
import l2s.gameserver.model.Servitor;
import l2s.gameserver.model.Party;
import l2s.gameserver.model.Player;
import l2s.gameserver.model.World;
import l2s.gameserver.model.instances.GuardInstance;
import l2s.gameserver.model.instances.NpcInstance;
import l2s.gameserver.model.instances.MonsterInstance;
import l2s.gameserver.model.items.ItemInstance;
import l2s.gameserver.network.l2.s2c.ActionFailPacket;
import l2s.gameserver.network.l2.s2c.MyTargetSelectedPacket;
import l2s.gameserver.network.l2.s2c.StatusUpdatePacket;
import l2s.gameserver.network.l2.s2c.ValidateLocationPacket;
import l2s.gameserver.taskmanager.AutoUseTaskManager;
import l2s.gameserver.utils.ItemFunctions;
import l2s.gameserver.utils.Location;

/**
 * @author Mobius
 */
public class AutoPlayTaskManager
{
	private static final Set<Set<Player>> POOLS = ConcurrentHashMap.newKeySet();
	private static final int POOL_SIZE = 300;
	private static final int TASK_DELAY = 300;
	private static final Integer AUTO_ATTACK_ACTION = 2;
	
	protected AutoPlayTaskManager()
	{
	}
	
	private class AutoPlay implements Runnable
	{
		private final Set<Player> _players;
		
		public AutoPlay(Set<Player> players)
		{
			_players = players;
		}
		
		@Override
		public void run()
		{
			if (_players.isEmpty())
			{
				return;
			}
			
			PLAY: for (Player player : _players)
			{
				if (!player.isOnline() || player.isInOfflineMode() || !Config.ENABLE_AUTO_PLAY)
				{
					stopAutoPlay(player);
					continue PLAY;
				}
				
				if (player.isSitting() || player.isCastingNow())
				{
					continue PLAY;
				}
				
				// Next target mode.
				final int targetMode = player.getAutoPlaySettings().getNextTargetMode();
				
				// Skip thinking.
				final GameObject target = player.getTarget();
				if ((target != null) && target.isCreature())
				{
					final Creature creature = (Creature) target;
					if (creature.isAlikeDead() || !isTargetModeValid(targetMode, player, creature))
					{
						player.setTarget(null);
					}
					else if ((creature.getTarget() == player) || (creature.getTarget() == null))
					{
						// We take granted that mage classes do not auto hit.
						if (isMageCaster(player))
						{
							continue PLAY;
						}
						
						if (player.hasAI() && !player.isAttackingNow() && !player.isCastingNow() && !player.isMoving && !player.isActionsDisabled())
						{
							if (player.getAI().getIntention() != CtrlIntention.AI_INTENTION_ATTACK)
							{
								if (creature.isAutoAttackable(player))
								{
									// GeoEngine can see target check.
									if (!GeoEngine.canSeeTarget(player, creature, false))
									{
										player.setTarget(null);
										continue PLAY;
									}
									
									player.getAI().setIntention(CtrlIntention.AI_INTENTION_ATTACK, creature);
								}
							}
						}
						continue PLAY;
					}
				}
				
				// Pickup.
				if (player.getAutoPlaySettings().doPickup())
				{
					PICKUP: for (ItemInstance droppedItem : World.getAroundItems(player, 2000, 500))
					{
						// Check if item is reachable.
						if ((droppedItem == null) //
							|| (!droppedItem.isVisible() || !ItemFunctions.checkIfCanPickup(player, droppedItem) || (droppedItem.getDropTimeOwner() <= System.currentTimeMillis()) || !GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), droppedItem.getX(), droppedItem.getY(), droppedItem.getZ(), player.getGeoIndex()))) //			
						{
							continue PICKUP;
						}
						
						// Move to item.
						if (player.getDistance3D(droppedItem) > 70)
						{
							if (!player.isMoving)
							{
							    player.moveToLocation(droppedItem.getLoc(), 10, true);
								player.getAI().setIntention(CtrlIntention.AI_INTENTION_PICK_UP, droppedItem, null);
							}
							continue PLAY;
						}
						
						// Try to pick it up.
						if ((droppedItem.getOwnerId() == player.getObjectId()))
						{
							//player.doPickupItem(droppedItem);
							player.getAI().setIntention(CtrlIntention.AI_INTENTION_PICK_UP, droppedItem, null);
							continue PICKUP; // Avoid pickup being skipped.
						}
					}
				}
				
				// Find target.
				Creature creature = null;
				final Party party = player.getParty();
				final Player leader = party == null ? null : party.getPartyLeader();
				if (Config.ENABLE_AUTO_ASSIST && (party != null) && (leader != null) && (leader != player) && !leader.isDead())
				{
					if (leader.getDistance3D(player) < (Config.ALT_PARTY_DISTRIBUTION_RANGE * 2 /* 2? */))
					{
						final GameObject leaderTarget = leader.getTarget();
						if ((leaderTarget != null) && (leaderTarget.isAttackable(leader) || (leaderTarget.isPlayable() && !party.containsMember(leaderTarget.getPlayer()))))
						{
							creature = (Creature) leaderTarget;
						}
						else if ((player.getAI().getIntention() != CtrlIntention.AI_INTENTION_FOLLOW) && !player.isActionsDisabled())
						{
							player.getAI().setIntention(CtrlIntention.AI_INTENTION_FOLLOW, leader);
						}
					}
				}
				else
				{				
		    		double closestDistance = Double.MAX_VALUE;
		    		int range = player.getAutoPlaySettings().isShortRange() && (targetMode != 2 /* Characters */) ? 600 : 1400;
		    		TARGET: for (Creature nearby : World.getAroundCharacters(player,range, 200))
		    		{
		    			// Skip unavailable creatures.
		      			if ((nearby == null) || nearby.isAlikeDead())
		    			{
		    				continue TARGET;
		    			}
			    		// Check creature target.
		    			if (player.getAutoPlaySettings().isRespectfulHunting() && (nearby.getTarget() != null) && (nearby.getTarget() != player))
		    			{
		    				continue TARGET;
		    			}
		    			// Check next target mode.
		    			if (!isTargetModeValid(targetMode, player, nearby))
		    			{
		    				continue TARGET;
		    			}
	    				// Check if creature is reachable.
			    		if (GeoEngine.canSeeTarget(player, nearby, false)//
				    		&& GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), nearby.getX(), nearby.getY(), nearby.getZ(), player.getGeoIndex()))
			    		{
					    	final double monsterDistance = player.getDistance(nearby);
		    				if (monsterDistance < closestDistance)
		     				{
			    				creature = nearby;
			    				closestDistance = monsterDistance;						
				    		}
			    		}
		    		}
				}
				
				// New target was assigned.
				if (creature != null)
				{
					player.setTarget(creature);
					if(player.getTarget() == creature)
					{
						if(creature.isNpc())
						{
							player.sendPacket(new MyTargetSelectedPacket(creature.getObjectId(), player.getLevel() - creature.getLevel()));
	            			player.sendPacket(creature.makeStatusUpdate(null, StatusUpdatePacket.CUR_HP, StatusUpdatePacket.MAX_HP));
			            	player.sendPacket(new ValidateLocationPacket(creature), ActionFailPacket.STATIC);
						}
						else
						{
							player.sendPacket(new MyTargetSelectedPacket(creature.getObjectId(), 0));
						}
					}
					if (isMageCaster(player))
					{
						continue PLAY;
					}
					
                    player.getAI().setIntention(CtrlIntention.AI_INTENTION_ATTACK, creature);					
				}
			}
		}
		
		private boolean isMageCaster(Player player)
		{
			return player.isMageClass() && (player.getRace() != Race.ORC);
		}		
		
		private boolean isTargetModeValid(int mode, Player player, Creature creature)
		{
			switch (mode)
			{
				case 1: // Monster
				{
					return (creature.isMonster() && !creature.isInPeaceZone()) || (creature.isPlayable() && creature.isAutoAttackable(player));
				}
				case 2: // Characters
				{
					return creature.isPlayable() && creature.isAutoAttackable(player);
				}
				case 3: // NPC
				{
					return creature.isNpc() && !creature.isRaid() && !creature.isMonster() && !creature.isInPeaceZone();
				}			
				default: // Any Target
				{
					return (creature.isNpc() && !creature.isInPeaceZone()) || (creature.isPlayable() && creature.isAutoAttackable(player));
				}
			}
		}
	}
	
	public synchronized void doAutoPlay(Player player)
	{
		for (Set<Player> pool : POOLS)
		{
			if (pool.contains(player))
			{
				return;
			}
		}
		
		player.setAutoPlaying(true);
		
		for (Set<Player> pool : POOLS)
		{
			if (pool.size() < POOL_SIZE)
			{
				pool.add(player);
				return;
			}
		}
		
		final Set<Player> pool = ConcurrentHashMap.newKeySet(POOL_SIZE);
		pool.add(player);
		ThreadPoolManager.getInstance().scheduleAtFixedDelay(new AutoPlay(pool), TASK_DELAY, TASK_DELAY);
		POOLS.add(pool);
	}
	
	public void stopAutoPlay(Player player)
	{
		for (Set<Player> pool : POOLS)
		{
			if (pool.remove(player))
			{
				player.setAutoPlaying(false);

				for (final Servitor summon : player.getServitors())
				{
					summon.setFollowMode(true);
				}
				if (player.getPet() != null)
				{
					player.getPet().setFollowMode(true);
				}				

				return;
			}
		}
	}
		
	public static AutoPlayTaskManager getInstance()
	{
		return SingletonHolder.INSTANCE;
	}
	
	private static class SingletonHolder
	{
		protected static final AutoPlayTaskManager INSTANCE = new AutoPlayTaskManager();
	}
}
