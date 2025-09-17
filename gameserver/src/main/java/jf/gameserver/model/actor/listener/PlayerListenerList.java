package jf.gameserver.model.actor.listener;

import jf.commons.listener.Listener;
import jf.gameserver.listener.actor.player.OnLevelChangeListener;
import jf.gameserver.listener.actor.player.OnEnchantItemListener;
import jf.gameserver.listener.actor.player.OnFishingListener;
import jf.gameserver.listener.actor.player.OnOlympiadFinishBattleListener;
import jf.gameserver.listener.actor.player.OnPlayerChatMessageReceive;
import jf.gameserver.listener.actor.player.OnPlayerClanInviteListener;
import jf.gameserver.listener.actor.player.OnPlayerClanLeaveListener;
import jf.gameserver.listener.actor.player.OnPlayerEnterListener;
import jf.gameserver.listener.actor.player.OnPlayerExitListener;
import jf.gameserver.listener.actor.player.OnPlayerPartyInviteListener;
import jf.gameserver.listener.actor.player.OnPlayerPartyLeaveListener;
import jf.gameserver.listener.actor.player.OnPurgeRewardListener;
import jf.gameserver.listener.actor.player.OnQuestFinishListener;
import jf.gameserver.listener.actor.player.OnTeleportListener;
import jf.gameserver.listener.actor.player.OnUseItemListener;
import jf.gameserver.model.Creature;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.Player;
import jf.gameserver.model.entity.Reflection;
import jf.gameserver.network.l2.components.ChatType;

/**
 * @author G1ta0
 */
public class PlayerListenerList extends CharListenerList
{
	public PlayerListenerList(Player actor)
	{
		super(actor);
	}

	@Override
	public Player getActor()
	{
		return (Player) actor;
	}

	public void onEnter()
	{
		if(!global.getListeners().isEmpty())
			for(Listener<Creature> listener : global.getListeners())
				if(OnPlayerEnterListener.class.isInstance(listener))
					((OnPlayerEnterListener) listener).onPlayerEnter(getActor());

		if(!getListeners().isEmpty())
			for(Listener<Creature> listener : getListeners())
				if(OnPlayerEnterListener.class.isInstance(listener))
					((OnPlayerEnterListener) listener).onPlayerEnter(getActor());
	}

	public void onExit()
	{
		if(!global.getListeners().isEmpty())
			for(Listener<Creature> listener : global.getListeners())
				if(OnPlayerExitListener.class.isInstance(listener))
					((OnPlayerExitListener) listener).onPlayerExit(getActor());

		if(!getListeners().isEmpty())
			for(Listener<Creature> listener : getListeners())
				if(OnPlayerExitListener.class.isInstance(listener))
					((OnPlayerExitListener) listener).onPlayerExit(getActor());
	}

	public void onTeleport(int x, int y, int z, Reflection reflection)
	{
		if(!global.getListeners().isEmpty())
			for(Listener<Creature> listener : global.getListeners())
				if(OnTeleportListener.class.isInstance(listener))
					((OnTeleportListener) listener).onTeleport(getActor(), x, y, z, reflection);

		if(!getListeners().isEmpty())
			for(Listener<Creature> listener : getListeners())
				if(OnTeleportListener.class.isInstance(listener))
					((OnTeleportListener) listener).onTeleport(getActor(), x, y, z, reflection);
	}

	public void onPartyInvite()
	{
		if(!global.getListeners().isEmpty())
			for(Listener<Creature> listener : global.getListeners())
				if(OnPlayerPartyInviteListener.class.isInstance(listener))
					((OnPlayerPartyInviteListener) listener).onPartyInvite(getActor());

		if(!getListeners().isEmpty())
			for(Listener<Creature> listener : getListeners())
				if(OnPlayerPartyInviteListener.class.isInstance(listener))
					((OnPlayerPartyInviteListener) listener).onPartyInvite(getActor());
	}

	public void onLevelChange(int oldLvl, int newLvl)
	{
		if(!global.getListeners().isEmpty())
			for(Listener<Creature> listener : global.getListeners())
				if(OnLevelChangeListener.class.isInstance(listener))
					((OnLevelChangeListener) listener).onLevelChange(getActor(), oldLvl, newLvl);

		if(!getListeners().isEmpty())
			for(Listener<Creature> listener : getListeners())
				if(OnLevelChangeListener.class.isInstance(listener))
					((OnLevelChangeListener) listener).onLevelChange(getActor(), oldLvl, newLvl);
	}

	public void onPartyLeave()
	{
		if(!global.getListeners().isEmpty())
			for(Listener<Creature> listener : global.getListeners())
				if(OnPlayerPartyLeaveListener.class.isInstance(listener))
					((OnPlayerPartyLeaveListener) listener).onPartyLeave(getActor());

		if(!getListeners().isEmpty())
			for(Listener<Creature> listener : getListeners())
				if(OnPlayerPartyLeaveListener.class.isInstance(listener))
					((OnPlayerPartyLeaveListener) listener).onPartyLeave(getActor());
	}

