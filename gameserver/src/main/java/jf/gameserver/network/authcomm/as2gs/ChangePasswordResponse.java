package jf.gameserver.network.authcomm.as2gs;

import jf.gameserver.network.authcomm.gs2as.ChangePassword;
import jf.gameserver.scripts.Functions;
import jf.gameserver.network.authcomm.ReceivablePacket;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.GameClient;
import jf.gameserver.network.authcomm.AuthServerCommunication;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.Config;

/**
 * @Author: Death
 * @Date: 8/2/2007
 * @Time: 14:39:46
 */
public class ChangePasswordResponse extends ReceivablePacket
{
	public String _account;
	public boolean _changed;
	
	@Override
	protected void readImpl()
	{
		_account = readS();
		_changed = readD() == 1;
	}
	
	@Override
	protected void runImpl()
	{
		GameClient client = AuthServerCommunication.getInstance().getAuthedClient(_account);

		if(client == null)
			return;

		Player activeChar = client.getActiveChar();

		if(activeChar == null)
			return;

		if(_changed)
		{
			//Functions.removeItem(activeChar, Config.PASSWORD_PAY_ID, Config.PASSWORD_PAY_COUNT);
			Functions.show(new CustomMessage("scripts.commands.user.password.ResultTrue", activeChar), activeChar);
		}	
		else
			Functions.show(new CustomMessage("scripts.commands.user.password.ResultFalse", activeChar), activeChar);
	}	
}