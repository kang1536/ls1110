package jf.gameserver.templates.moveroute;

import jf.gameserver.network.l2.components.ChatType;
import jf.gameserver.network.l2.components.NpcString;
import jf.gameserver.utils.Location;

/**
 * @author Urban 
 * @date 2:46:43 25 июл. 2017 г.
 */

public class MoveNode extends Location
{
  private static final long serialVersionUID = 4372731443665429870L;
  private final NpcString _npcString;
  private final ChatType _chatType;
  private final long _delay;
  private final int _socialId;
  
  public MoveNode(int x, int y, int z, NpcString npcString, int socialId, long delay, ChatType chatType)
  {
    super(x, y, z);
    _npcString = npcString;
    _socialId = socialId;
    _delay = delay;
    _chatType = chatType;
  }
  
  public NpcString getNpcString(){
    return _npcString;
  }
  
  public long getDelay(){
    return _delay;
  }
  
  public int getSocialId(){
    return _socialId;
  }
  
  public ChatType getChatType(){
    return _chatType;
  }
}
