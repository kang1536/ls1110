package jf.gameserver.skills.effects;

import jf.gameserver.model.Creature;
import jf.gameserver.model.Effect;
import jf.gameserver.model.Player;
import jf.gameserver.model.World;
import jf.gameserver.model.base.InvisibleType;
import jf.gameserver.stats.Env;

public final class EffectInvisible extends Effect
{
	private InvisibleType _invisibleType = InvisibleType.NONE;

	public EffectInvisible(Env env, EffectTemplate template)
	{
		super(env, template);
	}

	@Override
	public boolean checkCondition()
	{
		if(!_effected.isPlayer())
			return false;
		Player player = (Player) _effected;
		if(player.isInvisible())
			return false;
		if(player.getActiveWeaponFlagAttachment() != null)
			return false;
		return super.checkCondition();
	}

	@Override
	public void onStart()
	{
		super.onStart();
		Player player = (Player) _effected;

		_invisibleType = player.getInvisibleType();

		player.setInvisibleType(InvisibleType.EFFECT);

		World.removeObjectFromPlayers(player);
		
		for(Creature creat : World.getAroundNpc(player, 500, 100))
		{
			if (creat.getCastingTarget()!=null && creat.getCastingTarget().equals(player))
				creat.abortCast(true, true);
		}
	}

	@Override
	public void onExit()
	{
		super.onExit();
		Player player = (Player) _effected;
		if(!player.isInvisible())
			return;

		player.setInvisibleType(_invisibleType);

		player.broadcastUserInfo(true);
		if(player.getServitor() != null)
			player.getServitor().broadcastCharInfo();
	}

	@Override
	public boolean onActionTime()
	{
		return false;
	}
}