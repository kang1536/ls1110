package jf.gameserver.handler.UIActions.impl;

import jf.gameserver.model.Player;
import jf.gameserver.model.Servitor;
import jf.gameserver.network.l2.components.SystemMsg;

/**
 * @author Monithly
 */
public class SingleSummonActionHandler extends AbstractSummonActionHandler
{
	private final int[] actionList = {21, 22, 23, 32, 36, 39, 41, 42, 43, 44, 45, 46, 47, 48, 52, 53, 1000, 1007, 1008, 1009, 1010, 1011, 1012, 1013, 1014, 1015, 1016, 1017, 1018,
	    /*
	     * 1019, 1020, 1021, 1022, 1023, 1024, 1025, 1026, 1027, 1028, 1029,
         * 1030,
         */
		1031, 1032, 1033, 1034, 1035, 1036, 1037, 1038, 1039, 1040, 1047, 1048, 1049, 1050, 1051, 1052, 1053, 1054, 1055, 1056, 1057, 1058, 1059, 1060, 1071, 1080, 1081, 1082, 1083, 1086, 1087, 1088, 1100, 1101, 1102, 1103, 1104, 1105, 1106, 1107, 1108, 1109, 1110, 1111, 1112, 1113, 1114, 1115, 1116, 1117, 1118, 1119, 1120, 1121, 1122, 1123, 1124, 1125, 1126, 1127, 1128, 1129};

