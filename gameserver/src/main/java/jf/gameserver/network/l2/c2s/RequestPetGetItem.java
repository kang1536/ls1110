package jf.gameserver.network.l2.c2s;

import jf.gameserver.ai.CtrlIntention;
import jf.gameserver.model.Player;
import jf.gameserver.model.Servitor;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.network.l2.s2c.SystemMessage;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.utils.ItemFunctions;

public class RequestPetGetItem extends L2GameClientPacket
{
	// format: cd
	private int _objectId;

	@Override
	protected void readImpl()
	{
		_objectId = readD();
	}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		if(activeChar == null)
			return;

		if(activeChar.isOutOfControl())
		{
			activeChar.sendActionFailed();
			return;
		}

		Servitor servitor = activeChar.getServitor();
		if(servitor == null || !servitor.isPet() || servitor.isDead() || servitor.isActionsDisabled())
		{
			activeChar.sendActionFailed();
			return;
		}

		ItemInstance item = (ItemInstance) activeChar.getVisibleObject(_objectId);
		if(item == null)
		{
			activeChar.sendActionFailed();
			return;
		}
		if(item.isHeroWeapon())
		{
			activeChar.sendPacket(SystemMsg.HERO_WEAPONS_CANNOT_BE_DESTROYED);
			return;
		}

		if(!ItemFunctions.checkIfCanPickup(servitor, item))
		{
			SystemMessage sm;
			if(item.getItemId() == 57)
			{
				sm = new SystemMessage(SystemMessage.YOU_HAVE_FAILED_TO_PICK_UP_S1_ADENA);
				sm.addNumber(item.getCount());
			}
			else
			{
				sm = new SystemMessage(SystemMessage.YOU_HAVE_FAILED_TO_PICK_UP_S1);
				sm.addItemName(item.getItemId());
			}
			sendPacket(sm);
			activeChar.sendActionFailed();
			return;
		}

		servitor.getAI().setIntention(CtrlIntention.AI_INTENTION_PICK_UP, item, null);
	}
}