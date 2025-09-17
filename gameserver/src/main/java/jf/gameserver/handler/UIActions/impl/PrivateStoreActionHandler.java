package jf.gameserver.handler.UIActions.impl;

import jf.gameserver.handler.UIActions.IUIActionHandler;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.s2c.PrivateStoreManageListBuy;
import jf.gameserver.network.l2.s2c.PrivateStoreManageListSell;
import jf.gameserver.network.l2.s2c.RecipeShopManageList;
import jf.gameserver.utils.TradeHelper;

/**
 * @author Monithly
 */
public class PrivateStoreActionHandler implements IUIActionHandler
{
	private final int[] actions = {10, 28, 37, 51, 61};

	@Override
	public boolean useUIAction(final int idn, final Player activeChar, final boolean shift, final boolean ctrl)
	{
		switch(idn)
		{
			case 10: 
			case 61: 
			{
				if(activeChar.getSittingTask())
				{
					activeChar.sendActionFailed();
					return false;
				}
				if(activeChar.getTransformation() != 0)
				{
					activeChar.sendActionFailed();
					return false;
				}
				if(activeChar.isInStoreMode())
				{
					activeChar.setPrivateStoreType(Player.STORE_PRIVATE_NONE);
					activeChar.standUp();
					activeChar.broadcastCharInfo();
				}
				else if(!TradeHelper.checksIfCanOpenStore(activeChar, idn == 61 ? Player.STORE_PRIVATE_SELL_PACKAGE : Player.STORE_PRIVATE_SELL))
				{
					activeChar.sendActionFailed();
					return false;
				}
				activeChar.sendPacket(new PrivateStoreManageListSell(activeChar, idn == 61));
				break;
			}
			case 28: // Запрос на создание приватного магазина покупки
			{
				if(activeChar.getSittingTask())
				{
					activeChar.sendActionFailed();
					return false;
				}
				if(activeChar.getTransformation() != 0)
				{
					activeChar.sendActionFailed();
					return false;
				}
				if(activeChar.isInStoreMode())
				{
					activeChar.setPrivateStoreType(Player.STORE_PRIVATE_NONE);
					activeChar.standUp();
					activeChar.broadcastCharInfo();
				}
				else if(!TradeHelper.checksIfCanOpenStore(activeChar, Player.STORE_PRIVATE_BUY))
				{
					activeChar.sendActionFailed();
					return false;
				}
				activeChar.sendPacket(new PrivateStoreManageListBuy(activeChar));
				break;
			}
			case 37: // Создание магазина Dwarven Craft
			{
				if(activeChar.getSittingTask())
				{
					activeChar.sendActionFailed();
					return false;
				}
				if(activeChar.isInStoreMode())
				{
					activeChar.setPrivateStoreType(Player.STORE_PRIVATE_NONE);
					activeChar.standUp();
					activeChar.broadcastCharInfo();
				}
				else if(!TradeHelper.checksIfCanOpenStore(activeChar, Player.STORE_PRIVATE_MANUFACTURE))
				{
					activeChar.sendActionFailed();
					return false;
				}
				activeChar.sendPacket(new RecipeShopManageList(activeChar, true));
				break;
			}
			case 51: // Создание магазина Common Craft
			{
				if(activeChar.getSittingTask())
				{
					activeChar.sendActionFailed();
					return false;
				}
				if(activeChar.isInStoreMode())
				{
					activeChar.setPrivateStoreType(Player.STORE_PRIVATE_NONE);
					activeChar.standUp();
					activeChar.broadcastCharInfo();
				}
				else if(!TradeHelper.checksIfCanOpenStore(activeChar, Player.STORE_PRIVATE_MANUFACTURE))
				{
					activeChar.sendActionFailed();
					return false;
				}
				activeChar.sendPacket(new RecipeShopManageList(activeChar, false));
				break;
			}
		}

		return true;
	}

	@Override
	public int[] getActionList()
	{
		return actions;
	}
}
