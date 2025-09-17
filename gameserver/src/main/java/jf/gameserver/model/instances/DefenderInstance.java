package jf.gameserver.model.instances;

import jf.gameserver.model.Creature;
import jf.gameserver.templates.npc.NpcTemplate;

/**
 * @author Bonux
 **/
public class DefenderInstance extends NpcInstance
{
	public DefenderInstance(int objectId, NpcTemplate template)
	{
		super(objectId, template);
	}

	@Override
	public boolean isAutoAttackable(Creature attacker)
	{
		return attacker.isMonster();
	}

	@Override
	public boolean canAttackCharacter(Creature target)
	{
		return target.isMonster();
	}

	@Override
	public boolean isDefender()
	{
		return true;
	}
}