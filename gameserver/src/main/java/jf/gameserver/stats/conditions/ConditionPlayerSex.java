package jf.gameserver.stats.conditions;

import jf.gameserver.model.Player;
import jf.gameserver.stats.Env;

public class ConditionPlayerSex extends Condition
{
	private final int _sex;

	public ConditionPlayerSex(int sex)
	{
		_sex = sex;
	}

	@Override
	protected boolean testImpl(Env env)
	{
		if(!env.character.isPlayer())
			return false;
		return ((Player) env.character).getSex() == _sex;
	}
}