package jf.gameserver.model.entity.events.objects;

import jf.commons.dao.JdbcEntityState;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.entity.events.GlobalEvent;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.items.attachment.FlagItemAttachment;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.templates.item.WeaponTemplate;
import jf.gameserver.utils.ItemFunctions;
import org.apache.commons.lang3.ArrayUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CTFCombatFlagObject implements SpawnableObject, FlagItemAttachment
{
  private static final Logger _log = LoggerFactory.getLogger(CTFCombatFlagObject.class);
  
  private ItemInstance _item;
  
  private GlobalEvent _event;
  
  public void spawnObject(GlobalEvent event)
  {
    if (_item != null)
    {
      _log.info("FortressCombatFlagObject: can't spawn twice: " + event);
      return;
    }
    _item = ItemFunctions.createItem(9819);
    _item.setAttachment(this);
    
    _event = event;
  }
  
  public ItemInstance getItem()
  {
    return _item;
  }
  

  public void despawnObject(GlobalEvent event)
  {
    if (_item == null) {
      return;
    }
    Player owner = jf.gameserver.model.GameObjectsStorage.getPlayer(_item.getOwnerId());
    if (owner != null)
    {
      owner.getInventory().destroyItem(_item);
      owner.sendDisarmMessage(_item);
    }
    
    _item.setAttachment(null);
    _item.setJdbcState(JdbcEntityState.UPDATED);
    _item.delete();
    
    _item.deleteMe();
    _item = null;
    
    _event = null;
  }
  



  public void refreshObject(GlobalEvent event) {}
  


  public void onLogout(Player player)
  {
    onDeath(player, null);
  }
  

  public void onDeath(Player owner, Creature killer)
  {
    despawnObject(_event);
  }
  

  public boolean canAttack(Player player)
  {
    player.sendPacket(SystemMsg.THAT_WEAPON_CANNOT_PERFORM_ANY_ATTACKS);
    return false;
  }
  

  public boolean canCast(Player player, Skill skill)
  {
    Skill[] skills = player.getActiveWeaponTemplate().getAttachedSkills();
    if (!ArrayUtils.contains(skills, skill))
    {
      player.sendPacket(SystemMsg.THAT_WEAPON_CANNOT_USE_ANY_OTHER_SKILL_EXCEPT_THE_WEAPONS_SKILL);
      return false;
    }
    
    return true;
  }
  


  public void setItem(ItemInstance item) {}
  


  public GlobalEvent getEvent()
  {
    return _event;
  }
  

  public boolean canPickUp(Player player)
  {
    return false;
  }
  


  public void pickUp(Player player) {}
  


  public boolean canBeLost()
  {
    return false;
  }
  

  public boolean canBeUnEquiped()
  {
    return false;
  }
}
