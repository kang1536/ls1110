package jf.gameserver.network.l2.s2c;

import jf.gameserver.Config;
import jf.gameserver.model.Creature;
import jf.gameserver.model.instances.NpcInstance;
import org.apache.commons.lang3.StringUtils;

/**
 * Пример дампа:
 * 0000: 92 2c 05 10 58 77 bb 0f 00 00 00 00 00 00 00 00    .,..Xw..........
 * 0010: 54 ff ff b0 42 fe ff 14 ff ff ff 00 00 00 00 00    T...B...........
 * 0020: 00 00 00 00 00 f0 3f 00 00 00 00 00 00 f0 3f 00    ......?.......?.
 * 0030: 00 00 00 00 00 3e 40 00 00 00 00 00 00 3e 40 00    .....>@......>@.
 * 0040: 00 00 00 00 00 00 00 04 00 00 00 00 00 00 00       ...............
 */

/**
 * Created by JDSoft on 03.04.2017.
 */

public class ServerObjectInfo extends L2GameServerPacket
{
	private final NpcInstance _npc;
	private final int _npcObjId, _npcId;
	private String _name = StringUtils.EMPTY;
	private boolean _isAttackable;
	private final int _x, _y, _z;
	private final int _heading;
	private double colHeight, colRadius;

	public ServerObjectInfo(final NpcInstance cha, final Creature actor)
	{
		_npc = cha;
		_npcObjId = cha.getObjectId();
		_npcId = _npc.getDisplayId();
		if(Config.SERVER_SIDE_NPC_NAME || cha.getTemplate().displayId != 0 || cha.getName() != cha.getTemplate().name)
			_name = cha.getName();
		_isAttackable = cha.isAutoAttackable(actor);
		_x = _npc.getX();
		_y = _npc.getY();
		_z = _npc.getZ();
		_heading = cha.getHeading();
		colHeight = cha.getTemplate().getCollisionHeight();
		colRadius = cha.getTemplate().getCollisionRadius();
	}

	@Override
	protected void writeImpl()
	{
		writeC(0x92);
		writeD(_npcObjId);
		writeD(_npcId + 1000000);
		writeS(_name);
		writeD(_isAttackable ? 1 : 0);
		writeD(_x);
		writeD(_y);
		writeD(_z);
		writeD(_heading);
		writeF(1.100000023841858); // взято из клиента
		writeF(1.0); // attack speed multiplier
		writeF(colRadius);
		writeF(colHeight);
		writeD((int) (_isAttackable ? _npc.getCurrentHp() : 0));
		writeD(_isAttackable ? _npc.getMaxHp() : 0);
		writeD(0x01); // object type
		writeD(0x00); // special effects
	}
}