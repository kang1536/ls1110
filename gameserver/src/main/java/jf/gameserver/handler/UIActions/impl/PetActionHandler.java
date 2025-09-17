package jf.gameserver.handler.UIActions.impl;


import jf.gameserver.model.Player;
import jf.gameserver.model.Servitor;
import jf.gameserver.model.instances.PetBabyInstance;
import jf.gameserver.network.l2.components.SystemMsg;

/**
 * @author Monithly
 */
public class PetActionHandler extends AbstractSummonActionHandler
{
	private final int[] actionList = {15, 16, 17, 19, 54, 1001, 1003, 1004, 1005, 1006, 1041, 1042, 1043, 1044, 1045, 1046, 1061, 1062, 1063, 1064, 1065, 1066, 1067, 1068, 1069, 1070, 1072, 1073, 1074, 1075, 1076, 1077, 1078, 1079, 1084, 1089, 1090, 1091, 1092, 1093, 1094, 1095, 1096, 1097, 1098, 5000, 5001, 5002, 5003, 5004, 5005, 5006, 5007, 5008, 5009, 5010, 5011, 5012, 5013, 5014, 5016};

	@Override
	public boolean useUIAction(int idn, Player activeChar, boolean shift, boolean ctrl)
	{
		final Servitor activePet = activeChar.getServitor();

		if((activePet == null) || activePet.isOutOfControl())
		{
			return false;
		}

		if(activePet.isDepressed())
		{

			activeChar.sendPacket(SystemMsg.YOUR_PETSERVITOR_IS_UNRESPONSIVE_AND_WILL_NOT_OBEY_ANY_ORDERS);
			return false;
		}

		switch(idn)
		{
			case 15:
				changeFollow(activePet);
				break;
			case 16:
				if(activePet.getNpcId() != 12564)
				{
					if(activeChar.getLevel() + 20 <= activePet.getLevel())
					{
						activeChar.sendPacket(SystemMsg.YOUR_PET_IS_TOO_HIGH_LEVEL_TO_CONTROL);
					}
					else
					{
						attack(activeChar, activePet, ctrl, shift);
					}
				}

				break;
			case 17:
				cancelAction(activePet);
				break;
			case 19:
				unSummon(activeChar, activePet);
				break;
			case 54:
				moveToTarget(activeChar, activePet);
				break;

			case 1003:
				useSkill(activeChar, activePet, 4710, ctrl, shift);
				break;
			case 1004:
				useSkill(activeChar, activePet, 4711, ctrl, shift);
				break;
			case 1005:
				useSkill(activeChar, activePet, 4712, ctrl, shift);
				break;
			case 1006:
				useSkill(activeChar, activePet, 4713, ctrl, shift);
				break;
			case 1041:
				useSkill(activeChar, activePet, 4442, ctrl, shift);
				break;
			case 1042:
				useSkill(activeChar, activePet, 4444, ctrl, shift);
				break;
			case 1043:
				useSkill(activeChar, activePet, 5443, ctrl, shift);
				break;
			case 1044:
				useSkill(activeChar, activePet, 5445, ctrl, shift);
				break;
			case 1045:
				useSkill(activeChar, activePet, 5584, ctrl, shift);
				break;
			case 1046:
				useSkill(activeChar, activePet, 5585, ctrl, shift);
				break;
			case 1061:
				useSkill(activeChar, activePet, 5745, ctrl, shift);
				break;
			case 1062:
				useSkill(activeChar, activePet, 5746, ctrl, shift);
				break;
			case 1063:
				useSkill(activeChar, activePet, 5747, ctrl, shift);
				break;
			case 1064:
				useSkill(activeChar, activePet, 5748, ctrl, shift);
				break;
			case 1065:
				useSkill(activeChar, activePet, 5753, ctrl, shift);
				break;
			case 1066:
				useSkill(activeChar, activePet, 5749, ctrl, shift);
				break;
			case 1067:
				useSkill(activeChar, activePet, 5750, ctrl, shift);
				break;
			case 1068:
				useSkill(activeChar, activePet, 5751, ctrl, shift);
				break;
			case 1069:
				useSkill(activeChar, activePet, 5752, ctrl, shift);
				break;
			case 1070:    // 5771
				if(activePet instanceof PetBabyInstance)
				{
					((PetBabyInstance) activePet).triggerBuff();
				}

				break;
			case 1072:
				useSkill(activeChar, activePet, 6046, ctrl, shift);
				break;
			case 1073:
				useSkill(activeChar, activePet, 6047, ctrl, shift);
				break;
			case 1074:
				useSkill(activeChar, activePet, 6048, ctrl, shift);
				break;
			case 1075:
				useSkill(activeChar, activePet, 6049, ctrl, shift);
				break;
			case 1076:
				useSkill(activeChar, activePet, 6050, ctrl, shift);
				break;
			case 1077:
				useSkill(activeChar, activePet, 6051, ctrl, shift);
				break;
			case 1078:
				useSkill(activeChar, activePet, 6052, ctrl, shift);
				break;
			case 1079:
				useSkill(activeChar, activePet, 6053, ctrl, shift);
				break;
			case 1084:
				useSkill(activeChar, activePet, 6054, ctrl, shift);
				break;
			case 1089:
				useSkill(activeChar, activePet, 6199, ctrl, shift);
				break;
			case 1090:
				useSkill(activeChar, activePet, 6205, ctrl, shift);
				break;
			case 1091:
				useSkill(activeChar, activePet, 6206, ctrl, shift);
				break;
			case 1092:
				useSkill(activeChar, activePet, 6207, ctrl, shift);
				break;
			case 1093:
				useSkill(activeChar, activePet, 6618, ctrl, shift);
				break;
			case 1094:
				useSkill(activeChar, activePet, 6681, ctrl, shift);
				break;
			case 1095:
				useSkill(activeChar, activePet, 6619, ctrl, shift);
				break;
			case 1096:
				useSkill(activeChar, activePet, 6682, ctrl, shift);
				break;
			case 1097:
				useSkill(activeChar, activePet, 6683, ctrl, shift);
				break;
			case 1098:
				useSkill(activeChar, activePet, 6684, ctrl, shift);
				break;
			case 5000:
				useSkill(activeChar, activePet, 23155, ctrl, shift);
				break;
			case 5001:
				useSkill(activeChar, activePet, 23167, ctrl, shift);
				break;
			case 5002:
				useSkill(activeChar, activePet, 23168, ctrl, shift);
				break;
			case 5003:
				useSkill(activeChar, activePet, 5749, ctrl, shift);
				break;
			case 5004:
				useSkill(activeChar, activePet, 5750, ctrl, shift);
				break;
			case 5005:
				useSkill(activeChar, activePet, 5751, ctrl, shift);
				break;
			case 5006:
				useSkill(activeChar, activePet, 5771, ctrl, shift);
				break;
			case 5007:
				useSkill(activeChar, activePet, 6046, ctrl, shift);
				break;
			case 5008:
				useSkill(activeChar, activePet, 6047, ctrl, shift);
				break;
			case 5009:
				useSkill(activeChar, activePet, 6048, ctrl, shift);
				break;
			case 5010:
				useSkill(activeChar, activePet, 6049, ctrl, shift);
				break;
			case 5011:
				useSkill(activeChar, activePet, 6050, ctrl, shift);
				break;
			case 5012:
				useSkill(activeChar, activePet, 6051, ctrl, shift);
				break;
			case 5013:
				useSkill(activeChar, activePet, 6052, ctrl, shift);
				break;
			case 5014:
				useSkill(activeChar, activePet, 6053, ctrl, shift);
				break;
			case 5015:
				useSkill(activeChar, activePet, 6054, ctrl, shift);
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
