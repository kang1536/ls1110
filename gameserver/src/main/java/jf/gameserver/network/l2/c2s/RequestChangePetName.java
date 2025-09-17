package jf.gameserver.network.l2.c2s;

import jf.gameserver.cache.Msg;
import jf.gameserver.model.Player;
import jf.gameserver.model.instances.PetInstance;
import jf.gameserver.utils.Log;

public class RequestChangePetName extends L2GameClientPacket
{
	private String _name;

	@Override
	protected void readImpl()
	{
		_name = readS();
	}

	@Override
	protected void runImpl()
	{
		Player activeChar = getClient().getActiveChar();
		PetInstance pet = activeChar.getServitor() != null && activeChar.getServitor().isPet() ? (PetInstance)activeChar.getServitor() : null;
		if(pet == null)
			return;

		if(pet.isDefaultName())
		{
			if(_name.length() < 1 || _name.length() > 8)
			{
				sendPacket(Msg.YOUR_PETS_NAME_CAN_BE_UP_TO_8_CHARACTERS);
				return;
			}
			pet.setName(_name);
			pet.broadcastCharInfo();
			pet.updateControlItem();
			Log.LogEvent(activeChar.getName(), "ChangeName", "NickChangeForPet", "changed pet name to: "+_name+"");
		}
	}
}