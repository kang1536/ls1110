package jf.gameserver.network.l2.s2c;

import jf.gameserver.model.Player;

public class NetPingPacket extends L2GameServerPacket
{
  private final int _clientId;
  
  public NetPingPacket(Player cha)
  {
    _clientId = cha.getObjectId();
  }
  
  protected void writeImpl()
  {
    writeC(217);
    writeD(_clientId);
  }
}
