package jf.gameserver.handler.admincommands.impl;

import jf.gameserver.Config;
import jf.gameserver.handler.admincommands.IAdminCommandHandler;
import jf.gameserver.model.Player;
import jf.gameserver.model.World;
import jf.gameserver.utils.ItemFunctions;

/**
 * @author KilRoy AddPoints Manipulation //addpoints count <target> DelPoints Manipulation //delpoints count <target>
 */
public class AdminPSPoints implements IAdminCommandHandler
{
	private static enum Commands
	{
		admin_addpoints, admin_delpoints
	}

	@Override
	public boolean useAdminCommand(Enum<?> comm, String[] wordList, String fullString, Player activeChar)
	{
		Commands command = (Commands) comm;

		if(!activeChar.getPlayerAccess().CanEditChar)
		{
			return false;
		}

		switch(command)
		{
			case admin_addpoints:
				try
				{
					String targetName = wordList[1];
					Player obj = World.getPlayer(targetName);
					if(obj != null && obj.isPlayer())
					{
                        int add = Integer.parseInt(wordList[2]);
                        obj.addPremiumPoints(add);
                        obj.sendMessage("获得" + add + "商城点卷！");							
					}
					else
					{
						activeChar.sendMessage("目标玩家 " + targetName + " 没有找到");
					}
				}
				catch(IndexOutOfBoundsException e)
				{
					activeChar.sendMessage("请指定一个名称.");
				}
				break;
			case admin_delpoints:
				try
				{
					String targetName = wordList[1];
					Player obj = World.getPlayer(targetName);
					if(obj != null && obj.isPlayer())
					{
                        int reduce = Integer.parseInt(wordList[2]);
	                    obj.rePremiumPoints(reduce);	
                        obj.sendMessage("管理员扣除你" + reduce + "商城点卷！");													
					}
					else
					{
						activeChar.sendMessage("玩家 " + targetName + " 没有找到");
					}
				}
				catch(IndexOutOfBoundsException e)
				{
					activeChar.sendMessage("请指定一个名称.");
				}
				break;
		}

		return true;
	}

	@Override
	public Enum<?>[] getAdminCommandEnum()
	{
		return Commands.values();
	}
}