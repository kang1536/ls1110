package jf.gameserver.model.actor.instances.player;

import java.util.Collection;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import jf.commons.time.cron.SchedulingPattern;
import jf.gameserver.Config;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.dao.AccountVariablesDAO;
import jf.gameserver.data.htm.HtmCache;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.ExShowScreenMessage;
import jf.gameserver.network.l2.s2c.ExShowScreenMessage.ScreenMessageAlign;
import jf.gameserver.utils.HtmlUtils;
import jf.gameserver.utils.ItemFunctions;
import jf.gameserver.utils.TimeUtils;

/**
 * @author Bonux
 **/
public class VIPGiftsReward
{
	private static final SchedulingPattern VIP_GIFT_DATE_PATTERN = TimeUtils.DAILY_DATE_PATTERN;
	private static final String VIP_GIFT_REWARD_INDEX_VAR = "@vip_gift_reward_index";
	private static final String VIP_GIFT_REWARD_DATE_VAR = "@vip_gift_date_index";

	protected final ReadWriteLock lock = new ReentrantReadWriteLock();
	protected final Lock readLock = lock.readLock();
	protected final Lock writeLock = lock.writeLock();

	private final Player _owner;

	private int _receivedRewardIndex = 0; // Индекс последней полученной награды.
	private int _nextRewardIndex = 0; // Индекс доступной к получению награды.

	private ScheduledFuture<?> _loginDelayTask = null;
	private ScheduledFuture<?> _getNextRewardIndexTask = null;

	public VIPGiftsReward(Player owner)
	{
		_owner = owner;
	}

	public void restore()
	{
		writeLock();
		try
		{
			if (!_owner.hasVIPAccount())
			{
				_owner.sendMessage("只有VIP账户角色才能领取礼物！");
				return;
			}

			int receiveTime = Integer.parseInt(AccountVariablesDAO.getInstance().select(_owner.getAccountName(), VIP_GIFT_REWARD_DATE_VAR, "0"));
			int index = 0;
			index = Integer.parseInt(AccountVariablesDAO.getInstance().select(_owner.getAccountName(), VIP_GIFT_REWARD_INDEX_VAR, "0"));

			_receivedRewardIndex = index;

			long nextRewardTime = VIP_GIFT_DATE_PATTERN.next(receiveTime * 1000L);
			if (nextRewardTime <= System.currentTimeMillis())
			{
				if (index >= 1)
				{
					_receivedRewardIndex = 0;
				}
				else
					index++;
			}

			_nextRewardIndex = index;
		}
		finally
		{
			writeUnlock();
		}
	}

	public int getReceivedRewardIndex()
	{
		readLock();
		try
		{
			return _receivedRewardIndex;
		}
		finally
		{
			readUnlock();
		}
	}

	public int getNextRewardIndex()
	{
		readLock();
		try
		{
			return _nextRewardIndex;
		}
		finally
		{
			readUnlock();
		}
	}

	public boolean isAvailable()
	{
		return getNextRewardIndex() > 0;
	}

	public boolean isReceived()
	{
		return getReceivedRewardIndex() == getNextRewardIndex();
	}

    //activeChar.getvipgiftRewards().receiveReward();
	public boolean receiveReward()
	{
		writeLock();
		try
		{
			if (!isAvailable())
				return false;

			if (isReceived())
			{
				_owner.sendMessage("无法再次获得VIP等级奖励！");
				return false;
			}

			if (_owner.isInventoryFull())
			{
				_owner.sendMessage("道具清单的重量/数量超过限制，因此无法领取出席奖励道具。");
				return false;
			}

			_receivedRewardIndex = getNextRewardIndex();

			AccountVariablesDAO.getInstance().insert(_owner.getAccountName(), VIP_GIFT_REWARD_INDEX_VAR, String.valueOf(getReceivedRewardIndex()));
			AccountVariablesDAO.getInstance().insert(_owner.getAccountName(), VIP_GIFT_REWARD_DATE_VAR, String.valueOf((int) (System.currentTimeMillis() / 1000)));
            getvipgifts(_owner);
			
		}
		finally
		{
			writeUnlock();
		}

		startTasks();
		return true;
	}

	public void onEnterWorld()
	{
		if (isAvailable() && !isReceived())
		{
			_owner.sendMessage("可领取VIP「" + _owner.getVIP().getLevel() + "」级奖励。请移步布告栏进行领取！");			
		}
	}

	public void getvipgifts(Player owner)
	{		
	    int vipLevel = owner.getVIP().getLevel();
	    switch (vipLevel)
		{  
			case 0:
			{
				break;
			}
			case 1:
			{
                ItemFunctions.addItem(owner, 29001, 1, true);
				break;
			}
			case 2:
			{
                ItemFunctions.addItem(owner, 29002, 1, true);
				break;
			}
            case 3:
			{
                ItemFunctions.addItem(owner, 29003, 1, true);
				break;
			}
			case 4:
			{
                ItemFunctions.addItem(owner, 29004, 1, true);
				break;
			}
			case 5:
			{
                ItemFunctions.addItem(owner, 29005, 1, true);				
			    break;
			}
			case 6:
			{
                ItemFunctions.addItem(owner, 29006, 1, true);
				break;
			}
			case 7:
			{
                ItemFunctions.addItem(owner, 29007, 1, true);
				break;
			}
			case 8:
			{
                ItemFunctions.addItem(owner, 29008, 1, true);
				break;
			}
			case 9:
			{
                ItemFunctions.addItem(owner, 29009, 1, true);
				break;
			}
			case 10:
			{
                ItemFunctions.addItem(owner, 29010, 1, true);
				break;
			}
		}	
    }			
	
	public void startTasks()
	{
		stopTasks();

		if (isAvailable())
		{
			if (!isReceived())
			{
				_owner.sendPacket(new ExShowScreenMessage("现在可领取VIP奖励！", 30000, ScreenMessageAlign.TOP_CENTER, true));
			}
			else
			{
				long nextRewardDelay = VIP_GIFT_DATE_PATTERN.next(System.currentTimeMillis()) - System.currentTimeMillis();
				_getNextRewardIndexTask = ThreadPoolManager.getInstance().schedule(() ->
				{
					restore();
					onEnterWorld();
				}, nextRewardDelay);
			}
		}
	}

	public void stopTasks()
	{
		if (_loginDelayTask != null)
		{
			_loginDelayTask.cancel(false);
			_loginDelayTask = null;
		}
		if (_getNextRewardIndexTask != null)
		{
			_getNextRewardIndexTask.cancel(false);
			_getNextRewardIndexTask = null;
		}
	}
	

	public final void writeLock()
	{
		writeLock.lock();
	}

	public final void writeUnlock()
	{
		writeLock.unlock();
	}

	public final void readLock()
	{
		readLock.lock();
	}

	public final void readUnlock()
	{
		readLock.unlock();
	}
}