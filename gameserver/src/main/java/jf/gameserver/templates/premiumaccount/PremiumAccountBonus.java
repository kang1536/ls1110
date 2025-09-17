package jf.gameserver.templates.premiumaccount;

/**
 * @author jfort
**/
public class PremiumAccountBonus
{
	private final double _enchantChance;

	public PremiumAccountBonus(double enchantChance)
	{
		_enchantChance = enchantChance;
	}

	public double getEnchantChance()
	{
		return _enchantChance;
	}
}