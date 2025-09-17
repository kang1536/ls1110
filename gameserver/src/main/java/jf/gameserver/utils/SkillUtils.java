package jf.gameserver.utils;

/**
 * @author jfort
**/
public final class SkillUtils
{
	public static int generateSkillHashCode(int id, int level)
	{
		return id * 1000 + level;
	}

	public static int getSkillLevel(int enchantType, int enchantLevel)
	{
		return (100 * enchantType) + enchantLevel;
	}

	public static boolean isEnchantedSkill(int level)
	{
		return getSkillEnchantLevel(level) > 0;
	}

	public static int getSkillEnchantType(int level)
	{
		return level / 100;
	}

	public static int getSkillEnchantLevel(int level)
	{
		if(level > 100)
			return level % 100;
		return 0;
	}
}
