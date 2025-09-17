package jf.gameserver.templates.item.data;

/**
 * @author jfort
 */
public class ChancedItemData extends ItemData
{
	private final double _chance;

	public ChancedItemData(int id, long count, double chance)
	{
		super(id, count);
		_chance = chance;
	}

	public double getChance()
	{
		return _chance;
	}
}
