package jf.gameserver.security.hwid;

import jf.commons.threading.RunnableImpl;
import jf.gameserver.model.Player;
import jf.gameserver.network.l2.GameClient;
import jf.gameserver.network.l2.c2s.EnterWorld;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClickersDetector
{
	private static final Logger _log = LoggerFactory.getLogger(EnterWorld.class);
	public ClickersDetector(Player player) {}
	
	public static void botPunish(Player player, int reason)
	{
		if (player.getHwidGamer() == null)
			return;
		if(reason >= 0 && reason <= 10)
		{}
	}
  
	private static class Kick extends RunnableImpl
	{
		private String HWID;
    
		private Kick(String hwid)
		{
			HWID = hwid;
		}
    
		public void runImpl() throws Exception
		{
			for(Player player : HwidEngine.getInstance().getGamerByHwid(HWID).getOnlineChars())
			{
				if(player.getNetConnection() != null)
					player.getNetConnection().closeNow(false);
			}
		}
	}
}