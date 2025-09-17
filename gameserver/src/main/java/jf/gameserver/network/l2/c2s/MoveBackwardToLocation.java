package jf.gameserver.network.l2.c2s;

import jf.gameserver.Config;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.ActionFail;
import jf.gameserver.network.l2.s2c.CharMoveToLocation;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.utils.BotPunish;
import jf.gameserver.utils.Location;

// cdddddd(d)
public class MoveBackwardToLocation extends L2GameClientPacket
{
	private Location _targetLoc = new Location();
	private Location _originLoc = new Location();
	private int _moveMovement;

	/**
	 * packet type id 0x0f
	 */
	@Override
	protected void readImpl()
	{
		_targetLoc.x = readD();
		_targetLoc.y = readD();
		_targetLoc.z = readD();
		_originLoc.x = readD();
		_originLoc.y = readD();
		_originLoc.z = readD();
		if(_buf.hasRemaining())
			_moveMovement = readD();
	}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		if(activeChar == null)
			return;

		if(_moveMovement == 0 && !Config.ALLOW_KEYBOARD_MOVE)
		{
			activeChar.sendActionFailed();
			return;
		}
		
		activeChar.setActive();

		if(System.currentTimeMillis() - activeChar.getLastMovePacket() < Config.MOVE_PACKET_DELAY)
		{
			activeChar.sendActionFailed();
			return;
		}

		activeChar.setLastMovePacket();
		// Bot punishment restriction
		if(Config.ALT_ENABLE_BOTREPORT && activeChar.isPlayer())
		{
			if(activeChar.isBeingPunished())
			{
				if(activeChar.getPlayerPunish().canWalk() && activeChar.getPlayerPunish().getBotPunishType() == BotPunish.Punish.MOVEBAN)
					activeChar.endPunishment();
				else if(activeChar.getPlayerPunish().getBotPunishType() == BotPunish.Punish.MOVEBAN)
				{
					activeChar.sendPacket(SystemMsg.REPORTED_120_MINS_WITHOUT_MOVE);
					return;
				}
			}
		}

		if(activeChar.isTeleporting())
		{
			activeChar.sendActionFailed();
			return;
		}

		if(activeChar.isFrozen())
		{
			activeChar.sendPacket(SystemMsg.YOU_CANNOT_MOVE_WHILE_FROZEN, ActionFail.STATIC);
			return;
		}

		if(activeChar.isInObserverMode())
		{
			if(activeChar.getOlympiadObserveGame() == null)
				activeChar.sendActionFailed();
			else
				activeChar.sendPacket(new CharMoveToLocation(activeChar.getObjectId(), _originLoc, _targetLoc));
			return;
		}

		if(activeChar.isOutOfControl())
		{
			activeChar.sendActionFailed();
			return;
		}

		if(activeChar.getTeleMode() > 0)
		{
			if(activeChar.getTeleMode() == 1)
				activeChar.setTeleMode(0);
			activeChar.sendActionFailed();
			activeChar.teleToLocation(_targetLoc);
			return;
		}

		if(activeChar.isInFlyingTransform())
			_targetLoc.z = Math.min(5950, Math.max(50, _targetLoc.z)); // В летающей трансформе нельзя летать ниже, чем 0, и выше, чем 6000

		activeChar.moveToLocation(_targetLoc, 0, !activeChar.getVarB("no_pf"), true, _moveMovement == 0);
	}
}