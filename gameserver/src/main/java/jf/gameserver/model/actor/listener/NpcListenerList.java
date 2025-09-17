package jf.gameserver.model.actor.listener;

import jf.commons.listener.Listener;
import jf.gameserver.listener.actor.npc.OnDecayListener;
import jf.gameserver.listener.actor.npc.OnSpawnListener;
import jf.gameserver.listener.actor.npc.OnShowChatListener;
import jf.gameserver.model.Creature;
import jf.gameserver.model.instances.NpcInstance;


/**
 * @author G1ta0
 */
public class NpcListenerList extends CharListenerList
{
	public NpcListenerList(NpcInstance actor)
	{
		super(actor);
	}

	@Override
	public NpcInstance getActor()
	{
		return (NpcInstance) actor;
	}

	public void onSpawn()
	{
		if(!global.getListeners().isEmpty())
			for(Listener<Creature> listener : global.getListeners())
				if(OnSpawnListener.class.isInstance(listener))
					((OnSpawnListener) listener).onSpawn(getActor());

		if(!getListeners().isEmpty())
			for(Listener<Creature> listener : getListeners())
				if(OnSpawnListener.class.isInstance(listener))
					((OnSpawnListener) listener).onSpawn(getActor());
	}

	public void onShowChat()
	{
		if( !global.getListeners().isEmpty())
			for(Listener<Creature> listener : global.getListeners())
				if(OnShowChatListener.class.isInstance(listener))
					((OnShowChatListener) listener).onShowChat(getActor());

		if( !getListeners().isEmpty())
			for(Listener<Creature> listener : getListeners())
				if(OnShowChatListener.class.isInstance(listener))
					((OnShowChatListener) listener).onShowChat(getActor());
	}
	
	public void onDecay()
	{
		if(!global.getListeners().isEmpty())
			for(Listener<Creature> listener : global.getListeners())
				if(OnDecayListener.class.isInstance(listener))
					((OnDecayListener) listener).onDecay(getActor());

		if(!getListeners().isEmpty())
			for(Listener<Creature> listener : getListeners())
				if(OnDecayListener.class.isInstance(listener))
					((OnDecayListener) listener).onDecay(getActor());
	}
}
