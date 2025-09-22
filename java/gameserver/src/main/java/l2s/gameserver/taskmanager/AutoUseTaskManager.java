package l2s.gameserver.taskmanager;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import l2s.gameserver.Config;
import l2s.gameserver.data.xml.ActionData;
import l2s.gameserver.ThreadPoolManager;
import l2s.gameserver.model.actor.instances.creature.Abnormal;
import l2s.gameserver.model.Creature;
import l2s.gameserver.model.GameObject;
import l2s.gameserver.model.Player;
import l2s.gameserver.model.Playable;
import l2s.gameserver.model.Servitor;
import l2s.gameserver.model.Skill;
import l2s.gameserver.model.Skill.SkillType;
import l2s.gameserver.model.instances.GuardInstance;
import l2s.gameserver.model.instances.SummonInstance;
import l2s.gameserver.model.items.ItemInstance;
import l2s.gameserver.network.l2.components.SystemMsg;
import l2s.gameserver.network.l2.c2s.RequestActionUse.Action;
import l2s.gameserver.skills.SkillEntry;
import l2s.gameserver.skills.SkillEntryType;
import l2s.gameserver.skills.EffectUseType;
import l2s.gameserver.utils.ItemFunctions;

/**
 * @author Mobius
 */
public class AutoUseTaskManager
{
	private static final Set<Set<Player>> POOLS = ConcurrentHashMap.newKeySet();
	private static final int POOL_SIZE = 300;
	private static final int TASK_DELAY = 300;
	private static final int REUSE_MARGIN_TIME = 3;
	private Action action;
	
	protected AutoUseTaskManager()
	{
	}
	
	private class AutoUse implements Runnable
	{
		private final Set<Player> _players;
		
		public AutoUse(Set<Player> players)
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
			
			for (Player player : _players)
			{
				if (!player.isOnline() || player.isInOfflineMode())
				{
					stopAutoUseTask(player);
					continue;
				}
				
				if (player.isSitting() || player.isStunned() || player.isSleeping() || player.isParalyzed() || player.isMounted() || player.isAlikeDead() || (player.isTransformed() && player.isMounted()))
				{
					continue;
				}
				
				final boolean isInPeaceZone = player.isInPeaceZone();
				
				if (!isInPeaceZone)
				{
					ITEMS: for (Integer itemId : player.getAutoUseSettings().getAutoSupplyItems())
					{
						if (player.isTeleporting())
						{
							break ITEMS;
						}
						
						final ItemInstance item = player.getInventory().getItemByItemId(itemId);
						if (item == null)
						{
							player.getAutoUseSettings().getAutoSupplyItems().remove(itemId);
							continue ITEMS;
						}
						
			    		final SkillEntry skillEntry = item.getTemplate().getFirstSkill();
					    final Skill skill = skillEntry.getTemplate();
				    	Creature target = skill.getAimingTarget(player, player);
				    	if (target == null)
				    	{
				    		target = player;
				     	}

			    		for (final Abnormal abnormal : target.getAbnormalList())
				    	{
					    	if (!abnormal.canReplaceAbnormal(skill, 1) && !skill.hasEffects(EffectUseType.NORMAL_INSTANT))
					    	{
						    	continue ITEMS;
						    }
					    }
				    	player.useItem(item, false, false);
					}
					
			    	if (Config.ENABLE_AUTO_POTION && (player.getCurrentHpPercents() < player.getAutoPlaySettings().getAutoPotionPercent()))
			    	{
			    		final int itemId = player.getAutoUseSettings().getAutoPotionItem();
				    	if (itemId > 0)
				    	{
				    		final ItemInstance item = player.getInventory().getItemByItemId(itemId);
				     		if (item == null)
				     		{
				     			player.getAutoUseSettings().setAutoPotionItem(0);
				    		}
				    		else
				    		{
			            		final SkillEntry skillEntry = item.getTemplate().getFirstSkill();
					            final Skill skill = skillEntry.getTemplate();
				            	Creature target = skill.getAimingTarget(player, player);
				            	if (target == null)
				            	{
				         	    	target = player;
				            	}
 
			            		for (final Abnormal abnormal : target.getAbnormalList())
			        	    	{
			        		    	if (!abnormal.canReplaceAbnormal(skill, 1) && !skill.hasEffects(EffectUseType.NORMAL_INSTANT))
				        	    	{
					        	    	continue;
						            }
					            }
				    	        player.useItem(item, false, false);
				       		}
			    		}
			    	}					

					BUFFS: for (Integer skillId : player.getAutoUseSettings().getAutoBuffs())
					{
						// Fixes start area issue.
						if (isInPeaceZone)
						{
							break BUFFS;
						}
						
						// Already casting.
						if (player.isCastingNow())
						{
							break BUFFS;
						}
						
						// Player is teleporting.
						if (player.isTeleporting())
						{
							break BUFFS;
						}
						
						final SkillEntry skillEntry = player.getKnownSkill(skillId.intValue());
						final Skill skill = skillEntry.getTemplate();
						if (skill == null)
						{
							player.getAutoUseSettings().getAutoBuffs().remove(skillId);
							continue BUFFS;
						}
						
				    	Creature target = skill.getAimingTarget(player, player.getTarget());
						if (canCastBuff(player, target, skill))
						{
							if ((target != null) && target.isPlayable() && (target.getPlayer().getPvpFlag() == 0) && (target.getPlayer().getKarma() <= 0))
							{
								player.getAI().Cast(skill, target, true, false);
							}
							else // Target self, cast and re-target.
							{
								final GameObject savedTarget = target;
								player.setTarget(player);
								player.getAI().Cast(skill, player, true, false);
								player.setTarget(savedTarget);
							}
						}						
					}

					// Continue when auto play is not enabled.
					if (!player.isAutoPlaying())
					{
						continue;
					}					
					
					SKILLS: 
					{
						// Already casting.
						if (player.isCastingNow())
						{
							break SKILLS;
						}
						
						// Player is teleporting.
						if (player.isTeleporting())
						{
							break SKILLS;
						}
						
						// Acquire next skill.
			
						final Integer skillsId = player.getAutoUseSettings().getNextSkillId();						
						final SkillEntry skillEntry = player.getKnownSkill(skillsId.intValue());
						final Skill skill = skillEntry.getTemplate();
						final Creature target = skill.getAimingTarget(player, player.getTarget());
						if (skill == null)
						{
							player.getAutoUseSettings().getAutoSkills().remove(skillsId);
							player.getAutoUseSettings().resetSkillOrder();
							break SKILLS;
						}
						
						if (target == player)
						{
							break SKILLS;
						}
						
						if (isInPeaceZone)
						{
							break SKILLS;
						}
						
						// Check bad skill target.
						if (target == null || target.isDead())
						{
							break SKILLS;
						}
						
						// Peace zone and auto attackable checks.
						if (target.isInPeaceZone() || !(target.isAutoAttackable(player)))
						{
							break SKILLS;
						}						
						
						// Do not attack guards.
						if (target instanceof GuardInstance)
						{
							final int targetMode = player.getAutoPlaySettings().getNextTargetMode();
							if ((targetMode != 3 /* NPC */) && (targetMode != 0 /* Any Target */))
							{
								break SKILLS;
							}
						}									
												
						if (canUseMagic(player, target, skill))
						{
							player.getAI().Cast(skill, target, true, false);							
						}
						else
						{
							player.getAutoUseSettings().incrementSkillOrder();
						}
					}
					
					PET_SKILLS:
					{
						if (!player.hasServitor())
						{
							continue;
						}
						
		            	for(Servitor summon : player.getServitors())
		            	{
				     		// Already casting.
				    		if (summon.isCastingNow())
				    		{
					    		break PET_SKILLS;
						    }
						
			    			// Player is teleporting.
					    	if (summon.isTeleporting())
					    	{
					    		break PET_SKILLS;
					     	}
								
					    	final Integer skillsId = player.getAutoUseSettings().getNextPetSkillId();	
				    		final SkillEntry skillEntry = summon.getKnownSkill(skillsId.intValue());
					    	final Skill skill = skillEntry.getTemplate();							
			    			if (skill == null)
					    	{
					    		player.getAutoUseSettings().getAutoPetSkills().remove(skillsId);
					    		player.getAutoUseSettings().resetPetSkillOrder();
					    		break PET_SKILLS;
					    	}				
						
                            final int actionId = ActionData.getInstance().getSkillActionId(skill.getId());
						    player.getAutoUseSettings().getAutoActions().add(actionId);
						}
					}
		
				}
			}
		}		
	
