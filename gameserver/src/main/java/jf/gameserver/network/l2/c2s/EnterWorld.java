package jf.gameserver.network.l2.c2s;

import java.util.Calendar;

import jf.commons.util.Rnd;

import org.apache.commons.lang3.tuple.Pair;
import jf.gameserver.Announcements;
import jf.gameserver.Config;
import jf.gameserver.dao.MailDAO;
import jf.gameserver.dao.CHeroDao;
import jf.gameserver.data.QuestHolder;
import jf.gameserver.data.string.StringsHolder;
import jf.gameserver.data.htm.HtmCache;
import jf.gameserver.data.xml.holder.ResidenceHolder;
import jf.gameserver.security.hwid.HwidEngine;
import jf.gameserver.security.hwid.HwidGamer;
import jf.gameserver.handler.action.PlayerAction;
import jf.gameserver.instancemanager.BotManager;
import jf.gameserver.instancemanager.CoupleManager;
import jf.gameserver.instancemanager.CursedWeaponsManager;
import jf.gameserver.instancemanager.L2cnManager;
import jf.gameserver.instancemanager.PetitionManager;
import jf.gameserver.instancemanager.PlayerMessageStack;
import jf.gameserver.listener.actor.player.OnAnswerListener;
import jf.gameserver.listener.actor.player.impl.ReviveAnswerListener;
import jf.gameserver.listener.hooks.ListenerHook;
import jf.gameserver.listener.hooks.ListenerHookType;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Effect;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Party;
import jf.gameserver.model.Player;
import jf.gameserver.model.Servitor;
import jf.gameserver.model.Skill;
import jf.gameserver.model.World;
import jf.gameserver.model.base.InvisibleType;
import jf.gameserver.model.entity.SevenSigns;
import jf.gameserver.model.entity.CCPHelpers.CCPSecondaryPassword;
import jf.gameserver.model.entity.events.impl.ClanHallAuctionEvent;
import jf.gameserver.model.entity.residence.ClanHall;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.mail.Mail;
import jf.gameserver.model.pledge.Clan;
import jf.gameserver.model.pledge.SubUnit;
import jf.gameserver.model.pledge.UnitMember;
import jf.gameserver.model.quest.Quest;
import jf.gameserver.network.l2.GameClient;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.ChangeWaitType;
import jf.gameserver.network.l2.s2c.ClientSetTime;
import jf.gameserver.network.l2.s2c.ConfirmDlg;
import jf.gameserver.network.l2.s2c.Die;
import jf.gameserver.network.l2.s2c.EtcStatusUpdate;
import jf.gameserver.network.l2.s2c.ExAutoSoulShot;
import jf.gameserver.network.l2.s2c.ExBR_PremiumState;
import jf.gameserver.network.l2.s2c.ExBasicActionList;
import jf.gameserver.network.l2.s2c.ExGoodsInventoryChangedNotify;
import jf.gameserver.network.l2.s2c.ExMPCCOpen;
import jf.gameserver.network.l2.s2c.ExNoticePostArrived;
import jf.gameserver.network.l2.s2c.ExNotifyPremiumItem;
import jf.gameserver.network.l2.s2c.ExPCCafePointInfo;
import jf.gameserver.network.l2.s2c.ExReceiveShowPostFriend;
import jf.gameserver.network.l2.s2c.ExSetCompassZoneCode;
import jf.gameserver.network.l2.s2c.ExShowScreenMessage;
import jf.gameserver.network.l2.s2c.ExShowScreenMessage.ScreenMessageAlign;
import jf.gameserver.network.l2.s2c.ExStorageMaxCount;
import jf.gameserver.network.l2.s2c.HennaInfo;
import jf.gameserver.network.l2.s2c.L2FriendList;
import jf.gameserver.network.l2.s2c.L2GameServerPacket;
import jf.gameserver.network.l2.s2c.MagicSkillLaunched;
import jf.gameserver.network.l2.s2c.MagicSkillUse;
import jf.gameserver.network.l2.s2c.NpcHtmlMessage;
import jf.gameserver.network.l2.s2c.PartySmallWindowAll;
import jf.gameserver.network.l2.s2c.PartySpelled;
import jf.gameserver.network.l2.s2c.PetInfo;
import jf.gameserver.network.l2.s2c.PledgeShowInfoUpdate;
import jf.gameserver.network.l2.s2c.PledgeShowMemberListUpdate;
import jf.gameserver.network.l2.s2c.PledgeSkillList;
import jf.gameserver.network.l2.s2c.PrivateStoreMsgBuy;
import jf.gameserver.network.l2.s2c.PrivateStoreMsgSell;
import jf.gameserver.network.l2.s2c.QuestList;
import jf.gameserver.network.l2.s2c.RecipeShopMsg;
import jf.gameserver.network.l2.s2c.RelationChanged;
import jf.gameserver.network.l2.s2c.Ride;
import jf.gameserver.network.l2.s2c.Say2;
import jf.gameserver.network.l2.s2c.SSQInfo;
import jf.gameserver.network.l2.s2c.ShortCutInit;
import jf.gameserver.network.l2.s2c.SkillCoolTime;
import jf.gameserver.network.l2.s2c.SkillList;
import jf.gameserver.network.l2.s2c.SystemMessage2;
import jf.gameserver.network.l2.components.ChatType;
import jf.gameserver.skills.AbnormalEffect;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.tables.OfflineBuffersTable;
import jf.gameserver.templates.item.ItemTemplate;
import jf.gameserver.utils.AdminFunctions;
import jf.gameserver.utils.HtmlUtils;
import jf.gameserver.utils.GameStats;
import jf.gameserver.utils.ItemFunctions;
import jf.gameserver.utils.Location;
import jf.gameserver.utils.TradeHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jf.gameserver.instancemanager.ReflectionManager;
import jf.gameserver.model.entity.Reflection;
import jf.gameserver.utils.Log;

