package jf.gameserver.model.instances;

import java.sql.Connection;
import java.sql.PreparedStatement;

import jf.commons.dbutils.DbUtils;
import jf.gameserver.database.DatabaseFactory;
import jf.gameserver.model.Player;
import jf.gameserver.model.entity.olympiad.Olympiad;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.network.l2.s2c.PledgeShowInfoUpdate;
import jf.gameserver.network.l2.s2c.SkillList;
import jf.gameserver.network.l2.s2c.UserInfo;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.templates.npc.NpcTemplate;

/**
 * @author jkk
 */

@SuppressWarnings("serial")
public final class BetaNPCInstance extends NpcInstance
{
	public BetaNPCInstance(int objectId, NpcTemplate template)
	{
		super(objectId, template);
	}

	@Override
	public void onBypassFeedback(Player player, String command)
	{
		if(!canBypassCheck(player, this))
			return;

		if(command.equalsIgnoreCase("change_sex"))
		{
			Connection con = null;
			PreparedStatement offline = null;
			try
			{
				con = DatabaseFactory.getInstance().getConnection();
				offline = con.prepareStatement("UPDATE characters SET sex = ? WHERE obj_Id = ?");
				offline.setInt(1, player.getSex() == 1 ? 0 : 1);
				offline.setInt(2, player.getObjectId());
				offline.executeUpdate();
			}
			catch(Exception e)
			{
				e.printStackTrace();
				return;
			}
			finally
			{
				DbUtils.closeQuietly(con, offline);
			}
			
			player.changeSex();
			player.sendMessage("您的性别已更改");
		}
		else if(command.equalsIgnoreCase("add_clan_reputation"))
		{
			if (player.getClan() != null)
			{
				player.getClan().incReputation(10000, false, "BetaNpc");
				player.getClan().broadcastToOnlineMembers(new PledgeShowInfoUpdate(player.getClan()));
				player.sendMessage("获得10000血盟声望!");
			}
			else
				player.sendMessage("没有血盟，无法活动声望点!");
			
		}
		else if(command.equalsIgnoreCase("add_exp_sp"))
		{
			player.addExpAndSp(999999999, 999999999);
			player.addExpAndSp(999999999, 999999999);
			player.addExpAndSp(999999999, 999999999);
			player.addExpAndSp(999999999, 999999999);
		}
		else if(command.equalsIgnoreCase("add_fame"))
		{
			player.setFame(player.getFame() + 10000, "BetaNpc");
			player.sendPacket(new UserInfo(player));
			player.sendMessage("获得10.000 个人声望 !");
		}
		else if(command.equalsIgnoreCase("give_noblesse"))
		{
			if (!player.isNoble())
			{					
				Olympiad.addNoble(player.getPlayer());
				player.getPlayer().setNoble(true);
				player.getPlayer().updatePledgeClass();
				player.getPlayer().updateNobleSkills();
				player.getPlayer().sendPacket(new SkillList(player.getPlayer()));
				player.getPlayer().broadcastUserInfo(true);
				player.getInventory().addItem(7694, 1);
				player.sendMessage("祝贺你获得了贵族身份.");
				player.broadcastUserInfo(true);
			}
			else if (player.isNoble())
			{
				player.sendMessage("你已经是贵族了 !");
			}
		}
		else if(command.equalsIgnoreCase("give_hero"))
		{
			if (!player.isHero())
			{
				player.setHero(true);
				player.updatePledgeClass();
				player.addSkill(SkillTable.getInstance().getInfo(395, 1));
				player.addSkill(SkillTable.getInstance().getInfo(396, 1));
				player.addSkill(SkillTable.getInstance().getInfo(1374, 1));
				player.addSkill(SkillTable.getInstance().getInfo(1375, 1));
				player.addSkill(SkillTable.getInstance().getInfo(1376, 1));
				player.sendPacket(new SkillList(player));
				player.getPlayer().broadcastUserInfo(true);
				player.sendMessage("祝贺你获得了英雄等级.");
				player.broadcastUserInfo(true);
			}
			else if (player.isNoble())
			{
				player.sendMessage("你已经有英雄等级了 !");
			}
		}
		else
			super.onBypassFeedback(player, command);
	}
	
	@Override
	public boolean isNpc()
	{
		return true;
	}
}