		private boolean canCastBuff(Player player, Creature target, Skill skill)
		{
			if ((target != null) && target.isCreature() && target.isAlikeDead() && (skill.getTargetType() != Skill.SkillTargetType.TARGET_SELF) && (skill.getTargetType() != Skill.SkillTargetType.TARGET_CORPSE) && (skill.getTargetType() != Skill.SkillTargetType.TARGET_CORPSE_PLAYER))
			{
				return false;
			}
			
			final Playable playableTarget = (target == null) || !target.isPlayable() || (skill.getTargetType() == Skill.SkillTargetType.TARGET_SELF) ? player : (Playable) target;
			if ((player != playableTarget) && (!player.isInRange(playableTarget.getLoc(), skill.getCastRange() + (skill.getCastRange() < 200 ? 400 : 500))))
			{
				return false;
			}
			
			if (!canUseMagic(player, playableTarget, skill))
			{
				return false;
			}
			
			for (final Abnormal abnormal : target.getAbnormalList())
			{
			    if (!abnormal.canReplaceAbnormal(skill, 1))
				{
					return false;
				}
		    }
           	return true;		
		}
		
		private boolean canUseMagic(Player player, Creature target, Skill skill)
		{
		    if (skill.getMpConsume() > player.getCurrentMp())
		    {
				return false;   
			}
			
		    if ((skill.getHpConsume() + 1) > player.getCurrentHp())	
			{
				return false;   
			}
			
			if ((skill.getItemConsumeId() > 0) && (skill.getItemConsume() > 0))
			{
				if (ItemFunctions.getItemCount(player, skill.getItemConsumeId()) >= skill.getItemConsume())
				{
			    	return true;
				}
				return false;
			}
			
			return !player.isSkillDisabled(skill) && skill.checkCondition(player, target, false, false, false);
		}
	}
	
	public synchronized void startAutoUseTask(Player player)
	{
		for (Set<Player> pool : POOLS)
		{
			if (pool.contains(player))
			{
				return;
			}
		}
		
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
		ThreadPoolManager.getInstance().scheduleAtFixedDelay(new AutoUse(pool), TASK_DELAY, TASK_DELAY);
		POOLS.add(pool);
	}
	
	public void stopAutoUseTask(Player player)
	{
		player.getAutoUseSettings().resetSkillOrder();
		if (player.getAutoUseSettings().isEmpty() || !player.isOnline() || player.isInOfflineMode())
		{
			for (Set<Player> pool : POOLS)
			{
				if (pool.remove(player))
				{
					return;
				}
			}
		}
	}
	
	public static AutoUseTaskManager getInstance()
	{
		return SingletonHolder.INSTANCE;
	}
	
	private static class SingletonHolder
	{
		protected static final AutoUseTaskManager INSTANCE = new AutoUseTaskManager();
	}
}
