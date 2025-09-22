package l2s.gameserver.model.holders;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author Mobius
 */
public class AutoUseSettingsHolder
{
	private final Collection<Integer> _autoSupplyItems = ConcurrentHashMap.newKeySet();
	private final Collection<Integer> _autoActions = ConcurrentHashMap.newKeySet();
	private final Collection<Integer> _autoBuffs = ConcurrentHashMap.newKeySet();
	private final List<Integer> _autoSkills = new CopyOnWriteArrayList<>();
	private final List<Integer> _autoPetSkills = new CopyOnWriteArrayList<>();	
	private final AtomicInteger _autoPotionItem = new AtomicInteger();
	private int _skillIndex = 0;
	private int _petSkillIndex = 0;
	
	public AutoUseSettingsHolder()
	{
	}
	
	public Collection<Integer> getAutoSupplyItems()
	{
		return _autoSupplyItems;
	}
	
	public Collection<Integer> getAutoActions()
	{
		return _autoActions;
	}
	
	public Collection<Integer> getAutoBuffs()
	{
		return _autoBuffs;
	}
	
	public List<Integer> getAutoSkills()
	{
		return _autoSkills;
	}
	
	public List<Integer> getAutoPetSkills()
	{
		return _autoPetSkills;
	}	
	
	public int getAutoPotionItem()
	{
		return _autoPotionItem.get();
	}
	
	public void setAutoPotionItem(int itemId)
	{
		_autoPotionItem.set(itemId);
	}
	
	public boolean isAutoSkill(int skillId)
	{
		return _autoSkills.contains(skillId) || _autoPetSkills.contains(skillId) || _autoBuffs.contains(skillId);
	}
	
	public Integer getNextSkillId()
	{
		if (_skillIndex >= _autoSkills.size())
		{
			_skillIndex = 0;
		}
		
		Integer skillId = Integer.MIN_VALUE;
		try
		{
			skillId = _autoSkills.get(_skillIndex);
		}
		catch (Exception e)
		{
			resetSkillOrder();
		}
		
		return skillId;
	}
	
	public void incrementSkillOrder()
	{
		_skillIndex++;
	}
	
	public void resetSkillOrder()
	{
		_skillIndex = 0;
	}
	
	public Integer getNextPetSkillId()
	{
		if (_petSkillIndex >= _autoPetSkills.size())
		{
			_petSkillIndex = 0;
		}
		
		Integer skillId = Integer.MIN_VALUE;
		try
		{
			skillId = _autoPetSkills.get(_petSkillIndex);
		}
		catch (Exception e)
		{
			resetPetSkillOrder();
		}
		
		return skillId;
	}
	
	public void incrementPetSkillOrder()
	{
		_petSkillIndex++;
	}
	
	public void resetPetSkillOrder()
	{
		_petSkillIndex = 0;
	}	
	
	public boolean isEmpty()
	{
		return _autoSupplyItems.isEmpty() && (_autoPotionItem.get() == 0) && _autoSkills.isEmpty() && _autoPetSkills.isEmpty() && _autoBuffs.isEmpty() && _autoActions.isEmpty();
	}
}
