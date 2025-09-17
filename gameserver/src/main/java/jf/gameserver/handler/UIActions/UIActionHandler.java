package jf.gameserver.handler.UIActions;

import gnu.trove.map.hash.TIntObjectHashMap;
import jf.commons.data.xml.AbstractHolder;
import jf.gameserver.handler.UIActions.impl.BaseActionHandler;
import jf.gameserver.handler.UIActions.impl.AirShipControlHandler;
import jf.gameserver.handler.UIActions.impl.PetActionHandler;
import jf.gameserver.handler.UIActions.impl.SingleSummonActionHandler;
import jf.gameserver.handler.UIActions.impl.CoupleSocialActionHandler;
import jf.gameserver.handler.UIActions.impl.PrivateStoreActionHandler;
import jf.gameserver.handler.UIActions.impl.SocialActionHandler;
/**
 * @author Monithly
 */
public final class UIActionHandler extends AbstractHolder
{
	private static final UIActionHandler _instance = new UIActionHandler();
	private final TIntObjectHashMap<IUIActionHandler> _handlerData = new TIntObjectHashMap<>();

	private UIActionHandler()
	{
       putUIActionHandler(new BaseActionHandler());
	   putUIActionHandler(new AirShipControlHandler());
	   putUIActionHandler(new PetActionHandler());
	   putUIActionHandler(new SingleSummonActionHandler());	   
	   putUIActionHandler(new CoupleSocialActionHandler());
	   putUIActionHandler(new PrivateStoreActionHandler());
	   putUIActionHandler(new SocialActionHandler());	   
	}

	public static UIActionHandler getInstance()
	{
		return _instance;
	}

	public IUIActionHandler getUIActionHandler(final int id)
	{
		return _handlerData.get(id);
	}

	public void putUIActionHandler(final IUIActionHandler handler)
	{
		for(final int actionIdn : handler.getActionList())
		{
			_handlerData.put(actionIdn, handler);
		}
	}

	@Override
	public int size()
	{
		return _handlerData.size();
	}

	@Override
	public void clear()
	{
		_handlerData.clear();
	}
}
