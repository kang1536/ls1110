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
import jf.gameserver.data.xml.holder.AttendanceRewardHolder;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.ExShowScreenMessage;
import jf.gameserver.network.l2.s2c.ExShowScreenMessage.ScreenMessageAlign;
import jf.gameserver.network.l2.s2c.NpcHtmlMessage;
import jf.gameserver.templates.item.data.AttendanceRewardData;
import jf.gameserver.utils.HtmlUtils;
import jf.gameserver.utils.ItemFunctions;
import jf.gameserver.utils.TimeUtils;

/**
 * @author Bonux
 **/
public class AttendanceRewards
{
	private static final SchedulingPattern VIP_ATTENDANCE_DATE_PATTERN = TimeUtils.DAILY_DATE_PATTERN;
	private static final String VIP_ATTENDANCE_REWARD_INDEX_VAR = "@vip_attendance_reward_index";
	private static final String VIP_ATTENDANCE_REWARD_DATE_VAR = "@vip_attendance_date_index";
	private static final int AFTER_LOGIN_RECEIVE_REWARD_DELAY = 30; // In minutes.

	protected final ReadWriteLock lock = new ReentrantReadWriteLock();
	protected final Lock readLock = lock.readLock();
	protected final Lock writeLock = lock.writeLock();

	private final Player _owner;

	private int _receivedRewardIndex = 0; // Индекс последней полученной награды.
	private int _nextRewardIndex = 0; // Индекс доступной к получению награды.

	private ScheduledFuture<?> _loginDelayTask = null;
	private ScheduledFuture<?> _getNextRewardIndexTask = null;

	public AttendanceRewards(Player owner)
	{
		_owner = owner;
	}

