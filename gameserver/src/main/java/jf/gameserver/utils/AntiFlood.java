package jf.gameserver.utils;

import gnu.trove.iterator.TIntLongIterator;
import gnu.trove.map.hash.TIntLongHashMap;

import org.apache.commons.lang3.StringUtils;

import jf.gameserver.Config;

public class AntiFlood
{
	private TIntLongHashMap _recentReceivers = new TIntLongHashMap();
	private long _lastSent = 0L;
	private String _lastText = StringUtils.EMPTY;

	private long _lastHeroTime;
	private long _lastTradeTime;
	private long _lastShoutTime;
	private long _lastLfcTime;

	private long _lastMailTime;
	
	private long _lastHeroServiceTime;

	public boolean canTrade(String text)
	{
		long currentMillis = System.currentTimeMillis();

		if (currentMillis - _lastTradeTime < 5000L)
			return false;

		_lastTradeTime = currentMillis;
		return true;
	}

	public boolean canShout(String text)
	{
		long currentMillis = System.currentTimeMillis();

		if (currentMillis - _lastShoutTime < 5000L)
			return false;

		_lastShoutTime = currentMillis;
		return true;
	}
	
	public boolean canHero(String text)
	{
		long currentMillis = System.currentTimeMillis();

		if (currentMillis - _lastHeroTime < Config.HERO_TIME_DELAY * 1000)
			return false;

		_lastHeroTime = currentMillis;
		return true;
	}

	public boolean canMail()
	{
		long currentMillis = System.currentTimeMillis();

		if (currentMillis - _lastMailTime < 10000L)
			return false;

		_lastMailTime = currentMillis;
		return true;
	}

	public boolean canTell(int charId, String text)
	{
		long currentMillis = System.currentTimeMillis();
		long lastSent;

		TIntLongIterator itr = _recentReceivers.iterator();

		int recent = 0;
		while(itr.hasNext())
		{
			itr.advance();
			lastSent = itr.value();
			if (currentMillis - lastSent < (text.equalsIgnoreCase(_lastText) ? 600000L : 60000L))
				recent++;
			else
				itr.remove();
		}

		lastSent = _recentReceivers.put(charId, currentMillis);

		long delay = 333L;
		if (recent > 3)
		{
			lastSent = _lastSent;
			delay =  (recent - 3) * 3333L;
		}

		_lastText = text;
		_lastSent = currentMillis;

		return currentMillis - lastSent > delay;
	}
	//impl for hero voice service
	public boolean canServiceHero()
	{
		long currentMillis = System.currentTimeMillis();

		if (currentMillis - _lastHeroServiceTime < Config.DELAY_HERO_CHAT_SERVICE*60000)
			return false;

		_lastHeroServiceTime = currentMillis;
		return true;
	}	
	
	public boolean canLfcChoose()
	{
		long currentMillis = System.currentTimeMillis();

		if (currentMillis - _lastLfcTime < 3*60000)
			return false;

		_lastLfcTime = currentMillis;
		return true;	
	}
}
