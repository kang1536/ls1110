package l2s.gameserver.model;

import l2s.gameserver.templates.StatsSet;
/**
 * @author UnAfraid
 */
public class ActionDataHolder
{
	private final int _id;
	private final String _handler;
	private final int _optionId;
	
	public ActionDataHolder(StatsSet set)
	{
		_id = set.getInteger("id");
		_handler = set.getString("handler");
		_optionId = set.getInteger("option", 0);
	}
	
	public int getId()
	{
		return _id;
	}
	
	public String getHandler()
	{
		return _handler;
	}
	
	public int getOptionId()
	{
		return _optionId;
	}
}