public class EnterWorld extends L2GameClientPacket
{
	private static final Object _lock = new Object();

	private static final Logger _log = LoggerFactory.getLogger(EnterWorld.class);
	
	private static String[] announceMessage = new String[] { "兴致勃勃地跃入了天堂II世界！", "满怀期待地开启了天堂II冒险！", "欢欣鼓舞地迈入了天堂II的大门！", "兴高采烈地踏入了天堂II的奇幻世界！", "心花怒放地加入了天堂II的狂欢！", "喜滋滋地进入了天堂II的乐园！", "热情洋溢地投身到了天堂II当中！", "充满激情地开始了天堂II征程！", "神采飞扬地踏进了天堂II的战场！", "满怀憧憬地开启了天堂II之旅！", "乐滋滋地踏入了天堂II的天地！", "精神抖擞地加入了天堂II的角逐！", "兴致勃勃地投入了天堂II的怀抱！", "热情奔放地开始了天堂II探险！", "兴高采烈地跨入了天堂II的世界！", "喜气洋洋地进入了天堂II的乐园！", "兴趣盎然地开启了天堂II的大门！", "欢快地迈入了天堂II的奇幻之旅！", "热情似火地投入了天堂II当中！", "跃跃欲试地开始了天堂II挑战！", "热情高涨地迈进了天堂II的大门！", "兴致勃勃地融入了天堂II的世界！", "充满激情地投入了天堂II的怀抱！", "满怀热情地加入了天堂II的行列！", "心花怒放地迈入了天堂II的奇幻之门！", "兴致勃勃地踏入了天堂II的冒险之旅！", "满怀憧憬地迈入了天堂II的新世界！", "热情洋溢地加入了天堂II的狂欢！", "跃跃欲试地踏入了天堂II的战场！", "充满激情地开始了天堂II的冒险之旅！", "心潮澎湃地迈入了天堂II的乐园！", "兴高采烈地跨入了天堂II的奇幻之门！", "满怀期待地投入了天堂II的怀抱！", "喜气洋洋地参与了天堂II的角逐！", "精神抖擞地投入了天堂II的冒险！", "满心欢喜地加入了天堂II的行列！", "兴趣盎然地开启了天堂II的探索之旅！", "兴致勃勃地闯入了天堂II游戏秘境！", "满怀激动地开启了天堂II游戏探险之旅！", "带着浓厚兴趣踏入了天堂II游戏世界！", "欢欣鼓舞地迈入了天堂II游戏的绚丽舞台！", "满腔热血地投入了天堂II游戏的战斗！", "怀揣梦想地踏进了天堂II游戏的奇幻之门！", "热情如火地投入了天堂II游戏的狂潮！", "兴致勃勃地翻开了天堂II游戏的新篇章！", "怀揣着好奇心进入了天堂II游戏世界！", "激情四溢地加入了天堂II游戏的热血战场！", "迫不及待地迈入了天堂II游戏的魔法王国！", "热情洋溢地投入了天堂II游戏的冒险旅程！", "怀揣憧憬地跨入了天堂II游戏的梦幻之地！", "带着探险精神闯入了天堂II游戏世界！", "满心期待地踏入了天堂II游戏的未知领域！", "带着挑战欲望进入了天堂II游戏的大门！", "兴致勃勃地融入了天堂II游戏的精彩世界！", "怀揣着勇气开始了天堂II游戏的征程！", "热情奔放地投入了天堂II游戏的广阔天地！", "跃跃欲试地迈入了天堂II游戏的奇幻乐园！", "心潮起伏地开启了天堂II游戏的冒险之旅！", "怀揣着梦想投入了天堂II游戏的奇幻世界！", "热情高涨地参与了天堂II游戏的热血对决！", "带着冒险精神跨入了天堂II游戏的神秘之地！", "激情四溢地加入了天堂II游戏的战场风云！", "跃跃欲试地揭开了天堂II游戏的竞技序幕！", "怀揣着憧憬投入了天堂II游戏的梦幻乐园！", "带着探索欲望进入了天堂II游戏的广阔天地！", "兴致勃勃地融入了天堂II游戏的热血世界！", "热情如火地加入了天堂II游戏的竞技舞台！", "怀揣着勇气迈入了天堂II游戏的挑战之门！", "心潮澎湃地投入了天堂II游戏的奇幻旅程！", "满怀激情地参与了天堂II游戏的热血战场！", "带着好奇心踏入了天堂II游戏的神秘之地！", "兴致勃勃地揭开了天堂II游戏的冒险序幕！", "怀揣着憧憬跨入了天堂II游戏的梦幻乐园！", "带着挑战精神进入了天堂II游戏的广阔世界！", "跃跃欲试地加入了天堂II游戏的竞技风暴！", "满怀信心地投入了天堂II游戏的挑战旅程！", "兴致勃勃地迈入了天堂II游戏的奇幻战场！" };


