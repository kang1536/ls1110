package jf.gameserver.listener.reflection;

import jf.commons.listener.Listener;
import jf.gameserver.model.entity.Reflection;

public interface OnReflectionCollapseListener extends Listener<Reflection>
{
	public void onReflectionCollapse(Reflection reflection);
}
