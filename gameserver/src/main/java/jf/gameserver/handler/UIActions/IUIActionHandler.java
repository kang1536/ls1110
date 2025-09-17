package jf.gameserver.handler.UIActions;

import jf.gameserver.model.Player;

/**
 * @author Monithly
 */
public interface IUIActionHandler
{
	public boolean useUIAction(final int idn, final Player activeChar, final boolean shift, final boolean ctrl);

	public int[] getActionList();
}
