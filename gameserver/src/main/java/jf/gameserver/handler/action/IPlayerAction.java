package jf.gameserver.handler.action;

import jf.gameserver.model.Creature;
import jf.gameserver.handler.action.PlayerAction.ActionType;

/**
 * @author Ro0TT
 * @date 19.12.2011
 **/

public interface IPlayerAction
{
   /**
	* Вызывается из разного рода классов, связанных с чарами.
	*/
	public void actionHandler(Creature character, ActionType action, Object... objects) throws Exception;
}
