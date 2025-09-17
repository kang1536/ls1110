package jf.gameserver.model.entity.CCPHelpers;

import jf.gameserver.Config;
import jf.gameserver.model.Player;
import jf.gameserver.model.Zone;
import jf.gameserver.model.Zone.ZoneType;
import jf.gameserver.model.entity.olympiad.Olympiad;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.scripts.Functions;

public class CCPOffline
{
	public static boolean setOfflineStore(Player activeChar)
	{
		if(!Config.SERVICES_OFFLINE_TRADE_ALLOW)
		{
			activeChar.sendMessage("This option is currently disabled!");
			return false;
		}
    
		if(activeChar.getOlympiadObserveGame() != null || activeChar.getOlympiadGame() != null || Olympiad.isRegisteredInComp(activeChar) || activeChar.getKarma() > 0)
		{
			activeChar.sendMessage("You cannot do it right now!");
			return false;
		}
    
		if(activeChar.getLevel() < Config.SERVICES_OFFLINE_TRADE_MIN_LEVEL)
		{
			activeChar.sendMessage("Your level is too low!");
			return false;
		}

		switch(Config.SERVICES_OFFLINE_TRADE_ALLOW_ZONE)
		{
			case 1:
				if(!activeChar.isInPeaceZone())
				{
					activeChar.sendMessage("You cannot set offline store in this area!");
					return false;
				}
				break;
			case 2:
				if(!activeChar.isInZone(Zone.ZoneType.offshore))
				{
					activeChar.sendMessage("You cannot set offline store in this area!");
					return false;
				}
				break;
		}
    
		if(!activeChar.isInStoreMode())
		{
			activeChar.sendMessage("You need to place Private Store first!");
			return false;
		}
    
		if(activeChar.getNoChannelRemained() > 0L)
		{
			activeChar.sendMessage("You cannot set offline store while having Chat Ban!");
			return false;
		}
    
		if(activeChar.isActionBlocked("open_private_store"))
		{
			activeChar.sendMessage("You cannot set offline store in this area!");
			return false;
		}
		if(Config.OFFLINE_ONLY_IF_PREMIUM && !activeChar.hasPremiumAccount())
		{
			activeChar.sendMessage("You cannot use this feature as long you don't have an active premium account!");
			return false;
		}		
		if(Config.SERVICES_OFFLINE_TRADE_PRICE > 0 && Config.SERVICES_OFFLINE_TRADE_PRICE_ITEM > 0)
		{
			if(Functions.getItemCount(activeChar, Config.SERVICES_OFFLINE_TRADE_PRICE_ITEM) < Config.SERVICES_OFFLINE_TRADE_PRICE)
			{
				Functions.show(new CustomMessage("voicedcommandhandlers.Offline.NotEnough", activeChar, new Object[0]).addItemName(Config.SERVICES_OFFLINE_TRADE_PRICE_ITEM).addNumber(Config.SERVICES_OFFLINE_TRADE_PRICE), activeChar);
				return false;
			}
			Functions.removeItem(activeChar, Config.SERVICES_OFFLINE_TRADE_PRICE_ITEM, Config.SERVICES_OFFLINE_TRADE_PRICE);
		}
		activeChar.offline();
		return true;
	}
}
