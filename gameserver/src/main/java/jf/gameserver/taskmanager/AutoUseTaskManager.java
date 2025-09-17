package jf.gameserver.taskmanager;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import jf.gameserver.Config;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.handler.UIActions.IUIActionHandler;
import jf.gameserver.handler.UIActions.UIActionHandler;
import jf.gameserver.data.xml.holder.PetSkillHolder;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Effect;
import jf.gameserver.model.EffectList;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Player;
import jf.gameserver.model.Playable;
import jf.gameserver.model.Servitor;
import jf.gameserver.model.Skill;
import jf.gameserver.model.Skill.SkillType;
import jf.gameserver.model.actor.instances.player.ShortCut;
import jf.gameserver.model.actor.instances.player.Macro;
import jf.gameserver.model.instances.GuardInstance;
import jf.gameserver.model.instances.SummonInstance;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.network.l2.components.IStaticPacket;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.tables.PetSkillsTable;

/**
 * @author Mobius
 */
public class AutoUseTaskManager
{
	private static final Set<Set<Player>> POOLS = ConcurrentHashMap.newKeySet();
	private static final int POOL_SIZE = 300;
	private static final int TASK_DELAY = 300;
	private static final int REUSE_MARGIN_TIME = 3;
	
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
				
				if (player.isSitting() || player.isStunned() || player.isSleeping() || player.isParalyzed() || player.isMounted() || player.isAlikeDead() || (player.getTransformation() != 0 && player.isMounted()))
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
						
			    		final Skill skill = item.getTemplate().getFirstSkill();
				    	Creature target = skill.getAimingTarget(player, player);
				    	if (target == null)
				    	{
				    		target = player;
				     	}

				    	for (final Effect e : target.getEffectList().getAllEffects())
				      	{
				    		if (checkEffect(e, skill, 1) && !skill.isAbnormalInstant())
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
			            		final Skill skill = item.getTemplate().getFirstSkill();
				            	Creature target = skill.getAimingTarget(player, player);
				            	if (target == null)
				            	{
				         	    	target = player;
				            	}

				            	for (final Effect e : target.getEffectList().getAllEffects())
				            	{
				    		        if (checkEffect(e, skill, 1) && !skill.isAbnormalInstant())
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
						
						Skill skill = player.getKnownSkill(skillId.intValue());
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
						Skill skill = player.getKnownSkill(skillsId.intValue());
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
						if (target.isInZonePeace() || !(target.isAutoAttackable(player)))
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
						
						final Servitor summon = player.getServitor();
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
						Skill skill = PetSkillHolder.getInstance().getAvailableSkill(summon, skillsId.intValue());
						if (skill == null)
						{
							player.getAutoUseSettings().getAutoPetSkills().remove(skillsId);
							player.getAutoUseSettings().resetPetSkillOrder();
							break PET_SKILLS;
						}
						
                        final Creature target = skill.getAimingTarget(summon, player.getTarget());
						if (target == player)
						{
							break PET_SKILLS;
						}
						
						// Check bad skill target.
					    if ((target == null) || (target.isDead()))
						{
							break PET_SKILLS;
						}
						
						// Peace zone and auto attackable checks.
						if (target.isInZonePeace() || !target.isAutoAttackable(player))
						{
							break PET_SKILLS;
						}						
						
						// Do not attack guards.
						if (target instanceof GuardInstance)
						{
							final int targetMode = player.getAutoPlaySettings().getNextTargetMode();
							if ((targetMode != 3 /* NPC */) && (targetMode != 0 /* Any Target */))
							{
								break PET_SKILLS;
							}
						}
						
						if ((skill.getMpConsume() <= summon.getCurrentMp()) && ((skill.getHpConsume() + 1) < summon.getCurrentHp()))
						{
							summon.getAI().Cast(skill, target, true, false);
						}
						else
						{
							player.getAutoUseSettings().incrementPetSkillOrder();
						}
					}					
					
					ACTIONS: for (Integer actionId : player.getAutoUseSettings().getAutoActions())
					{												
						final IUIActionHandler actionHandler = UIActionHandler.getInstance().getUIActionHandler(actionId);
						if (actionHandler != null)
						{
							actionHandler.useUIAction(actionId, player, false, false);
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
			
		    for (final Effect e : playableTarget.getEffectList().getAllEffects())
			{
			    if (checkEffect(e, skill, 1))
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
				
			int itemConsume[] = skill.getItemConsume();
			if (itemConsume[0] > 0)
			{
				for(int i = 0; i < itemConsume.length; i++)
				{
					if(!player.consumeItem(skill.getItemConsumeId()[i], itemConsume[i]))
					{
						return false;           
					}	
                }					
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
	
	private boolean checkEffect(Effect ef, Skill skill, int minLeftTime)
	{
		if(ef == null || !ef.isInUse())
			return false;
		if(ef.getSkill().getId() == skill.getId())
		{
			if(ef.getSkill().getLevel() < skill.getLevel())
				return false;
		}
		else
		{
			if(!EffectList.checkStackType(ef.getTemplate(), skill.getEffectTemplates()[0])) // такого скилла нет
				return false;
			if(ef.getStackOrder() < skill.getEffectTemplates()[0]._stackOrder) // старый слабее
				return false;
		}
		if(ef.getTimeLeft() > minLeftTime) 
			return true;
		if(ef.getNext() != null) 
			return checkEffect(ef.getNext(), skill, minLeftTime);
		return false;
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
