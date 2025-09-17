package jf.gameserver.model.instances;

import java.util.List;

import jf.gameserver.ai.FakePCJoinOlympiad;
import jf.gameserver.Config;
import jf.gameserver.data.xml.holder.MultiSellHolder;
import jf.gameserver.model.Player;
import jf.gameserver.model.Party;
import jf.gameserver.model.entity.Hero;
import jf.gameserver.model.entity.olympiad.CompType;
import jf.gameserver.model.entity.olympiad.Olympiad;
import jf.gameserver.model.entity.olympiad.OlympiadDatabase;
import jf.gameserver.network.l2.components.NpcString;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.ExHeroList;
import jf.gameserver.network.l2.s2c.ExReceiveOlympiad;
import jf.gameserver.network.l2.s2c.ExShowScreenMessage;
import jf.gameserver.network.l2.s2c.NpcHtmlMessage;
import jf.gameserver.network.l2.s2c.SystemMessage2;
import jf.gameserver.templates.npc.NpcTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OlympiadManagerInstance extends NpcInstance
{
	private static final Logger _log = LoggerFactory.getLogger(OlympiadManagerInstance.class);

	public OlympiadManagerInstance(int objectId, NpcTemplate template)
	{
		super(objectId, template);
		if(Config.ENABLE_OLYMPIAD && template.npcId == 31688)
			Olympiad.addOlympiadNpc(this);
	}

	@Override
	public void onBypassFeedback(Player player, String command)
	{
		if(!canBypassCheck(player, this))
			return;

		if(checkForDominionWard(player))
			return;

		if(!Config.ENABLE_OLYMPIAD)
			return;

		if(command.startsWith("OlympiadNoble"))
		{
			if(!Config.ENABLE_OLYMPIAD)
				return;

			int val = Integer.parseInt(command.substring(14));
			NpcHtmlMessage html = new NpcHtmlMessage(player, this);

			switch(val)
			{
				case 1:
					Olympiad.unRegisterNoble(player);
					showChatWindow(player, 0);
					break;
				case 2:
					if(Olympiad.isRegistered(player))
						player.sendPacket(html.setFile(Olympiad.OLYMPIAD_HTML_PATH + "manager_noregister.htm"));
					else
						setRepHtml(player, html);
					break;
				case 4:
                    if (Olympiad.registerNoble(player, CompType.NON_CLASSED)) 
					{
                        final List<Player> players = FakePCJoinOlympiad.generateOlyContestants(false);
                        if (players != null) 
						{
                            for (int i = 0; i < 1; i++) 
							{
                                final Player noble = players.get(i);
                                if (FakePCJoinOlympiad.joinOlympiad(noble, null, CompType.NON_CLASSED)) 
								{
                                    player.sendPacket(new ExShowScreenMessage(NpcString.NONE, 5000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true, new String[] { "已在无职业限制的比赛名单内登记,稍候将移动到竞技场" }));
                                }
                                else 
								{
                                    player.sendPacket(new ExShowScreenMessage(NpcString.NONE, 5000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true, new String[] { "在无职业限制的比赛名单内匹配失败，稍候请重试..." }));
                                }
                            }
                        }
                        break;
                    }
					break;
				case 5:
                    if (Olympiad.registerNoble(player, CompType.CLASSED)) 
					{
                        boolean isOk = false;
                        final List<Player> players2 = FakePCJoinOlympiad.generateOlyContestants(false);
                        if (players2 != null) 
						{
                            for (final Player noble2 : players2) 
							{
                                if (noble2.getClassId().getId() == player.getClassId().getId() && FakePCJoinOlympiad.joinOlympiad(noble2, null, CompType.CLASSED)) 
								{
                                    player.sendPacket(new ExShowScreenMessage(NpcString.NONE, 5000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true, new String[] { "已在有职业限制的比赛名单内登记,稍候将移动到竞技场" }));
                                    isOk = true;
                                    break;
                                }
                            }
                        }
                        if (!isOk) 
						{
                            player.sendPacket(new ExShowScreenMessage(NpcString.NONE, 5000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true, new String[] { "在有职业限制的比赛名单内匹配失败,稍候请重试..." }));
                        }
                        break;
                    }
					break;
				case 6:
					int passes = Olympiad.getNoblessePasses(player);
					if(passes > 0)
					{
						if(Olympiad._period != 0)
						{
							player.sendMessage("您不能在奥运会验证期间交换积分");
							break;
						}
						player.getInventory().addItem(Config.ALT_OLY_COMP_RITEM, passes);
						player.sendPacket(SystemMessage2.obtainItems(Config.ALT_OLY_COMP_RITEM, passes, 0));
					}
					else
						player.sendPacket(html.setFile(Olympiad.OLYMPIAD_HTML_PATH + "manager_nopoints.htm"));
					break;
				case 7:
					MultiSellHolder.getInstance().SeparateAndSend(102, player, 0);
					break;
				case 9:
					MultiSellHolder.getInstance().SeparateAndSend(103, player, 0);
					break;
				case 10:
                    if (Olympiad.registerNoble(player, CompType.TEAM)) 
					{
                        for (Player member : player.getParty().getPartyMembers()) 
						{
                            if (member != player) 
							{
                                member.set_isOlympiad(true);
                                member.set_olympiadType(CompType.TEAM);
                            }
                        }
                        final List<Party> partyList = FakePCJoinOlympiad.generateOlyTeams(1);
                        if (partyList != null) 
						{
                            final Player leader = partyList.get(0).getPartyLeader();
                            if (FakePCJoinOlympiad.joinOlympiad(leader, partyList.get(0), CompType.TEAM)) 
							{
                                player.sendPacket(new ExShowScreenMessage(NpcString.NONE, 5000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true, new String[] { "登录到了无职业限制的比赛项目待机者名单中,稍候将移动到竞技场" }));
                            }
                            else 
							{
                                player.sendPacket(new ExShowScreenMessage(NpcString.NONE, 5000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true, new String[] { "在无职业限制的比赛项目待机者名单中匹配失败，稍候请重试..." }));
                            }
                        }
                        break;
                    }					
					break;
				default:
					_log.warn("Olympiad System: Couldnt send packet for request " + val);
					break;
			}
		}
		else if(command.startsWith("Olympiad"))
		{
			if(!Config.ENABLE_OLYMPIAD)
				return;
			int val = Integer.parseInt(command.substring(9, 10));

			NpcHtmlMessage reply = new NpcHtmlMessage(player, this);

			switch(val)
			{
				case 1:
					if(!Olympiad.inCompPeriod() || Olympiad.isOlympiadEnd())
					{
						player.sendPacket(SystemMsg.THE_GRAND_OLYMPIAD_GAMES_ARE_NOT_CURRENTLY_IN_PROGRESS);
						return;
					}
					player.sendPacket(new ExReceiveOlympiad.MatchList());
					break;
				case 2:
					// for example >> Olympiad 1_88
					int classId = Integer.parseInt(command.substring(11));
					if(classId >= 88)
					{
						reply.setFile(Olympiad.OLYMPIAD_HTML_PATH + "manager_ranking.htm");

						List<String> names = OlympiadDatabase.getClassLeaderBoard(classId);

						int index = 1;
						for(String name : names)
						{
							reply.replace("%place" + index + "%", String.valueOf(index));
							reply.replace("%rank" + index + "%", name);
							index++;
							if(index > 10)
								break;
						}
						for(; index <= 10; index++)
						{
							reply.replace("%place" + index + "%", "");
							reply.replace("%rank" + index + "%", "");
						}

						player.sendPacket(reply);
					}
					// TODO Send player each class rank
					break;
				case 3:
					if(!Config.ENABLE_OLYMPIAD_SPECTATING)
						break;
					Olympiad.addSpectator(Integer.parseInt(command.substring(11)), player);
					break;
				case 4:
					player.sendPacket(new ExHeroList());
					break;
				case 5:
					if(Hero.getInstance().isInactiveHero(player.getObjectId()))
					{
						Hero.getInstance().activateHero(player);
						reply.setFile(Olympiad.OLYMPIAD_HTML_PATH + "monument_give_hero.htm");
					}
					else
						reply.setFile(Olympiad.OLYMPIAD_HTML_PATH + "monument_dont_hero.htm");
					player.sendPacket(reply);
					break;
				default:
					_log.warn("Olympiad System: Couldnt send packet for request " + val);
					break;
			}
		}
		else
			super.onBypassFeedback(player, command);
	}
		
	private void setRepHtml(Player player, NpcHtmlMessage html)
	{
		html.setFile(Olympiad.OLYMPIAD_HTML_PATH + "manager_register.htm");
		int _month = Olympiad._currentCycle;
		int _week = Olympiad._weeklyCount;
		int _nobleCount = Olympiad._nobles.size();
		html.replace("%month%", String.valueOf(_month));
		html.replace("%weekmonth%", String.valueOf(_week));
		html.replace("%totalNoble%", String.valueOf(_nobleCount));
		player.sendPacket(html);
	}	
	@Override
	public void showChatWindow(Player player, int val, Object... arg)
	{
		if(checkForDominionWard(player))
			return;

		String fileName = Olympiad.OLYMPIAD_HTML_PATH;
		int npcId = getNpcId();
		switch(npcId)
		{
			case 31688: // Grand Olympiad Manager
				fileName += "manager";
				break;
			default: // Monument of Heroes
				fileName += "monument";
				break;
		}
		if(player.isNoble())
			fileName += "_n";
		if(val > 0)
			fileName += "-" + val;
		fileName += ".htm";
		player.sendPacket(new NpcHtmlMessage(player, this, fileName, val));
	}
}