	@Override
	public boolean useUIAction(int idn, Player activeChar, boolean shift, boolean ctrl)
	{
		final Servitor actionSummon = activeChar.getServitor();

		if(actionSummon == null)
		{
			return false;
		}

		if((actionSummon == null) || actionSummon.isOutOfControl())
		{
			return false;
		}

		if(actionSummon.isDepressed())
		{

			activeChar.sendPacket(SystemMsg.YOUR_PETSERVITOR_IS_UNRESPONSIVE_AND_WILL_NOT_OBEY_ANY_ORDERS);
			return false;
		}

		switch(idn)
		{
			case 21:
				changeFollow(actionSummon);
				break;
			case 22:
				attack(activeChar, actionSummon, ctrl, shift);
				break;
			case 23:
				cancelAction(actionSummon);
				break;
			case 32:
				useSkill(activeChar, actionSummon, 4230, ctrl, shift);
				break;
			case 36:
				useSkill(activeChar, actionSummon, 4259, ctrl, shift);
				break;
			case 39:
				useSkill(activeChar, actionSummon, 4138, ctrl, shift);
				break;
			case 41:
				useSkill(activeChar, actionSummon, 4230, ctrl, shift);
				break;
			case 42:
				useSkill(activeChar, actionSummon, 4378, ctrl, shift);
				break;
			case 43:
				useSkill(activeChar, actionSummon, 4137, ctrl, shift);
				break;
			case 44:
				useSkill(activeChar, actionSummon, 4239, ctrl, shift);
				break;
			case 45:
				useSkill(activeChar, actionSummon, 4025, ctrl, shift);
				break;
			case 46:
				useSkill(activeChar, actionSummon, 4261, ctrl, shift);
				break;
			case 47:
				useSkill(activeChar, actionSummon, 4260, ctrl, shift);
				break;
			case 48:
				useSkill(activeChar, actionSummon, 4068, ctrl, shift);
				break;
			case 52:
				unSummon(activeChar, actionSummon);
				break;
			case 53:
				moveToTarget(activeChar, actionSummon);
				break;
			case 1000:
				useSkill(activeChar, actionSummon, 4079, ctrl, shift);
				break;
			case 1007:
				useSkill(activeChar, actionSummon, 4699, ctrl, shift);
				break;
			case 1008:
				useSkill(activeChar, actionSummon, 4700, ctrl, shift);
				break;
			case 1009:
				useSkill(activeChar, actionSummon, 4701, ctrl, shift);
				break;
			case 1010:
				useSkill(activeChar, actionSummon, 4702, ctrl, shift);
				break;
			case 1011:
				useSkill(activeChar, actionSummon, 4703, ctrl, shift);
				break;
			case 1012:
				useSkill(activeChar, actionSummon, 4704, ctrl, shift);
				break;
			case 1013:
				useSkill(activeChar, actionSummon, 4705, ctrl, shift);
				break;
			case 1014:
				useSkill(activeChar, actionSummon, 4706, ctrl, shift);
				break;
			case 1015:
				useSkill(activeChar, actionSummon, 4707, ctrl, shift);
				break;
			case 1016:
				useSkill(activeChar, actionSummon, 4709, ctrl, shift);
				break;
			case 1017:
				useSkill(activeChar, actionSummon, 4708, ctrl, shift);
				break;
            /*
             * maybe "test" skills case 1018: break; case 1019: break; case 1020:
             * break; case 1021: break; case 1022: break; case 1023: break; case
             * 1024: break; case 1025: break; case 1026: break; case 1027: break;
             * case 1028: break; case 1029: break; case 1030: break;
             */
			case 1031:
				useSkill(activeChar, actionSummon, 5135, ctrl, shift);
				break;
			case 1032:
				useSkill(activeChar, actionSummon, 5136, ctrl, shift);
				break;
			case 1033:
				useSkill(activeChar, actionSummon, 5137, ctrl, shift);
				break;
			case 1034:
				useSkill(activeChar, actionSummon, 5138, ctrl, shift);
				break;
			case 1035:
				useSkill(activeChar, actionSummon, 5139, ctrl, shift);
				break;
			case 1036:
				useSkill(activeChar, actionSummon, 5142, ctrl, shift);
				break;
			case 1037:
				useSkill(activeChar, actionSummon, 5141, ctrl, shift);
				break;
			case 1038:
				useSkill(activeChar, actionSummon, 5140, ctrl, shift);
				break;
			case 1039:
				useSkill(activeChar, actionSummon, 5110, ctrl, shift);
				break;
			case 1040:
				useSkill(activeChar, actionSummon, 5111, ctrl, shift);
				break;
			case 1047:
				useSkill(activeChar, actionSummon, 5580, ctrl, shift);
				break;
			case 1048:
				useSkill(activeChar, actionSummon, 5581, ctrl, shift);
				break;
			case 1049:
				useSkill(activeChar, actionSummon, 5582, ctrl, shift);
				break;
			case 1050:
				useSkill(activeChar, actionSummon, 5583, ctrl, shift);
				break;
			case 1051:
				useSkill(activeChar, actionSummon, 5638, ctrl, shift);
				break;
			case 1052:
				useSkill(activeChar, actionSummon, 5639, ctrl, shift);
				break;
			case 1053:
				useSkill(activeChar, actionSummon, 5640, ctrl, shift);
				break;
			case 1054:
				useSkill(activeChar, actionSummon, 5643, ctrl, shift);
				break;
			case 1055:
				useSkill(activeChar, actionSummon, 5647, ctrl, shift);
				break;
			case 1056:
				useSkill(activeChar, actionSummon, 5648, ctrl, shift);
				break;
			case 1057:
				useSkill(activeChar, actionSummon, 5646, ctrl, shift);
				break;
			case 1058:
				useSkill(activeChar, actionSummon, 5652, ctrl, shift);
				break;
			case 1059:
				useSkill(activeChar, actionSummon, 5653, ctrl, shift);
				break;
			case 1060:
				useSkill(activeChar, actionSummon, 5654, ctrl, shift);
				break;
			case 1071:
				useSkill(activeChar, actionSummon, 5761, ctrl, shift);
				break;
			case 1080:
				useSkill(activeChar, actionSummon, 6041, ctrl, shift);
				break;
			case 1081:
				useSkill(activeChar, actionSummon, 6042, ctrl, shift);
				break;
			case 1082:
				useSkill(activeChar, actionSummon, 6043, ctrl, shift);
				break;
			case 1083:
				useSkill(activeChar, actionSummon, 6044, ctrl, shift);
				break;
			case 1084:
				useSkill(activeChar, actionSummon, 6054, ctrl, shift);
				break;
			case 1086:
				useSkill(activeChar, actionSummon, 6094, ctrl, shift);
				break;
			case 1087:
				useSkill(activeChar, actionSummon, 6095, ctrl, shift);
				break;
			case 1088:
				useSkill(activeChar, actionSummon, 6096, ctrl, shift);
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
