package jf.gameserver.model.items;

import jf.gameserver.model.Player;
import jf.gameserver.model.Playable;
import jf.gameserver.network.l2.s2c.SkillCoolTime;
import jf.gameserver.network.l2.s2c.SkillList;

/**
 * @author jfort
 * !!!ВНИМАНИЕ!!! КОСТЫЛИ! Если не собираетесь ПОЛНОСТЬЮ переписывать движок итемов, то лучше это не трогать!
**/
public class ItemEquipResult
{
	private final Playable _actor;

	public boolean refreshEquip;
	public boolean sendSkillList;
	public boolean sendSkillCollTime;
	public boolean sendChanges;

	public ItemEquipResult(Playable actor)
	{
		_actor = actor;
	}

	public void resultAction()
	{
		if(refreshEquip)
			_actor.getInventory().refreshEquip(this);

		if(_actor.isPlayer())
		{
			Player player = _actor.getPlayer();
			if(sendSkillList)
				player.sendPacket(new SkillList(player));
			if(sendSkillCollTime)
				player.sendPacket(new SkillCoolTime(player));
		}

		if(sendChanges)
			_actor.updateStats();
	}
}