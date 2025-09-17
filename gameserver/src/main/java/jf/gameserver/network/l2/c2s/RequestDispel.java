package jf.gameserver.network.l2.c2s;

import jf.gameserver.Config;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Effect;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill.SkillType;
import jf.gameserver.skills.EffectType;

public class RequestDispel extends L2GameClientPacket
{
	private int _objectId, _id, _level;

	@Override
	protected void readImpl() throws Exception
	{
		_objectId = readD();
		_id = readD();
		_level = readD();
	}

	@Override
	protected void runImpl() throws Exception
	{
		Player activeChar = getClient().getActiveChar();
		if(activeChar == null || activeChar.getObjectId() != _objectId && activeChar.getServitor() == null)
			return;

		Creature target = activeChar;
		if(activeChar.getObjectId() != _objectId)
			target = activeChar.getServitor();

		for(Effect e : target.getEffectList().getAllEffects())
			if(e.getDisplayId() == _id && e.getDisplayLevel() == _level)
				if(!e.isOffensive() && !e.getSkill().isMusic() && e.getSkill().isSelfDispellable() && e.getSkill().getSkillType() != SkillType.TRANSFORMATION && e.getTemplate().getEffectType() != EffectType.Hourglass && e.getSkill().getId() != 19009)
					e.exit();
				else if(e.getSkill().isMusic() && Config.ALT_ENABLE_DISPELL_SONGS)
					e.exit();
				else
					return;
	}
}