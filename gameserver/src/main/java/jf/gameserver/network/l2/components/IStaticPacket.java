package jf.gameserver.network.l2.components;

import jf.gameserver.model.Player;
import jf.gameserver.network.l2.s2c.L2GameServerPacket;

/**
 * @author VISTALL
 * @date  13:28/01.12.2010
 */
public interface IStaticPacket
{
	L2GameServerPacket packet(Player player);
}