	@Override
	protected void readImpl()
	{
		//readS(); - клиент всегда отправляет строку "narcasse"
	}

	@Override
	protected void runImpl()
	{
		GameClient client = getClient();
		Player activeChar = client.getActiveChar();

		if(activeChar == null)
		{
			client.closeNow(false);
			return;
		}

		int MyObjectId = activeChar.getObjectId();
		Long MyStoreId = activeChar.getStoredId();

		synchronized (_lock)//TODO [G1ta0] че это за хуйня, и почему она тут
		{
			for(Player cha : GameObjectsStorage.getAllPlayersForIterate())
			{
				if(MyStoreId.equals(cha.getStoredId()))
					continue;
				try
				{
					if(cha.getObjectId() == MyObjectId)
					{
						_log.warn("Double EnterWorld for char: " + activeChar.getName());
						cha.kick();
					}
				}
				catch(Exception e)
				{
					_log.error("", e);
				}
			}
		}
		
		if(GameObjectsStorage.getAllPlayers().size() >= Player.TUI)
		{
			activeChar.kick();
			return;
		}
		
		GameStats.incrementPlayerEnterGame();

		if(client != null && Config.ALLOW_HWID_ENGINE)
		{
			String HWID = client.getHWID();
			if(HWID != null)
			{
				String canILog = HwidEngine.getInstance().canILog(HWID);
				if(canILog == null)
					canILog = activeChar.getHwidLock() != null ? "Character is locked by HWID!" : HWID.equals(activeChar.getHwidLock()) ? null : null;
				if(canILog != null)
				{
					HwidEngine.getInstance().logFailedLogin(activeChar);
					activeChar.sendPacket(new ExShowScreenMessage(canILog, 30000, ExShowScreenMessage.ScreenMessageAlign.TOP_CENTER, true));
					client.closeNow(false);
					return;
				}
		  
				HwidGamer gamer = HwidEngine.getInstance().newPlayer(activeChar);
				activeChar.setHwidGamer(gamer);
				//gamer.logToPlayer(activeChar.getObjectId(), "Successfully logged to game!");
			}
		}

		onEnterWorld(activeChar);
	}

