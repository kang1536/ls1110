package jf.gameserver.model.instances;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;

import jf.commons.string.StringArrayUtils;
import jf.commons.threading.RunnableImpl;
import jf.commons.util.Rnd;
import jf.gameserver.Config;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.model.EffectList;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Effect;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.base.EnchantSkillLearn;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.tables.PetDataTable;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.tables.SkillTreeTable;
import jf.gameserver.templates.npc.NpcTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PetBabyInstance extends PetInstance
{
	private static final Logger _log = LoggerFactory.getLogger(PetBabyInstance.class);

	private Future<?> _actionTask;
	private boolean _buffEnabled = true;

	private final Skill[] _buffSkills1Lvl;
	private final Skill[] _buffSkills2Lvl;
	private final Skill[] _buffSkills3Lvl;
	private final Skill[] _buffSkills4Lvl;

	public PetBabyInstance(int objectId, NpcTemplate template, Player owner, ItemInstance control, int _currentLevel, long exp)
	{
		super(objectId, template, owner, control, _currentLevel, exp);

		_buffSkills1Lvl = parseSkills(template.getAIParams().getString("buffs_level_1", ""));
		_buffSkills2Lvl = parseSkills(template.getAIParams().getString("buffs_level_2", ""));
		_buffSkills3Lvl = parseSkills(template.getAIParams().getString("buffs_level_3", ""));
		_buffSkills4Lvl = parseSkills(template.getAIParams().getString("buffs_level_4", ""));
	}

	public PetBabyInstance(int objectId, NpcTemplate template, Player owner, ItemInstance control)
	{
		super(objectId, template, owner, control);

		_buffSkills1Lvl = parseSkills(template.getAIParams().getString("buffs_level_1", ""));
		_buffSkills2Lvl = parseSkills(template.getAIParams().getString("buffs_level_2", ""));
		_buffSkills3Lvl = parseSkills(template.getAIParams().getString("buffs_level_3", ""));
		_buffSkills4Lvl = parseSkills(template.getAIParams().getString("buffs_level_4", ""));
	}

	private static Skill[] parseSkills(String data)
	{
		List<Skill> skills = new ArrayList<Skill>();

		int[][] skillsData = StringArrayUtils.stringToIntArray2X(data, ";", "-");
		for(int[] skillData : skillsData)
		{
			int skillLevel = skillData.length > 1 ? skillData[1] : 1;

			EnchantSkillLearn sl = SkillTreeTable.getSkillEnchant(skillData[0], skillLevel);
			if(sl != null)
				skillLevel = SkillTreeTable.convertEnchantLevel(sl.getBaseLevel(), skillLevel, sl.getMaxLevel());

			skills.add(SkillTable.getInstance().getInfo(skillData[0], skillLevel));
		}

		if(skills.isEmpty())
			return Skill.EMPTY_ARRAY;

		return skills.toArray(new Skill[skills.size()]);
	}

	// heal
	private static final int HealTrick = 4717;
	private static final int GreaterHealTrick = 4718;
	private static final int GreaterHeal = 5195;
	private static final int BattleHeal = 5590;
	private static final int Recharge = 5200;

	class ActionTask extends RunnableImpl
	{
		@Override
		public void runImpl() throws Exception
		{
			Skill skill = onActionTask();
			_actionTask = ThreadPoolManager.getInstance().schedule(new ActionTask(), skill == null ? 1000 : skill.getHitTime() * 333 / Math.max(getMAtkSpd(), 1) - 100);
		}
	}

	public Skill[] getBuffs()
	{
		switch(getBuffLevel())
		{
			case 1:
				return _buffSkills1Lvl;
			case 2:
				return _buffSkills2Lvl;
			case 3:
				return _buffSkills3Lvl;
			case 4:
				return _buffSkills4Lvl;
		}
		return Skill.EMPTY_ARRAY;
	}

	public Skill onActionTask()
	{
		try
		{
			Player owner = getPlayer();
			if(!owner.isDead() && !owner.isInvul() && !isCastingNow() || !this.isDead())
			{
				if(getEffectList().getEffectsCountForSkill(5753) > 0) // Awakening
					return null;

				if(getEffectList().getEffectsCountForSkill(5771) > 0) // Buff Control
					return null;

				boolean improved = PetDataTable.isImprovedBabyPet(getNpcId());
				Skill skill = null;

				if(!Config.ALT_PET_HEAL_BATTLE_ONLY || owner.isInCombat())
				{
					// проверка лечения
					double curHp = owner.getCurrentHpPercents();
					if(curHp < 90 && Rnd.chance((100 - curHp) / 3))
						if(curHp < 33) // экстренная ситуация, сильный хил
							skill = SkillTable.getInstance().getInfo(improved ? BattleHeal : GreaterHealTrick, getHealLevel());
						else if(getNpcId() != PetDataTable.IMPROVED_BABY_KOOKABURRA_ID || getNpcId() != PetDataTable.FAIRY_PRINCESS_ID 
								|| getNpcId() != PetDataTable.SPIRIT_SHAMAN_ID)
							skill = SkillTable.getInstance().getInfo(improved ? GreaterHeal : HealTrick, getHealLevel());

					// check RECHARGER
					if(skill == null && getNpcId() == PetDataTable.IMPROVED_BABY_KOOKABURRA_ID || getNpcId() == PetDataTable.FAIRY_PRINCESS_ID
								|| getNpcId() == PetDataTable.SPIRIT_SHAMAN_ID) // RECHARGER only Kookaburra in combat mode
					{
						double curMp = owner.getCurrentMpPercents();
						if(curMp < 66 && Rnd.chance((100 - curMp) / 2))
							skill = SkillTable.getInstance().getInfo(Recharge, getRechargeLevel());
					}

					if(skill != null && skill.checkCondition(PetBabyInstance.this, owner, false, !isFollowMode(), true))
					{
						setTarget(owner);
						getAI().Cast(skill, owner, false, !isFollowMode());
						return skill;
					}
				}

				if(!improved || owner.isInOfflineMode() || owner.getEffectList().getEffectsCountForSkill(5771) > 0)
					return null;

				outer: for(Skill buff : getBuffs())
				{
					if(getCurrentMp() < buff.getMpConsume2())
						continue;

					for(Effect ef : owner.getEffectList().getAllEffects())
						if(checkEffect(ef, buff))
							continue outer;

					if(buff.checkCondition(PetBabyInstance.this, owner, false, !isFollowMode(), true))
					{
						setTarget(owner);
						getAI().Cast(buff, owner, false, !isFollowMode());
						return buff;
					}
					return null;
				}
			}
		}
		catch(Throwable e)
		{
			_log.warn("Pet [#" + getNpcId() + "] a buff task error has occurred: " + e);
			_log.error("", e);
		}
		return null;
	}

	/**
	 * Возвращает true если эффект для скилла уже есть и заново накладывать не надо
	 */
	private boolean checkEffect(Effect ef, Skill skill)
	{
		if(ef == null || !ef.isInUse() || !EffectList.checkStackType(ef.getTemplate(), skill.getEffectTemplates()[0])) // такого скилла нет
			return false;
		if(ef.getStackOrder() < skill.getEffectTemplates()[0]._stackOrder) // старый слабее
			return false;
		if(ef.getTimeLeft() > 10) // старый не слабее и еще не кончается - ждем
			return true;
		if(ef.getNext() != null) // старый не слабее но уже кончается - проверить рекурсией что там зашедулено
			return checkEffect(ef.getNext(), skill);
		return false;
	}

	public synchronized void stopBuffTask()
	{
		if(_actionTask != null)
		{
			_actionTask.cancel(false);
			_actionTask = null;
		}
	}

	public synchronized void startBuffTask()
	{
		if(_actionTask != null)
			stopBuffTask();

		if(_actionTask == null && !isDead())
			_actionTask = ThreadPoolManager.getInstance().schedule(new ActionTask(), 5000);
	}

	public boolean isBuffEnabled()
	{
		return _buffEnabled;
	}

	public void triggerBuff()
	{
		_buffEnabled = !_buffEnabled;
	}

	@Override
	protected void onDeath(Creature killer)
	{
		stopBuffTask();
		super.onDeath(killer);
	}

	@Override
	public void doRevive()
	{
		super.doRevive();
		startBuffTask();
	}

	@Override
	public void unSummon()
	{
		stopBuffTask();
		super.unSummon();
	}

	public int getHealLevel()
	{
		return Math.min(Math.max((getLevel() - getMinLevel()) / ((80 - getMinLevel()) / 12), 1), 12);
	}

	public int getRechargeLevel()
	{
		return Math.min(Math.max((getLevel() - getMinLevel()) / ((80 - getMinLevel()) / 8), 1), 8);
	}

	public int getBuffLevel()
	{
		if(getNpcId() == PetDataTable.FAIRY_PRINCESS_ID)
			return Math.min(Math.max((getLevel() - getMinLevel()) / ((1 - getMinLevel()) / 3), 0), 3);
		return Math.min(Math.max((getLevel() - 1) / 1, 0), 3);
	}

	@Override
	public int getSoulshotConsumeCount()
	{
		return 1;
	}

	@Override
	public int getSpiritshotConsumeCount()
	{
		return 1;
	}
}