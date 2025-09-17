package jf.gameserver.listener.actor.player.impl;

import jf.commons.lang.reference.HardReference;
import jf.gameserver.listener.actor.player.OnAnswerListener;
import jf.gameserver.model.Player;
import jf.gameserver.model.instances.PetInstance;

/**
 * @author VISTALL
 * @date 11:35/15.04.2011
 */
public class ReviveAnswerListener implements OnAnswerListener
{
	private HardReference<Player> _playerRef;
	private double _power;
	private boolean _forPet;

	public ReviveAnswerListener(Player player, double power, boolean forPet)
	{
		_playerRef = player.getRef();
		_forPet = forPet;
		_power = power;
	}

	@Override
	public void sayYes()
	{
		Player player = _playerRef.get();
		if(player == null)
			return;
		if(!player.isDead() && !_forPet || _forPet && player.getServitor() != null && !player.getServitor().isDead())
			return;

		if(!_forPet)
			player.doRevive(_power);
		else if(player.getServitor() != null)
			((PetInstance) player.getServitor()).doRevive(_power);
	}

	@Override
	public void sayNo()
	{

	}

	public double getPower()
	{
		return _power;
	}

	public boolean isForPet()
	{
		return _forPet;
	}
}
