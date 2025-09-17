package jf.gameserver.skills.skillclasses;

import java.util.List;

import jf.gameserver.Announcements;
import jf.gameserver.cache.Msg;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.entity.auction.AuctionManager;
import jf.gameserver.model.instances.MonsterInstance;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.reward.RewardItem;
import jf.gameserver.network.l2.s2c.SystemMessage;
import jf.gameserver.templates.StatsSet;
import jf.gameserver.utils.ItemFunctions;


public class Sweep extends Skill
{
	public Sweep(StatsSet set)
	{
		super(set);
	}

	@Override
	public boolean checkCondition(Creature activeChar, Creature target, boolean forceUse, boolean dontMove, boolean first)
	{
		if(isNotTargetAoE())
			return super.checkCondition(activeChar, target, forceUse, dontMove, first);

		if(target == null)
			return false;

		if(!target.isMonster() || !target.isDead())
		{
			activeChar.sendPacket(Msg.INVALID_TARGET);
			return false;
		}

		if(!((MonsterInstance) target).isSpoiled())
		{
			activeChar.sendPacket(Msg.SWEEPER_FAILED_TARGET_NOT_SPOILED);
			return false;
		}

		if(!((MonsterInstance) target).isSpoiled((Player) activeChar))
		{
			activeChar.sendPacket(Msg.THERE_ARE_NO_PRIORITY_RIGHTS_ON_A_SWEEPER);
			return false;
		}

		return super.checkCondition(activeChar, target, forceUse, dontMove, first);
	}

	@Override
	public void useSkill(Creature activeChar, List<Creature> targets)
	{
		if(!activeChar.isPlayer())
			return;

		Player player = (Player) activeChar;

		for(Creature targ : targets)
		{
			if(targ == null || !targ.isMonster() || !targ.isDead() || !((MonsterInstance) targ).isSpoiled())
				continue;

			MonsterInstance target = (MonsterInstance) targ;

			if(!target.isSpoiled(player))
			{
				activeChar.sendPacket(Msg.THERE_ARE_NO_PRIORITY_RIGHTS_ON_A_SWEEPER);
				continue;
			}

			List<RewardItem> items = target.takeSweep();

			if(items == null)
			{
				activeChar.getAI().setAttackTarget(null);
				target.endDecayTask();
				continue;
			}

			for(RewardItem item : items)
			{
				ItemInstance sweep = ItemFunctions.createItem(item.itemId);
				sweep.setCount(item.count);

				if(player.isInParty() && player.getParty().isDistributeSpoilLoot())
				{
					player.getParty().distributeItem(player, sweep, null);
					continue;
				}

				if(!player.getInventory().validateCapacity(sweep) || !player.getInventory().validateWeight(sweep))
				{
					sweep.dropToTheGround(player, target);
					continue;
				}

				player.getInventory().addItem(sweep);

                if (player.isFakePlayer()) 
                {
                    if ((player.isArmors(sweep) || player.isWeapons(sweep)) && player.isOverAlvl(sweep))
					{
                        if (sweep.getName().contains("基本型") || sweep.getReferencePrice() < 10000) 
				    	{
                            return;
                        }						
                        AuctionManager.getInstance().checkAndAddNewAuction(player, sweep, sweep.getCount(), sweep.getReferencePrice());
                        Announcements.getInstance().announceToAll("玩家 " + player.getName() + ",在世界交易平台出售 " + sweep.getName() + " 价格为" + sweep.getReferencePrice() + "金币,需要者请速购买.");
                    } 
                    
                    if (!player.isAdenas(sweep) && !player.isArrows(sweep) && !player.isOthers(sweep)) 
					{
                        ItemInstance[] arrayOfItemInstance = player.getInventory().getItems();
                        for (ItemInstance itemInstance1 : arrayOfItemInstance) 
						{
                            if (itemInstance1.getItemId() == sweep.getItemId() && itemInstance1.getCount() >= player.getRand(10, 50)) 
							{
                                AuctionManager.getInstance().checkAndAddNewAuction(player, itemInstance1, itemInstance1.getCount(), itemInstance1.getReferencePrice());
                                Announcements.getInstance().announceToAll("玩家 " + player.getName() + ",在世界交易平台出售 " + itemInstance1.getName() + itemInstance1.getCount() + "个,单价" + itemInstance1.getReferencePrice() + "金币,需要者请速购买.");
								break;
                            } 
                        } 
                    } 
                } 

				SystemMessage smsg;
				if(item.count == 1)
				{
					smsg = new SystemMessage(SystemMessage.YOU_HAVE_OBTAINED_S1);
					smsg.addItemName(item.itemId);
					player.sendPacket(smsg);
				}
				else
				{
					smsg = new SystemMessage(SystemMessage.YOU_HAVE_OBTAINED_S2_S1);
					smsg.addItemName(item.itemId);
					smsg.addNumber(item.count);
					player.sendPacket(smsg);
				}
				if(player.isInParty())
					if(item.count == 1)
					{
						smsg = new SystemMessage(SystemMessage.S1_HAS_OBTAINED_S2_BY_USING_SWEEPER);
						smsg.addName(player);
						smsg.addItemName(item.itemId);
						player.getParty().broadcastToPartyMembers(player, smsg);
					}
					else
					{
						smsg = new SystemMessage(SystemMessage.S1_HAS_OBTAINED_3_S2_S_BY_USING_SWEEPER);
						smsg.addName(player);
						smsg.addItemName(item.itemId);
						smsg.addNumber(item.count);
						player.getParty().broadcastToPartyMembers(player, smsg);
					}
			}

			activeChar.getAI().setAttackTarget(null);
			target.endDecayTask();
		}
	}
}