	public static void onEnterWorld(Player activeChar)
	{
		boolean first = activeChar.entering;
		
		if (!activeChar.isHero())
		{
			for (ItemInstance item : activeChar.getInventory().getItems())
				if (item.isHeroWeapon()) activeChar.getInventory().destroyItem(item);
			ItemFunctions.removeItem(activeChar, 6842, 1, true);
		}

		if (activeChar.getTitle().equals("*Away*"))
		{
			activeChar.setTitle(null);
			activeChar.setTitleColor(Player.DEFAULT_TITLE_COLOR, true);
		}

		if(first)
		{
			activeChar.setOnlineStatus(true);
			if(activeChar.getPlayerAccess().GodMode && !Config.SHOW_GM_LOGIN)
			{
				activeChar.setInvisibleType(InvisibleType.EFFECT);
				activeChar.startAbnormalEffect(AbnormalEffect.STEALTH);
				activeChar.sendUserInfo(true);
				if (activeChar.isGM())
				{
					World.removeObjectFromPlayers(activeChar);
				}
			} 
						
			activeChar.setNonAggroTime(Long.MAX_VALUE);
			activeChar.setNonPvpTime(System.currentTimeMillis() + Config.NONPVP_TIME_ONTELEPORT);

			activeChar.spawnMe();
			activeChar.setPendingOlyEnd(false);
			activeChar.setPendingLfcEnd(false);
			
			if(activeChar.getVar("lfcfirst") == null)
			{
				activeChar.setVar("lfcNotes", "on", -1);
				activeChar.setVar("lfcfirst", "on", -1);
			}
			if(activeChar.isInStoreMode() && !activeChar.isInBuffStore())
				if(!TradeHelper.checksIfCanOpenStore(activeChar, activeChar.getPrivateStoreType()))
				{
					activeChar.setPrivateStoreType(Player.STORE_PRIVATE_NONE);
					activeChar.standUp();
					activeChar.broadcastCharInfo();
				}
			else if(activeChar.isInBuffStore())
			{
				activeChar.setPrivateStoreType(Player.STORE_PRIVATE_NONE);
				activeChar.standUp();
				activeChar.broadcastCharInfo();
			}
			
			activeChar.setRunning();
			activeChar.standUp();
			activeChar.startTimers();
			Log.LogEvent(activeChar.getName(), "EnterGame", "EnterGame", "char: "+activeChar.getName()+" entered into game");
		}
		

		activeChar.sendPacket(new ExBR_PremiumState(activeChar, activeChar.hasPremiumAccount()));

		activeChar.getMacroses().sendUpdate();
		activeChar.sendPacket(new SSQInfo(), new HennaInfo(activeChar));
		activeChar.sendItemList(false);
		activeChar.sendPacket(new ShortCutInit(activeChar), new SkillList(activeChar), new SkillCoolTime(activeChar));
		activeChar.sendPacket(SystemMsg.WELCOME_TO_THE_WORLD_OF_LINEAGE_II);
        Announcements.getInstance().announceToAll("玩家「" + activeChar.getName() + "」" + Rnd.get(announceMessage));
		Announcements.getInstance().showAnnouncements(activeChar);
		
	    if(Config.ENABLE_TSET_GAME_MODE  && activeChar.getVar("firstsetpp") == null)
	    {
	    	activeChar.addPremiumPoints(4000);
	    	//activeChar.sendMessage("当前游戏处于内侧阶段，管理员大大为感谢大家的参与，特赠送每个登录角色4000商城点卷，请尽情购物吧！");
			Say2 cs = new Say2(0, ChatType.TELL, "信息管理员", "当前游戏处于内侧阶段，为感谢大家的参与，特赠送每个首次登录角色4000商城点卷，请尽情购物吧！");
			activeChar.sendPacket(cs);
			activeChar.setVar("firstsetpp", "on", -1);
        }						
		
		if(first)
			activeChar.getListeners().onEnter();

		SevenSigns.getInstance().sendCurrentPeriodMsg(activeChar);

		if(first && activeChar.getCreateTime() > 0)
		{
			Calendar create = Calendar.getInstance();
			create.setTimeInMillis(activeChar.getCreateTime());
			Calendar now = Calendar.getInstance();

			int day = create.get(Calendar.DAY_OF_MONTH);
			if(create.get(Calendar.MONTH) == Calendar.FEBRUARY && day == 29)
				day = 28;

			int myBirthdayReceiveYear = activeChar.getVarInt(Player.MY_BIRTHDAY_RECEIVE_YEAR, 0);
			if(create.get(Calendar.MONTH) == now.get(Calendar.MONTH) && create.get(Calendar.DAY_OF_MONTH) == day)
			{
				if((myBirthdayReceiveYear == 0 && create.get(Calendar.YEAR) != now.get(Calendar.YEAR)) || myBirthdayReceiveYear > 0 && myBirthdayReceiveYear != now.get(Calendar.YEAR))
				{
					Mail mail = new Mail();
					mail.setSenderId(1);
					mail.setSenderName(StringsHolder.getInstance().getNotNull(activeChar, "birthday.npc"));
					mail.setReceiverId(activeChar.getObjectId());
					mail.setReceiverName(activeChar.getName());
					mail.setTopic(StringsHolder.getInstance().getNotNull(activeChar, "birthday.title"));
					mail.setBody(StringsHolder.getInstance().getNotNull(activeChar, "birthday.text"));

					ItemInstance item = ItemFunctions.createItem(21169);
					item.setLocation(ItemInstance.ItemLocation.MAIL);
					item.setCount(1L);
					item.save();

					mail.addAttachment(item);
					mail.setUnread(true);
					mail.setType(Mail.SenderType.BIRTHDAY);
					mail.setExpireTime(720 * 3600 + (int) (System.currentTimeMillis() / 1000L));
					mail.save();

					activeChar.setVar(Player.MY_BIRTHDAY_RECEIVE_YEAR, String.valueOf(now.get(Calendar.YEAR)), -1);
				}
			}
		}

		if(activeChar.getClan() != null)
		{
			notifyClanMembers(activeChar);

			activeChar.sendPacket(activeChar.getClan().listAll());
			activeChar.sendPacket(new PledgeShowInfoUpdate(activeChar.getClan()), new PledgeSkillList(activeChar.getClan()));
		}

		// engage and notify Partner
		if(first && Config.ALLOW_WEDDING)
		{
			CoupleManager.getInstance().engage(activeChar);
			CoupleManager.getInstance().notifyPartner(activeChar);
		}

		if(first)
		{
			activeChar.getFriendList().notifyFriends(true);
			loadTutorial(activeChar);
			activeChar.restoreDisableSkills();
		}

		activeChar.sendPacket(new L2FriendList(activeChar), new ExStorageMaxCount(activeChar), new QuestList(activeChar), new ExBasicActionList(activeChar), new EtcStatusUpdate(activeChar));

		activeChar.checkHpMessages(activeChar.getMaxHp(), activeChar.getCurrentHp());
		activeChar.checkDayNightMessages();
		if(Config.SHOW_HTML_WELCOME)
		{
			String html = HtmCache.getInstance().getHtml("welcome.htm", activeChar);
			NpcHtmlMessage msg = new NpcHtmlMessage(5);
			msg.setHtml(HtmlUtils.bbParse(html));
			activeChar.sendPacket(msg);
		}	
		if(Config.PETITIONING_ALLOWED)
			PetitionManager.getInstance().checkPetitionMessages(activeChar);

		if(!first)
		{
			if(activeChar.isCastingNow())
			{
				Creature castingTarget = activeChar.getCastingTarget();
				Skill castingSkill = activeChar.getCastingSkill();
				long animationEndTime = activeChar.getAnimationEndTime();
				if(castingSkill != null && castingTarget != null && castingTarget.isCreature() && activeChar.getAnimationEndTime() > 0)
					activeChar.sendPacket(new MagicSkillUse(activeChar, castingTarget, castingSkill.getId(), castingSkill.getLevel(), (int) (animationEndTime - System.currentTimeMillis()), 0));
			}

			if(activeChar.isInBoat())
				activeChar.sendPacket(activeChar.getBoat().getOnPacket(activeChar, activeChar.getInBoatPosition()));

			if(activeChar.isMoving || activeChar.isFollow)
				activeChar.sendPacket(activeChar.movePacket());

			if(activeChar.getMountNpcId() != 0)
				activeChar.sendPacket(new Ride(activeChar));

			if(activeChar.isFishing())
				activeChar.stopFishing();
		}

		activeChar.entering = false;
		activeChar.sendUserInfo(true);

		if(activeChar.isSitting())
			activeChar.sendPacket(new ChangeWaitType(activeChar, ChangeWaitType.WT_SITTING));
		if(activeChar.getPrivateStoreType() != Player.STORE_PRIVATE_NONE)
			if(activeChar.getPrivateStoreType() == Player.STORE_PRIVATE_BUY)
				activeChar.sendPacket(new PrivateStoreMsgBuy(activeChar));
			else if(activeChar.getPrivateStoreType() == Player.STORE_PRIVATE_SELL || activeChar.getPrivateStoreType() == Player.STORE_PRIVATE_SELL_PACKAGE)
				activeChar.sendPacket(new PrivateStoreMsgSell(activeChar));
			else if(activeChar.getPrivateStoreType() == Player.STORE_PRIVATE_MANUFACTURE)
				activeChar.sendPacket(new RecipeShopMsg(activeChar));

		if(activeChar.isDead())
			activeChar.sendPacket(new Die(activeChar));

		activeChar.unsetVar("offline");

        if(!activeChar.isJailed())
        {
        	if(activeChar.getNoChannel() ==0)
        	{
        		activeChar.setNoChannel(0);
        	}
        	else
        	{
        		activeChar.getNoChannelRemained();
        	}
        	activeChar.standUp();
        	activeChar.unblock();       	   
        }
        else 
        {
        	//activeChar.sitDown(null);
        	//activeChar.block();
        	activeChar.setNoChannel(-1);
        	activeChar.teleToLocation(Location.findPointToStay(activeChar, AdminFunctions.JAIL_SPAWN, 50, 200), ReflectionManager.JAIL);
        }
        
		// Just in case
		activeChar.sendActionFailed();
		PlayerAction.getInstance().useHandler(activeChar, PlayerAction.ActionType.PLAYER_ON_LOGIN);
		if(first && activeChar.isGM() && Config.SAVE_GM_EFFECTS && activeChar.getPlayerAccess().CanUseGMCommand)
		{
			//silence
			if(activeChar.getVarB("gm_silence"))
			{
				activeChar.setMessageRefusal(true);
				activeChar.sendPacket(SystemMsg.MESSAGE_REFUSAL_MODE);
			}
			//invul
			if(activeChar.getVarB("gm_invul"))
			{
				activeChar.setIsInvul(true);
				activeChar.startAbnormalEffect(AbnormalEffect.S_INVULNERABLE);
				activeChar.sendMessage(activeChar.getName() + " 处于无敌状态.");
			}
			//gmspeed
			try
			{
				int var_gmspeed = Integer.parseInt(activeChar.getVar("gm_gmspeed"));
				if(var_gmspeed >= 1 && var_gmspeed <= 4)
					activeChar.doCast(SkillTable.getInstance().getInfo(7029, var_gmspeed), activeChar, true);
			}
			catch(Exception E)
			{}
		}
		// Bot manager punishment
		if(Config.ALT_ENABLE_BOTREPORT)
			BotManager.getInstance().onEnter(activeChar);

		PlayerMessageStack.getInstance().CheckMessages(activeChar);
		
		if(activeChar.hasVIPAccount())
		{
			activeChar.getVIP().getTemplate().onAdd(activeChar);
		}
		else
		{
			activeChar.getVIP().getTemplate().onRemove(activeChar);
		}

		activeChar.getAttendanceRewards().onEnterWorld();
		activeChar.getVIPGiftsReward().onEnterWorld();		

		activeChar.sendPacket(ClientSetTime.STATIC, new ExSetCompassZoneCode(activeChar));

		Pair<Integer, OnAnswerListener> entry = activeChar.getAskListener(false);
		if(entry != null && entry.getValue() instanceof ReviveAnswerListener)
			activeChar.sendPacket(new ConfirmDlg(SystemMsg.C1_IS_MAKING_AN_ATTEMPT_TO_RESURRECT_YOU_IF_YOU_CHOOSE_THIS_PATH_S2_EXPERIENCE_WILL_BE_RETURNED_FOR_YOU, 0).addString("Other player").addString("some"));

		if(activeChar.isCursedWeaponEquipped())
		{
			CursedWeaponsManager cursedManagerInstance = CursedWeaponsManager.getInstance();
			cursedManagerInstance.getCursedWeapon(activeChar.getCursedWeaponEquippedId()).giveSkillAndUpdateStats();
			cursedManagerInstance.showUsageTime(activeChar, activeChar.getCursedWeaponEquippedId());
		}
		if(first)
		{
			activeChar.sendUserInfo();
			if (Config.BUFF_STORE_ENABLED)
			{
				OfflineBuffersTable.getInstance().onLogin(activeChar);
			}
		}
	
		if(!first)
		{
			//Персонаж вылетел во время просмотра
			if(activeChar.isInObserverMode())
			{
				if(activeChar.getObserverMode() == Player.OBSERVER_LEAVING)
					activeChar.returnFromObserverMode();
				
				else if(activeChar.getOlympiadObserveGame() != null)
					activeChar.leaveOlympiadObserverMode(true);
				else
					activeChar.leaveObserverMode();
			}
			else if(activeChar.isVisible())
				World.showObjectsToPlayer(activeChar);

			if(activeChar.getServitor() != null)
				activeChar.sendPacket(new PetInfo(activeChar.getServitor()));

			if(activeChar.isInParty())
			{
				Servitor member_servitor;
				//sends new member party window for all members
				//we do all actions before adding member to a list, this speeds things up a little
				activeChar.sendPacket(new PartySmallWindowAll(activeChar.getParty(), activeChar));

				for(Player member : activeChar.getParty().getPartyMembers())
					if(member != activeChar)
					{
						activeChar.sendPacket(new PartySpelled(member, true));
						if((member_servitor = member.getServitor()) != null)
							activeChar.sendPacket(new PartySpelled(member_servitor, true));

						activeChar.sendPacket(RelationChanged.update(activeChar, member, activeChar));
					}

				// Если партия уже в СС, то вновь прибывшем посылаем пакет открытия окна СС
				if(activeChar.getParty().isInCommandChannel())
					activeChar.sendPacket(ExMPCCOpen.STATIC);
			}

			for(int shotId : activeChar.getAutoSoulShot())
				activeChar.sendPacket(new ExAutoSoulShot(shotId, true));

			for(Effect e : activeChar.getEffectList().getAllFirstEffects())
				if(e.getSkill().isToggle())
					activeChar.sendPacket(new MagicSkillLaunched(activeChar.getObjectId(), e.getSkill().getId(), e.getSkill().getLevel(), activeChar));

			activeChar.broadcastCharInfo();
		}
		else
			activeChar.sendUserInfo(); // Отобразит права в клане

		activeChar.updateEffectIcons();
		activeChar.updateStats();

		if(Config.ALT_PCBANG_POINTS_ENABLED)
			activeChar.sendPacket(new ExPCCafePointInfo(activeChar, 0, 1, 2, 12));

		if(!activeChar.getPremiumItemList().isEmpty())
			activeChar.sendPacket(Config.GOODS_INVENTORY_ENABLED ? ExGoodsInventoryChangedNotify.STATIC : ExNotifyPremiumItem.STATIC);

        if (Config.ENABLE_RACESKILLS) 
		{
            L2cnManager.getInstance().getRaceSkill(activeChar);
        }		
		
        if (Config.ENABLE_RECALLSKILLS) 
		{
            L2cnManager.getInstance().getRecallSkill(activeChar);
        }	
		
		if(activeChar.getClassLevel() == 3 && Config.ENABLE_AURASKILLS)
		{
			L2cnManager.getInstance().getAuraSkill(activeChar);
		}			
		
    	if(Config.ENABLE_MADDSKILLS)
    	{
    		L2cnManager.getInstance().getmagicAddSkill(activeChar);
	    }		

		activeChar.sendVoteSystemInfo();
		activeChar.sendPacket(new ExReceiveShowPostFriend(activeChar));
		activeChar.getNevitSystem().onEnterWorld();

		checkNewMail(activeChar);
		if(!CHeroDao.isExpiredFor(activeChar.getObjectId()) && !activeChar.isHero())
		{
			activeChar.setHero(true);
			activeChar.updatePledgeClass();
			activeChar.addSkill(SkillTable.getInstance().getInfo(395, 1));
			activeChar.addSkill(SkillTable.getInstance().getInfo(396, 1));
			activeChar.addSkill(SkillTable.getInstance().getInfo(1374, 1));
			activeChar.addSkill(SkillTable.getInstance().getInfo(1375, 1));
			activeChar.addSkill(SkillTable.getInstance().getInfo(1376, 1));		
			activeChar.sendPacket(new SkillList(activeChar));
			activeChar.broadcastUserInfo(true);
		}
		else if(CHeroDao.isCustomHero(activeChar.getObjectId()))
		{
			activeChar.setHero(false);
			activeChar.updatePledgeClass();
			activeChar.removeSkill(SkillTable.getInstance().getInfo(395, 1));
			activeChar.removeSkill(SkillTable.getInstance().getInfo(396, 1));
			activeChar.removeSkill(SkillTable.getInstance().getInfo(1374, 1));
			activeChar.removeSkill(SkillTable.getInstance().getInfo(1375, 1));
			activeChar.removeSkill(SkillTable.getInstance().getInfo(1376, 1));
			CHeroDao.removeCustomHero(activeChar.getObjectId());	
			activeChar.sendPacket(new SkillList(activeChar));
			activeChar.broadcastUserInfo(true);			
		}

		activeChar.checkP2PPeriod();

		for(ListenerHook hook : ListenerHook.getGlobalListenerHooks(ListenerHookType.PLAYER_ENTER_GAME))
			hook.onPlayerEnterGame(activeChar);
	}