	public void onChatMessageReceive(ChatType type, String charName, String text)
	{
		if(!global.getListeners().isEmpty())
			for(Listener<Creature> listener : global.getListeners())
				if(OnPlayerChatMessageReceive.class.isInstance(listener))
					((OnPlayerChatMessageReceive) listener).onChatMessageReceive(getActor(), type, charName, text);

		if(!getListeners().isEmpty())
			for(Listener<Creature> listener : getListeners())
				if(OnPlayerChatMessageReceive.class.isInstance(listener))
					((OnPlayerChatMessageReceive) listener).onChatMessageReceive(getActor(), type, charName, text);
	}
	
	public void onFishing(boolean success)
	{
		if (!global.getListeners().isEmpty())
			for (Listener<Creature> listener : global.getListeners())
				if (OnFishingListener.class.isInstance(listener))
					((OnFishingListener) listener).onFishing(getActor(), success);

		if (!getListeners().isEmpty())
			for (Listener<Creature> listener : getListeners())
				if (OnFishingListener.class.isInstance(listener))
					((OnFishingListener) listener).onFishing(getActor(), success);
	}
	
	public void onClanInvite()
	{
		if (!global.getListeners().isEmpty())
			for (Listener<Creature> listener : global.getListeners())
				if (OnPlayerClanInviteListener.class.isInstance(listener))
					((OnPlayerClanInviteListener) listener).onClanInvite(getActor());

		if (!getListeners().isEmpty())
			for (Listener<Creature> listener : getListeners())
				if (OnPlayerClanInviteListener.class.isInstance(listener))
					((OnPlayerClanInviteListener) listener).onClanInvite(getActor());
	}

	public void onClanLeave()
	{
		if (!global.getListeners().isEmpty())
			for (Listener<Creature> listener : global.getListeners())
				if (OnPlayerClanLeaveListener.class.isInstance(listener))
					((OnPlayerClanLeaveListener) listener).onClanLeave(getActor());

		if (!getListeners().isEmpty())
			for (Listener<Creature> listener : getListeners())
				if (OnPlayerClanLeaveListener.class.isInstance(listener))
					((OnPlayerClanLeaveListener) listener).onClanLeave(getActor());
	}
	
	public void onEnchantItem(ItemInstance item, boolean success)
	{
		if (!global.getListeners().isEmpty())
			for (Listener<Creature> listener : global.getListeners())
				if (OnEnchantItemListener.class.isInstance(listener))
					((OnEnchantItemListener) listener).onEnchantItem(getActor(), item, success);

		if (!getListeners().isEmpty())
			for (Listener<Creature> listener : getListeners())
				if (OnEnchantItemListener.class.isInstance(listener))
					((OnEnchantItemListener) listener).onEnchantItem(getActor(), item, success);
	}	
	
	public void onPurgeReward(int zoneId)
	{
		if (!global.getListeners().isEmpty())
			for (Listener<Creature> listener : global.getListeners())
				if (OnPurgeRewardListener.class.isInstance(listener))
					((OnPurgeRewardListener) listener).onPurgeReward(getActor(), zoneId);

		if (!getListeners().isEmpty())
			for (Listener<Creature> listener : getListeners())
				if (OnPurgeRewardListener.class.isInstance(listener))
					((OnPurgeRewardListener) listener).onPurgeReward(getActor(), zoneId);
	}

	public void onUseItem(ItemInstance item, boolean success)
	{
		if (!global.getListeners().isEmpty())
			for (Listener<Creature> listener : global.getListeners())
				if (OnUseItemListener.class.isInstance(listener))
					((OnUseItemListener) listener).onUseItem(getActor(), item, success);

		if (!getListeners().isEmpty())
			for (Listener<Creature> listener : getListeners())
				if (OnUseItemListener.class.isInstance(listener))
					((OnUseItemListener) listener).onUseItem(getActor(), item, success);
	}

	public void onOlympiadFinishBattle(boolean winner)
	{
		if (!global.getListeners().isEmpty())
			for (Listener<Creature> listener : global.getListeners())
				if (OnOlympiadFinishBattleListener.class.isInstance(listener))
					((OnOlympiadFinishBattleListener) listener).onOlympiadFinishBattle(getActor(), winner);

		if (!getListeners().isEmpty())
			for (Listener<Creature> listener : getListeners())
				if (OnOlympiadFinishBattleListener.class.isInstance(listener))
					((OnOlympiadFinishBattleListener) listener).onOlympiadFinishBattle(getActor(), winner);
	}

	public void onQuestFinish(int questId)
	{
		if (!global.getListeners().isEmpty())
			for (Listener<Creature> listener : global.getListeners())
				if (OnQuestFinishListener.class.isInstance(listener))
					((OnQuestFinishListener) listener).onQuestFinish(getActor(), questId);

		if (!getListeners().isEmpty())
			for (Listener<Creature> listener : getListeners())
				if (OnQuestFinishListener.class.isInstance(listener))
					((OnQuestFinishListener) listener).onQuestFinish(getActor(), questId);
	}	
}
