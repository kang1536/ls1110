package jf.gameserver.handler.pccoupon;

import jf.gameserver.model.Player;

/**
 * @author Bonux
**/
public interface IPCCouponHandler
{
	public int getType();

	public boolean useCoupon(Player player, String value);
}