	private static void notifyClanMembers(Player activeChar)
	{
		Clan clan = activeChar.getClan();
		SubUnit subUnit = activeChar.getSubUnit();
		if(clan == null || subUnit == null)
			return;

		UnitMember member = subUnit.getUnitMember(activeChar.getObjectId());
		if(member == null)
			return;

		member.setPlayerInstance(activeChar, false);

		int sponsor = activeChar.getSponsor();
		int apprentice = activeChar.getApprentice();
		L2GameServerPacket msg = new SystemMessage2(SystemMsg.CLAN_MEMBER_S1_HAS_LOGGED_INTO_GAME).addName(activeChar);
		PledgeShowMemberListUpdate memberUpdate = new PledgeShowMemberListUpdate(activeChar);
		for(Player clanMember : clan.getOnlineMembers(activeChar.getObjectId()))
		{
			clanMember.sendPacket(memberUpdate);
			if(clanMember.getObjectId() == sponsor)
				clanMember.sendPacket(new SystemMessage2(SystemMsg.YOUR_APPRENTICE_C1_HAS_LOGGED_OUT).addName(activeChar));
			else if(clanMember.getObjectId() == apprentice)
				clanMember.sendPacket(new SystemMessage2(SystemMsg.YOUR_SPONSOR_C1_HAS_LOGGED_IN).addName(activeChar));
			else
				clanMember.sendPacket(msg);
		}
		
		activeChar.getClan().startNotifyClanEnterWorld(activeChar);

		if(!activeChar.isClanLeader())
			return;

		ClanHall clanHall = clan.getHasHideout() > 0 ? ResidenceHolder.getInstance().getResidence(ClanHall.class, clan.getHasHideout()) : null;
		if(clanHall == null || clanHall.getAuctionLength() != 0)
			return;

		if(clanHall.getSiegeEvent().getClass() != ClanHallAuctionEvent.class)
			return;

		if(clan.getWarehouse().getCountOf(ItemTemplate.ITEM_ID_ADENA) < clanHall.getRentalFee())
			activeChar.sendPacket(new SystemMessage2(SystemMsg.PAYMENT_FOR_YOUR_CLAN_HALL_HAS_NOT_BEEN_MADE_PLEASE_ME_PAYMENT_TO_YOUR_CLAN_WAREHOUSE_BY_S1_TOMORROW).addLong(clanHall.getRentalFee()));
	}

	private static void loadTutorial(Player player)
	{
		Quest q = QuestHolder.getInstance().getQuest(255);
		if(q != null)
		{
			player.processQuestEvent(q.getId(), "UC", null); //mandatory
			if(Config.ALLOW_SECOND_AUTH_CHECK && CCPSecondaryPassword.hasPassword(player))
				player.processQuestEvent(q.getId(), "CheckPass", null);
			else if(player.getLevel() == 1 || (Rnd.get(1, 10) == 1))
				if(Config.ALLOW_SECOND_AUTH_CHECK)
					player.processQuestEvent(q.getId(), "ProposePass", null);
			if(Config.ALLOW_SHOW_CHANGE_LOG)	
				player.processQuestEvent(q.getId(), "ShowChangeLog", null);	
		}
	}

	private static void checkNewMail(Player activeChar)
	{
		for(Mail mail : MailDAO.getInstance().getReceivedMailByOwnerId(activeChar.getObjectId()))
			if(mail.isUnread())
			{
				activeChar.sendPacket(ExNoticePostArrived.STATIC_FALSE);
				break;
			}
	}
}