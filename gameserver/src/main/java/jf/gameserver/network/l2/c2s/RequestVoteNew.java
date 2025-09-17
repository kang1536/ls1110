package jf.gameserver.network.l2.c2s;

import jf.gameserver.Config;
import jf.gameserver.cache.Msg;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.network.l2.s2c.SystemMessage;

public class RequestVoteNew extends L2GameClientPacket
{
	private int _targetObjectId;

	@Override
	protected void readImpl()
	{
		_targetObjectId = readD();
	}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		if(activeChar == null)
			return;
		if(!activeChar.getPlayerAccess().CanEvaluate)
			return;

		GameObject target = activeChar.getTarget();
		if(target == null || !target.isPlayer() || target.getObjectId() != _targetObjectId)
		{
			activeChar.sendPacket(SystemMsg.THAT_IS_AN_INCORRECT_TARGET);
			return;
		}

		if(target.getObjectId() == activeChar.getObjectId())
		{
			activeChar.sendPacket(Msg.YOU_CANNOT_RECOMMEND_YOURSELF);
			return;
		}

		Player targetPlayer = (Player)target;

		if(Config.ALT_DISALLOW_RECOMMEND_ON_SINGLE_DEVICE == 1 && activeChar.getIP().equalsIgnoreCase(targetPlayer.getIP()))
		{
			activeChar.sendMessage("你不能推荐一个和你有相同IP的角色.");
			return;
		}

		if(Config.ALT_DISALLOW_RECOMMEND_ON_SINGLE_DEVICE == 2)
		{
			String activeCharHWID = activeChar.getNetConnection().getHWID();
			if (targetPlayer.getNetConnection() == null)
			{
				activeChar.sendMessage("您不能推荐重新连接的角色.");
				return;
			}
			String targetCharHWID = targetPlayer.getNetConnection().getHWID();
			if(activeCharHWID != null && !activeCharHWID.isEmpty() && targetCharHWID != null && !targetCharHWID.isEmpty() && activeCharHWID.equals(targetCharHWID))
			{
				activeChar.sendMessage("不能在同一台计算机上推荐一个角色.");
				return;
			}
		}

		if(activeChar.getRecomLeft() <= 0)
		{
			activeChar.sendPacket(Msg.NO_MORE_RECOMMENDATIONS_TO_HAVE);
			return;
		}

		if(targetPlayer.getRecomHave() >= 255)
		{
			activeChar.sendPacket(Msg.YOU_NO_LONGER_RECIVE_A_RECOMMENDATION);
			return;
		}

		activeChar.getCounters().recommendsMade++;		
		activeChar.giveRecom(targetPlayer);
		SystemMessage sm = new SystemMessage(SystemMessage.YOU_HAVE_RECOMMENDED_C1_YOU_HAVE_S2_RECOMMENDATIONS_LEFT);
		sm.addString(target.getName());
		sm.addNumber(activeChar.getRecomLeft());
		activeChar.sendPacket(sm);

		sm = new SystemMessage(SystemMessage.YOU_HAVE_BEEN_RECOMMENDED_BY_C1);
		sm.addString(activeChar.getName());
		targetPlayer.sendPacket(sm);
	}
}