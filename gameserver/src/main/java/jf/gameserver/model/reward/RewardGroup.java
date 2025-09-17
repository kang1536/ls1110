package jf.gameserver.model.reward;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jf.commons.math.SafeMath;
import jf.commons.util.Rnd;
import jf.gameserver.Config;
import jf.gameserver.model.Player;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.stats.Stats;

/**
 * @reworked by jfort
**/
public class RewardGroup implements Cloneable
{
	private double _chance;
	private boolean _isAdena = true; // Шанс фиксирован, растет только количество
	private boolean _isSealStone = true;	
	private boolean _notRate = false; // Рейты вообще не применяются
	private List<RewardData> _items = new ArrayList<RewardData>();

	public RewardGroup(double chance)
	{
		setChance(chance);
	}

	public boolean notRate()
	{
		return _notRate;
	}

	public void setNotRate(boolean notRate)
	{
		_notRate = notRate;
	}

	public double getChance()
	{
		return Config.ADENA_100_PERCENT && isAdena() ? RewardList.MAX_CHANCE : _chance;
	}

	public void setChance(double chance)
	{
		_chance = Math.min(chance, RewardList.MAX_CHANCE);
	}

	public boolean isAdena()
	{
		return _isAdena;
	}
	
	public boolean isSealStone()
	{
		return _isSealStone;
	}	

	public void setIsAdena(boolean isAdena)
	{
		_isAdena = isAdena;
	}

	public void addData(RewardData item)
	{
		if(!item.getItem().isAdena())
			_isAdena = false;
		if(!item.getItem().isSealStone())
			_isSealStone = false;			
		_items.add(item);
	}

	/**
	 * Возвращает список вещей
	 */
	public List<RewardData> getItems()
	{
		return _items;
	}

	/**
	 * Возвращает полностью независимую копию группы
	 */
	@Override
	public RewardGroup clone()
	{
		RewardGroup ret = new RewardGroup(_chance);
		for(RewardData i : _items)
			ret.addData(i.clone());
		return ret;
	}

	/**
	 * Функция используется в основном механизме расчета дропа, выбирает одну/несколько вещей из группы, в зависимости от рейтов
	 * 
	 */
	public List<RewardItem> roll(RewardType type, Player player, double penaltyMod, double rateMod, NpcInstance npc)
	{
		switch(type)
		{
			case NOT_RATED_GROUPED:
			case NOT_RATED_NOT_GROUPED:
				return rollItems(penaltyMod, 1.0);
			case EVENT_GROUPED:
				// TODO: Дропать ли с РБ и миньонов?
				if(npc != null && npc.getReflection().isDefault() && !npc.isRaid() && (npc.getLeader() == null || !npc.getLeader().isRaid()))
					return rollItems(penaltyMod * player.getDropChanceMod() / Config.DROP_CHANCE_MODIFIER, player.getRateItems());
				return Collections.emptyList();
			case SWEEP:
				return rollItems(penaltyMod * player.getSpoilChanceMod(), Config.RATE_DROP_SPOIL * player.getRateSpoil() * rateMod);
			case RATED_GROUPED:
				if(isAdena())
					return rollAdena(penaltyMod, Config.RATE_DROP_ADENA * player.getRateAdena() * rateMod);
					
				if(isSealStone())
				{
					double sealStoneRate = Config.RATE_DROP_SEAL_STONE * player.getRateSealStone() * rateMod;
					return rollItems(penaltyMod, (npc != null ? npc.calcStat(Stats.RATE_SEALSTONE, sealStoneRate, player, null) : sealStoneRate));
				}
				
				if(npc != null)
				{
					return rollItems(penaltyMod * player.getDropChanceMod(), npc.calcStat(Stats.RATE_ITEMS, (npc.getRewardRate(player) * rateMod), player, null));
				}	
				
				return rollItems(penaltyMod * player.getDropChanceMod(), Config.RATE_DROP_ITEMS * player.getRateItems() * rateMod);
			default:
				return Collections.emptyList();
		}
	}

	private List<RewardItem> rollAdena(double mod, double rate)
	{
		if(notRate())
		{
			mod = Math.min(mod, 1.);
			rate = 1.;
		}

		if(mod > 0 && rate > 0)
		{
			if(getChance() > Rnd.get(RewardList.MAX_CHANCE))
			{
				List<RewardItem> rolledItems = new ArrayList<RewardItem>();
				for(RewardData data : getItems())
				{
					RewardItem item = data.rollAdena(mod, rate);
					if(item != null)
						rolledItems.add(item);
				}

				if(rolledItems.isEmpty())
					return Collections.emptyList();

				List<RewardItem> result = new ArrayList<RewardItem>();
				for(int i = 0; i < Config.MAX_DROP_ITEMS_FROM_ONE_GROUP; i++)
				{
					RewardItem rolledItem = Rnd.get(rolledItems);
					if(rolledItems.remove(rolledItem))
						result.add(rolledItem);

					if(rolledItems.isEmpty())
						break;
				}
				return result;
			}
		}
		return Collections.emptyList();
	}

	private List<RewardItem> rollItems(double mod, double rate)
	{
		if(notRate())
		{
			mod = Math.min(mod, 1.);
			rate = 1.;
		}

		if(mod > 0 && rate > 0)
		{
			double chance = getChance() * mod;
			if(chance > RewardList.MAX_CHANCE)
			{
				mod = (chance - RewardList.MAX_CHANCE) / getChance() + 1;
				chance = RewardList.MAX_CHANCE;
			}
			else
				mod = 1.;

			if(chance > 0)
			{
				int rolledCount = 0;
				int mult = (int) Math.ceil(rate);
				if(chance >= RewardList.MAX_CHANCE)
				{
					rolledCount = (int) rate;
					if(mult > rate)
					{
						if(chance * (rate - (mult - 1)) > Rnd.get(RewardList.MAX_CHANCE))
							rolledCount++;
					}
				}
				else
				{
					for(int n = 0; n < mult; n++) // TODO: Реально ли оптимизировать без цикла?
					{
						if(chance * Math.min(rate - n, 1.0) > Rnd.get(RewardList.MAX_CHANCE))
							rolledCount++;
					}
				}

				if(rolledCount > 0)
				{
					List<RewardItem> rolledItems = new ArrayList<RewardItem>();
					for(RewardData data : getItems())
					{
						RewardItem item = data.rollItem(mod, rolledCount);
						if(item != null)
							rolledItems.add(item);
					}

					if(rolledItems.isEmpty())
						return Collections.emptyList();

					List<RewardItem> result = new ArrayList<RewardItem>();
					for(int i = 0; i < Config.MAX_DROP_ITEMS_FROM_ONE_GROUP; i++)
					{
						RewardItem rolledItem = Rnd.get(rolledItems);
						if(rolledItems.remove(rolledItem))
							result.add(rolledItem);

						if(rolledItems.isEmpty())
							break;
					}
					return result;
				}
			}
		}
		return Collections.emptyList();
	}
}