package jf.gameserver.handler.UIActions.impl;


import jf.gameserver.handler.UIActions.IUIActionHandler;
import jf.gameserver.model.entity.boat.ClanAirShip;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.ExAirShipTeleportList;

/**
 * @author Monithly
 */
public class AirShipControlHandler implements IUIActionHandler
{
	private final int[] actionList = {67, 68, 69, 70};

	@Override
	public boolean useUIAction(int idn, Player activeChar, boolean shift, boolean ctrl)
	{
		switch(idn)
		{
			case 67:    // Steer. Allows you to control the Airship.
				if(activeChar.isInBoat() && activeChar.getBoat().isClanAirShip() && !activeChar.getBoat().isMoving)
				{
					ClanAirShip boat = (ClanAirShip) activeChar.getBoat();
					if(boat.getDriver() == null)
						boat.setDriver(activeChar);
					else
						activeChar.sendPacket(SystemMsg.ANOTHER_PLAYER_IS_PROBABLY_CONTROLLING_THE_TARGET);
				}
				break;
			case 68: // Cancel Control. Relinquishes control of the Airship.
				if(activeChar.isClanAirShipDriver())
				{
					ClanAirShip boat = (ClanAirShip) activeChar.getBoat();
					boat.setDriver(null);
					activeChar.broadcastCharInfo();
				}
				break;
			case 69: // Destination Map. Choose from pre-designated locations.
				if(activeChar.isClanAirShipDriver() && activeChar.getBoat().isDocked())
					activeChar.sendPacket(new ExAirShipTeleportList((ClanAirShip) activeChar.getBoat()));
				break;
			case 70: // Exit Airship. Disembarks from the Airship.
				if(activeChar.isInBoat() && activeChar.getBoat().isAirShip() && activeChar.getBoat().isDocked())
					activeChar.getBoat().oustPlayer(activeChar, activeChar.getBoat().getReturnLoc(), true);
				break;
		}

		return true;
	}

	@Override
	public int[] getActionList()
	{
		return actionList;
	}
}
