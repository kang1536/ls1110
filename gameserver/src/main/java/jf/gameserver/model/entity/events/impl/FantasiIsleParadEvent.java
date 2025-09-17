package jf.gameserver.model.entity.events.impl;

import jf.gameserver.model.entity.events.GlobalEvent;
import jf.commons.collections.MultiValueSet;

/**
 * @author PaInKiLlEr
 */
public class FantasiIsleParadEvent extends GlobalEvent
{
	public FantasiIsleParadEvent(MultiValueSet<String> set)
	{
		super(set);
	}

	@Override
	public void reCalcNextTime(boolean onStart)
	{
		clearActions();
	}

	@Override
	protected long startTimeMillis()
	{
		return System.currentTimeMillis() + 30000L;
	}
}