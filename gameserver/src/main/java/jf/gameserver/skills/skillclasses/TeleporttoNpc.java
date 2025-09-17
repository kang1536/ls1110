package jf.gameserver.skills.skillclasses;

import java.util.List;

import jf.gameserver.ai.CtrlIntention;
import jf.gameserver.model.Creature;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Skill;
import jf.gameserver.templates.StatsSet;

import jf.gameserver.utils.Location;

/**
 * @author kang1536
 */
public class TeleporttoNpc extends Skill
{
    private final int _npcId;
	
	public TeleporttoNpc(StatsSet set)
	{
		super(set);
		_npcId = set.getInteger("npcId", 0);
	}
	
	@Override
	public boolean checkCondition(Creature activeChar, Creature target, boolean forceUse, boolean dontMove, boolean first)
	{
		if (activeChar.isAlikeDead() || !activeChar.isPlayer() || (activeChar != target))
		{
			return false;
		}
		if (_npcId <= 0)
		{
			return false;
		}
		if (activeChar.isInObserverMode())
		{
			return false;
		}
		return super.checkCondition(activeChar, target, forceUse, dontMove, first);
	}	
	
	@Override
	public void useSkill(Creature activeChar, List<Creature> targets)
	{
		NpcInstance npc = GameObjectsStorage.getByNpcId(_npcId);	
        if (npc != null) 
		{
		    for (Creature target : targets)
		    {  
			    if ((target != null) && !target.isDead())
			    {
		            target.getAI().setIntention(CtrlIntention.AI_INTENTION_ACTIVE);
		            target.teleToLocation(npc.getLoc(), npc.getReflection());
			    }
		    }
        }	
    }	
}