	public void restore()
	{
		writeLock();
		try
		{
			if (!Config.VIP_ATTENDANCE_REWARDS_ENABLED)
				return;

			Collection<AttendanceRewardData> rewards = AttendanceRewardHolder.getInstance().getRewards(_owner.hasPremiumAccount());
			if (rewards.isEmpty())
				return;

			int receiveTime;
			if (Config.VIP_ATTENDANCE_REWARDS_REWARD_BY_ACCOUNT)
				receiveTime = Integer.parseInt(AccountVariablesDAO.getInstance().select(_owner.getAccountName(), VIP_ATTENDANCE_REWARD_DATE_VAR, "0"));
			else
				receiveTime = _owner.getVarInt(VIP_ATTENDANCE_REWARD_DATE_VAR, 0);

			int index = 0;
			if (Config.VIP_ATTENDANCE_REWARDS_REWARD_BY_ACCOUNT)
				index = Integer.parseInt(AccountVariablesDAO.getInstance().select(_owner.getAccountName(), VIP_ATTENDANCE_REWARD_INDEX_VAR, "0"));
			else
				index = _owner.getVarInt(VIP_ATTENDANCE_REWARD_INDEX_VAR, 0);

			index = Math.max(0, Math.min(index, rewards.size()));

			_receivedRewardIndex = index;

			long nextRewardTime = VIP_ATTENDANCE_DATE_PATTERN.next(receiveTime * 1000L);
			if (nextRewardTime <= System.currentTimeMillis())
			{
				if (index >= rewards.size())
				{
					_receivedRewardIndex = 0;
					index = 1;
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

    //activeChar.getAttendanceRewards().receiveReward();
	public boolean receiveReward()
	{
		writeLock();
		try
		{
			if (!isAvailable())
				return false;

			if (isReceived())
				return false;

			AttendanceRewardData reward = AttendanceRewardHolder.getInstance().getReward(getNextRewardIndex(), _owner.hasPremiumAccount());
			if (reward == null)
			{
				_owner.sendMessage("错过出席奖励领取时间，还没有领取的，可以在布告栏 > 进行 签到确认！");
				return false;
			}

			if (!_owner.hasPremiumAccount())
			{
				if (_loginDelayTask != null && !_loginDelayTask.isDone())
				{
					int receiveDelay = (int) _loginDelayTask.getDelay(TimeUnit.MINUTES) + 1;
					_owner.sendMessage("出席奖励需要登录游戏后，经过「" + AFTER_LOGIN_RECEIVE_REWARD_DELAY + "」分钟才能领取。剩余「" + receiveDelay + "」分钟。");
					return false;
				}
			}

			if (_owner.isInventoryFull())
			{
				_owner.sendMessage("道具清单的重量/数量超过限制，因此无法领取出席奖励道具。");
				return false;
			}

			_receivedRewardIndex = getNextRewardIndex();

			if (Config.VIP_ATTENDANCE_REWARDS_REWARD_BY_ACCOUNT)
			{
				AccountVariablesDAO.getInstance().insert(_owner.getAccountName(), VIP_ATTENDANCE_REWARD_INDEX_VAR, String.valueOf(getReceivedRewardIndex()));
				AccountVariablesDAO.getInstance().insert(_owner.getAccountName(), VIP_ATTENDANCE_REWARD_DATE_VAR, String.valueOf((int) (System.currentTimeMillis() / 1000)));
			}
			else
			{
				_owner.setVar(VIP_ATTENDANCE_REWARD_INDEX_VAR, String.valueOf(getReceivedRewardIndex()));
				_owner.setVar(VIP_ATTENDANCE_REWARD_DATE_VAR, String.valueOf((int) (System.currentTimeMillis() / 1000)));
			}
						
            int Index = getReceivedRewardIndex();
			if (!_owner.hasPremiumAccount())
               _owner.sendMessage("已成功领取「" + Index + "」日出席奖励。");			
			else
				_owner.sendMessage("已成功领取「" + Index + "」日活动出席奖励。");			

			ItemFunctions.addItem(_owner, reward.getId(), reward.getCount(), true);
		}
		finally
		{
			writeUnlock();
		}

		startTasks();
		return true;
	}

	public void sendRewardsList(boolean force)
	{
		if (isAvailable())
		{
			if (force || !isReceived())
			{
                sendRewardsHtml(_owner);
			}
		}
		else if (force)
			_owner.sendMessage("无法再次获得出席确认奖励！");
	}

	public void onEnterWorld()
	{
		if (isAvailable() && !isReceived())
		{
			sendRewardsHtml(_owner);
			int Index = getReceivedRewardIndex() + 1;
			if (!_owner.hasPremiumAccount())
				_owner.sendMessage("可领取「" + Index + "」日出席奖励。请移步布告栏进行出席确认！");		
			else
				_owner.sendMessage("可领取「" + Index + "」日活动出席奖励。请移步布告栏进行出席确认！");		
		}
	}

	public void startTasks()
	{
		stopTasks();

		if (isAvailable())
		{
			if (!isReceived())
			{
				long loginDelay = (_owner.getOnlineBeginTime() + (AFTER_LOGIN_RECEIVE_REWARD_DELAY * 60 * 1000)) - System.currentTimeMillis();
				if (loginDelay > 0)
				{
					_loginDelayTask = ThreadPoolManager.getInstance().schedule(() ->
					{
						_owner.sendPacket(new ExShowScreenMessage("现在可领取出席奖励！", 30000, ScreenMessageAlign.TOP_CENTER, true));
						_owner.sendMessage("可领取出席奖励,请移步布告栏进行出席确认，领取出席奖励！");	
					}, loginDelay);
				}
			}
			else
			{
				long nextRewardDelay = VIP_ATTENDANCE_DATE_PATTERN.next(System.currentTimeMillis()) - System.currentTimeMillis();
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
	
	public void sendRewardsHtml(Player owner)
	{
    	String html = HtmCache.getInstance().getHtml("attendanceindex.htm", owner);
		html = html.replace("%name%", owner.getAccountName());
		html = html.replace("%Step%", Integer.toString(getReceivedRewardIndex() + 1));
		NpcHtmlMessage msg = new NpcHtmlMessage(5);
		msg.setHtml(HtmlUtils.bbParse(html));
		owner.sendPacket(msg);
    }	

	public void onReceivePremiumAccount()
	{
		restore();
		startTasks();
	}

	public void onRemovePremiumAccount()
	{
		restore();
		startTasks();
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