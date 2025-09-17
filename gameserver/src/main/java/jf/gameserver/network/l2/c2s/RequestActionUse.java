package jf.gameserver.network.l2.c2s;

import jf.gameserver.handler.UIActions.IUIActionHandler;
import jf.gameserver.handler.UIActions.UIActionHandler;
import jf.gameserver.model.Player;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * packet type id 0x56
 * format:		cddc
 */
public class RequestActionUse extends L2GameClientPacket
{
	private static final Logger _log = LoggerFactory.getLogger(RequestActionUse.class);

	private int _actionId;
	private boolean _ctrlPressed;
	private boolean _shiftPressed;

	@Override
	protected void readImpl()
	{
		_actionId = readD();
		_ctrlPressed = readD() == 1;
		_shiftPressed = readC() == 1;
	}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		if(activeChar == null)
			return;

		final IUIActionHandler handleAction = UIActionHandler.getInstance().getUIActionHandler(_actionId);

		if(handleAction == null)
		{
			_log.warn("unhandled action type " + _actionId + " by player " + activeChar.getName());
			return;
		}

		if(!handleAction.useUIAction(_actionId, activeChar, _shiftPressed, _ctrlPressed))
		{
			activeChar.sendActionFailed();
		}				
	}
}