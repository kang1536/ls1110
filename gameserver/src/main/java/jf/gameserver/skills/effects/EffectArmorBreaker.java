package jf.gameserver.skills.effects;

import jf.gameserver.model.Effect;
import jf.gameserver.model.Player;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.items.Inventory;
import jf.gameserver.stats.Env;

public final class EffectArmorBreaker extends Effect
{
	private ItemInstance item;
	
	public EffectArmorBreaker(Env env, EffectTemplate template)
	{
		super(env, template);
	}

	@Override
	public boolean checkCondition()
	{
		if(!_effected.isPlayer())
			return false;
		
        if (_effected.getPlayer().getInventory().getPaperdollItem(Inventory.PAPERDOLL_CHEST) == null)
        {
           return false;
        }
		
        if (_effected.getPlayer().getInventory().getPaperdollItem(Inventory.PAPERDOLL_HEAD) == null)
        {
           return false;
        }

        if (_effected.getPlayer().getInventory().getPaperdollItem(Inventory.PAPERDOLL_GLOVES) == null)
        {
           return false;
        }

        if (_effected.getPlayer().getInventory().getPaperdollItem(Inventory.PAPERDOLL_FEET) == null)
        {
           return false;
        }

        if (_effected.getPlayer().getInventory().getPaperdollItem(Inventory.PAPERDOLL_LEGS) == null)
        {
           return false;
        }	

        if (_effected.getPlayer().getInventory().getPaperdollItem(Inventory.PAPERDOLL_UNDER) == null)
        {
           return false;
        }				
		
		return super.checkCondition();
	}

	@Override
	public void onStart()
	{
		super.onStart();
		Player player = (Player) _effected;

		ItemInstance chest = player.getInventory().getPaperdollItem(Inventory.PAPERDOLL_CHEST);;
		if(chest != null)
		{
			player.getInventory().unEquipItem(chest);
			player.sendDisarmMessage(chest);
		}
	
		ItemInstance helmet = player.getInventory().getPaperdollItem(Inventory.PAPERDOLL_HEAD);;
		if(helmet != null)
		{
			player.getInventory().unEquipItem(helmet);
			player.sendDisarmMessage(helmet);
		}

		ItemInstance gloves = player.getInventory().getPaperdollItem(Inventory.PAPERDOLL_GLOVES);;
		if(gloves != null)
		{
			player.getInventory().unEquipItem(gloves);
			player.sendDisarmMessage(gloves);
		}

		ItemInstance boots = player.getInventory().getPaperdollItem(Inventory.PAPERDOLL_FEET);;
		if(boots != null)
		{
			player.getInventory().unEquipItem(boots);
			player.sendDisarmMessage(boots);
		}

		ItemInstance legs = player.getInventory().getPaperdollItem(Inventory.PAPERDOLL_LEGS);;
		if(legs != null)
		{
			player.getInventory().unEquipItem(legs);
			player.sendDisarmMessage(legs);
		}

		ItemInstance underwear = player.getInventory().getPaperdollItem(Inventory.PAPERDOLL_UNDER);;
		if(underwear != null)
		{
			player.getInventory().unEquipItem(underwear);
			player.sendDisarmMessage(underwear);
		}
		
		player.startWeaponEquipBlocked();
	}

	@Override
	public void onExit()
	{
		super.onExit();
		_effected.stopWeaponEquipBlocked();
	}

	@Override
	public boolean onActionTime()
	{
		return false;
	}
}