package jf.gameserver.network.l2.c2s;

import jf.gameserver.instancemanager.PCCafeCouponManager;;
import jf.gameserver.model.Player;

/**
 * format: chS
 */
public class RequestPCCafeCouponUse extends L2GameClientPacket
{
	// format: (ch)S
	private static final String _C__D0_20_REQUESTPCCAFECOUPONUSE = "[C] D0:20 RequestPCCafeCouponUse";
	private String _str;
	private String couponCode;

	@Override
	protected void readImpl()
	{
		couponCode = readS();
		_str = readS();
	}

	@Override
	protected void runImpl()
	{
		Player player = getClient().getActiveChar();
		if(player == null)
		{
			return;
		}
		else
			PCCafeCouponManager.getInstance().requestEnterCode(player, couponCode);
		//TODO not implemented
		System.out.println("C5: RequestPCCafeCouponUse: S: "+_str);
	}
	@Override
	public String getType()
	{
		return _C__D0_20_REQUESTPCCAFECOUPONUSE;
	}
}