package jf.gameserver.taskmanager;

import java.awt.Color;
import java.awt.event.KeyEvent;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;


import jf.gameserver.Config;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.ai.CtrlIntention;
import jf.gameserver.geodata.GeoEngine;
import jf.gameserver.model.base.Race;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Effect;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Skill;
import jf.gameserver.model.Party;
import jf.gameserver.model.Player;
import jf.gameserver.model.World;
import jf.gameserver.model.instances.GuardInstance;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.model.instances.MonsterInstance;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.network.l2.s2c.ActionFail;
import jf.gameserver.network.l2.s2c.ExServerPrimitive;
import jf.gameserver.network.l2.s2c.MyTargetSelected;
import jf.gameserver.network.l2.s2c.StatusUpdate;
import jf.gameserver.network.l2.s2c.ValidateLocation;
import jf.gameserver.taskmanager.AutoUseTaskManager;
import jf.gameserver.utils.ItemFunctions;
import jf.gameserver.utils.Location;
import jf.gameserver.utils.Util;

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
									
					            	if (player.getDistance3D(creature) > player.getPhysicalAttackRange())
						            {
                                        debugAutofarmRange(player, player.getLoc());									
				                    	Location loc = creature.getLoc();
										player.abortAttack(true, false);
				                    	player.moveToLocation(loc, 10, true);
	                                    player.getAI().setIntention(CtrlIntention.AI_INTENTION_ATTACK, creature);									
								    }
									else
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
							continue PICKUP;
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
						if ((leaderTarget != null) && (leaderTarget.isAttackable() || (leaderTarget.isPlayable() && !party.containsMember(leaderTarget.getPlayer()))))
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
		    		TARGET: for (Creature nearby : World.getAroundCharacters(player, range, 200))
		    		{
		    			// Skip unavailable creatures.
		      			if ((nearby == null) || nearby.isAlikeDead())
		    			{
		    				continue TARGET;
		    			}
			    		// Check creature target.
		    			if (player.getAutoPlaySettings().isRespectfulHunting() && (nearby.getTarget() != null) && (nearby.getTarget() != player && nearby.getTarget() != player.getServitor()))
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
							player.sendPacket(new MyTargetSelected(creature.getObjectId(), player.getLevel() - creature.getLevel()));
							player.sendPacket(creature.makeStatusUpdate(StatusUpdate.CUR_HP, StatusUpdate.MAX_HP));
							player.sendPacket(new ValidateLocation(creature), ActionFail.STATIC);
						}
						else
						{
							player.sendPacket(new MyTargetSelected(creature.getObjectId(), 0));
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
					return (creature.isMonster() && !creature.isTreasureBox()) || (creature.isPlayable() && creature.isAutoAttackable(player));
				}
				case 2: // Characters
				{
					return creature.isPlayable() && creature.isAutoAttackable(player);
				}
				case 3: // NPC
				{
					return creature.isNpc() && !creature.isRaid() && !creature.isMonster() && !creature.isInZonePeace();
				}			
				default: // Any Target
				{
					return (creature.isNpc() && !creature.isInZonePeace()) || (creature.isPlayable() && creature.isAutoAttackable(player));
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
				
				if (player.hasServitor())
				{
					player.getServitor().setFollowMode(true);
				}
				return;
			}
		}
	}
	
	private void debugAutofarmRange(Player player, Location loc)
	{
		final ExServerPrimitive packet = new ExServerPrimitive("AutoFarmRange", loc.getX(), loc.getY(), 65535 + loc.getZ());
		if (player.isAutoPlaying())
		{
			final int circleRadius = player.getAutoPlaySettings().isShortRange() ? 600 : 1400;
			for (int step = 0; step < 3; step++)
			{
				final int z = loc.getZ() + 10 + (step * 30);
				for (int degrees = 0; degrees < 360; degrees += 6)
				{
					final int x1 = (int) (loc.getX() - circleRadius * Math.sin(Math.toRadians(degrees)));
					final int y1 = (int) (loc.getY() + circleRadius * Math.cos(Math.toRadians(degrees)));
					final int x2 = (int) (loc.getX() - circleRadius * Math.sin(Math.toRadians(degrees + 6)));
					final int y2 = (int) (loc.getY() + circleRadius * Math.cos(Math.toRadians(degrees + 6)));
					packet.addLine(Color.GREEN, x1, y1, z, x2, y2, z);
				}
			}
		}
		else
		{
			packet.addPoint(Color.GREEN, loc.getX(), loc.getY(), Short.MIN_VALUE);
		}
		player.sendPacket(packet);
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
