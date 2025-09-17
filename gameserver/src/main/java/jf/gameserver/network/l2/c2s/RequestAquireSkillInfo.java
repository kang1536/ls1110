package jf.gameserver.network.l2.c2s;

import jf.commons.lang.ArrayUtils;
import jf.gameserver.data.xml.holder.SkillAcquireHolder;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Player;
import jf.gameserver.model.SkillLearn;
import jf.gameserver.model.base.AcquireType;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.network.l2.s2c.AcquireSkillInfo;
import jf.gameserver.tables.SkillTable;

/**
 * Reworked: VISTALL
 */
public class RequestAquireSkillInfo extends L2GameClientPacket
{
	private int _id;
	private int _level;
	private AcquireType _type;

	@Override
	protected void readImpl()
	{
		_id = readD();
		_level = readD();
		_type = ArrayUtils.valid(AcquireType.VALUES, readD());
	}

	@Override
	protected void runImpl()
	{
		Player player = getClient().getActiveChar();
		if(player == null || player.getTransformation() != 0 || SkillTable.getInstance().getInfo(_id, _level) == null || _type == null)
			return;

		NpcInstance trainer = player.getLastNpc();
		if(_type != AcquireType.REBORN)
			if((trainer == null || !player.checkInteractionDistance(trainer)) && (!player.isBBSUse()))
				return;

		SkillLearn skillLearn = SkillAcquireHolder.getInstance().getSkillLearn(player, _id, _level, _type);
		if(skillLearn == null)
			return;

		sendPacket(new AcquireSkillInfo(_type, skillLearn));
	}
}