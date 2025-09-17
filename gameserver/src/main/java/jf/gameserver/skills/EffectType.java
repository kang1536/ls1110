package jf.gameserver.skills;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import jf.gameserver.model.Effect;
import jf.gameserver.skills.effects.EffectAddSkills;
import jf.gameserver.skills.effects.EffectAgathionRes;
import jf.gameserver.skills.effects.EffectAggression;
import jf.gameserver.skills.effects.EffectArmorBreaker;
import jf.gameserver.skills.effects.EffectHate;
import jf.gameserver.skills.effects.EffectBetray;
import jf.gameserver.skills.effects.EffectBlessNoblesse;
import jf.gameserver.skills.effects.EffectBlockStat;
import jf.gameserver.skills.effects.EffectBluff;
import jf.gameserver.skills.effects.EffectBuff;
import jf.gameserver.skills.effects.EffectCPDamPercent;
import jf.gameserver.skills.effects.EffectCallSkills;
import jf.gameserver.skills.effects.EffectCallSkillsForTime;
import jf.gameserver.skills.effects.EffectCharge;
import jf.gameserver.skills.effects.EffectCharmOfCourage;
import jf.gameserver.skills.effects.EffectCombatPointHealOverTime;
import jf.gameserver.skills.effects.EffectConsumeSoulsOverTime;
import jf.gameserver.skills.effects.EffectCubic;
import jf.gameserver.skills.effects.EffectCurseOfLifeFlow;
import jf.gameserver.skills.effects.EffectDamOverTime;
import jf.gameserver.skills.effects.EffectDamOverTimeLethal;
import jf.gameserver.skills.effects.EffectDebuffImmunity;
import jf.gameserver.skills.effects.EffectDestroySummon;
import jf.gameserver.skills.effects.EffectDisarm;
import jf.gameserver.skills.effects.EffectDiscord;
import jf.gameserver.skills.effects.EffectDispelEffects;
import jf.gameserver.skills.effects.EffectDummy;
import jf.gameserver.skills.effects.EffectDummy2;
import jf.gameserver.skills.effects.EffectDummy3;
import jf.gameserver.skills.effects.EffectEnervation;
import jf.gameserver.skills.effects.EffectFakeDeath;
import jf.gameserver.skills.effects.EffectFear;
import jf.gameserver.skills.effects.EffectGrow;
import jf.gameserver.skills.effects.EffectGiantForceAura;
import jf.gameserver.skills.effects.EffectHPDamPercent;
import jf.gameserver.skills.effects.EffectHeal;
import jf.gameserver.skills.effects.EffectHealBlock;
import jf.gameserver.skills.effects.EffectHealCPPercent;
import jf.gameserver.skills.effects.EffectHealOverTime;
import jf.gameserver.skills.effects.EffectHealPercent;
import jf.gameserver.skills.effects.EffectHourglass;
import jf.gameserver.skills.effects.EffectImmobilize;
import jf.gameserver.skills.effects.EffectInterrupt;
import jf.gameserver.skills.effects.EffectInvisible;
import jf.gameserver.skills.effects.EffectInvulnerable;
import jf.gameserver.skills.effects.EffectLDManaDamOverTime;
import jf.gameserver.skills.effects.EffectLockInventory;
import jf.gameserver.skills.effects.EffectMPDamPercent;
import jf.gameserver.skills.effects.EffectManaDamOverTime;
import jf.gameserver.skills.effects.EffectManaHeal;
import jf.gameserver.skills.effects.EffectManaHealOverTime;
import jf.gameserver.skills.effects.EffectManaHealPercent;
import jf.gameserver.skills.effects.EffectMeditation;
import jf.gameserver.skills.effects.EffectMute;
import jf.gameserver.skills.effects.EffectMuteAll;
import jf.gameserver.skills.effects.EffectMuteAttack;
import jf.gameserver.skills.effects.EffectMutePhisycal;
import jf.gameserver.skills.effects.EffectNegateEffects;
import jf.gameserver.skills.effects.EffectNegateMusic;
import jf.gameserver.skills.effects.EffectParalyze;
import jf.gameserver.skills.effects.EffectPetrification;
import jf.gameserver.skills.effects.EffectRandomHate;
import jf.gameserver.skills.effects.EffectRelax;
import jf.gameserver.skills.effects.EffectRemoveTarget;
import jf.gameserver.skills.effects.EffectRestoration;
import jf.gameserver.skills.effects.EffectRestorationRandom;
import jf.gameserver.skills.effects.EffectRoot;
import jf.gameserver.skills.effects.EffectSalvation;
import jf.gameserver.skills.effects.EffectServitorShare;
import jf.gameserver.skills.effects.EffectSilentMove;
import jf.gameserver.skills.effects.EffectSleep;
import jf.gameserver.skills.effects.EffectDeffenseSpecial;
import jf.gameserver.skills.effects.EffectStun;
import jf.gameserver.skills.effects.EffectSummonHealPercent;
import jf.gameserver.skills.effects.EffectSummonManaHealPercent;
import jf.gameserver.skills.effects.EffectSymbol;
import jf.gameserver.skills.effects.EffectTemplate;
import jf.gameserver.skills.effects.EffectTransformation;
import jf.gameserver.skills.effects.EffectUnAggro;
import jf.gameserver.skills.effects.EffectVitalityDamOverTime;
import jf.gameserver.skills.effects.EffectVitalityStop;
import jf.gameserver.skills.effects.EffectZombiesVsHumans1;
import jf.gameserver.skills.effects.EffectZombiesVsHumans2;
import jf.gameserver.skills.effects.EffectZombiesVsHumans3;
import jf.gameserver.stats.Env;
import jf.gameserver.stats.Stats;

public enum EffectType
{
	// Основные эффекты
	AddSkills(EffectAddSkills.class, null, false),
	AgathionResurrect(EffectAgathionRes.class, null, true),
	Aggression(EffectAggression.class, null, true),
	ArmorBreaker(EffectArmorBreaker.class, null, true),
	Betray(EffectBetray.class, null, Stats.MENTAL_RESIST, Stats.MENTAL_POWER, true),
	BlessNoblesse(EffectBlessNoblesse.class, null, true),
	BlockStat(EffectBlockStat.class, null, true),
	Buff(EffectBuff.class, null, false),
	Bluff(EffectBluff.class, AbnormalEffect.NULL, Stats.MENTAL_RESIST, Stats.MENTAL_POWER, true),
	DebuffImmunity(EffectDebuffImmunity.class, null, true),
	DispelEffects(EffectDispelEffects.class, null, Stats.CANCEL_RESIST, Stats.CANCEL_POWER, true),
	CallSkills(EffectCallSkills.class, null, false),
	CallSkillsForTime(EffectCallSkillsForTime.class, null, false),
	CombatPointHealOverTime(EffectCombatPointHealOverTime.class, null, true),
	ConsumeSoulsOverTime(EffectConsumeSoulsOverTime.class, null, true),
	Charge(EffectCharge.class, null, false),
	CharmOfCourage(EffectCharmOfCourage.class, null, true),
	CPDamPercent(EffectCPDamPercent.class, null, true),
	Cubic(EffectCubic.class, null, true),
	DamOverTime(EffectDamOverTime.class, null, false),
	DamOverTimeLethal(EffectDamOverTimeLethal.class, null, false),
	DestroySummon(EffectDestroySummon.class, null, Stats.MENTAL_RESIST, Stats.MENTAL_POWER, true),
	Disarm(EffectDisarm.class, null, true),
	Discord(EffectDiscord.class, AbnormalEffect.CONFUSED, Stats.MENTAL_RESIST, Stats.MENTAL_POWER, true),
	Enervation(EffectEnervation.class, null, Stats.MENTAL_RESIST, Stats.MENTAL_POWER, false),
	FakeDeath(EffectFakeDeath.class, null, true),
	Fear(EffectFear.class, AbnormalEffect.AFFRAID, Stats.MENTAL_RESIST, Stats.MENTAL_POWER, true),
	GiantForceAura(EffectGiantForceAura.class, null, false),	
	Grow(EffectGrow.class, AbnormalEffect.GROW, false),
	Hate(EffectHate.class, null, false),
	Heal(EffectHeal.class, null, false),
	HealBlock(EffectHealBlock.class, null, true),
	HealCPPercent(EffectHealCPPercent.class, null, true),
	HealOverTime(EffectHealOverTime.class, null, false),
	HealPercent(EffectHealPercent.class, null, false),
	SummonHealPercent(EffectSummonHealPercent.class, null, false),
	HPDamPercent(EffectHPDamPercent.class, null, true),
	IgnoreSkill(EffectBuff.class, null, false),
	Immobilize(EffectImmobilize.class, null, true),
	Interrupt(EffectInterrupt.class, null, true),
	Invulnerable(EffectInvulnerable.class, null, false),
	Invisible(EffectInvisible.class, null, false),
	LockInventory(EffectLockInventory.class, null, false),
	CurseOfLifeFlow(EffectCurseOfLifeFlow.class, null, true),
	LDManaDamOverTime(EffectLDManaDamOverTime.class, null, true),	
	ManaDamOverTime(EffectManaDamOverTime.class, null, true),
	ManaHeal(EffectManaHeal.class, null, false),
	ManaHealOverTime(EffectManaHealOverTime.class, null, false),
	ManaHealPercent(EffectManaHealPercent.class, null, false),
	SummonManaHealPercent(EffectSummonManaHealPercent.class, null, false),
	Meditation(EffectMeditation.class, null, false),
	MPDamPercent(EffectMPDamPercent.class, null, true),
	Mute(EffectMute.class, AbnormalEffect.MUTED, Stats.MENTAL_RESIST, Stats.MENTAL_POWER, true),
	MuteAll(EffectMuteAll.class, AbnormalEffect.MUTED, Stats.MENTAL_RESIST, Stats.MENTAL_POWER, true),
	MuteAttack(EffectMuteAttack.class, AbnormalEffect.MUTED, Stats.MENTAL_RESIST, Stats.MENTAL_POWER, true),
	MutePhisycal(EffectMutePhisycal.class, AbnormalEffect.MUTED, Stats.MENTAL_RESIST, Stats.MENTAL_POWER, true),
	NegateEffects(EffectNegateEffects.class, null, false),
	NegateMusic(EffectNegateMusic.class, null, false),
	Paralyze(EffectParalyze.class, AbnormalEffect.HOLD_1, Stats.PARALYZE_RESIST, Stats.PARALYZE_POWER, true),
	Petrification(EffectPetrification.class, AbnormalEffect.HOLD_2, Stats.PARALYZE_RESIST, Stats.PARALYZE_POWER, true),
	RandomHate(EffectRandomHate.class, null, true),
	Relax(EffectRelax.class, null, true),
	RemoveTarget(EffectRemoveTarget.class, null, true),
	Restoration(EffectRestoration.class, null, true),
	RestorationRandom(EffectRestorationRandom.class, null, true),
	Root(EffectRoot.class, AbnormalEffect.ROOT, Stats.ROOT_RESIST, Stats.ROOT_POWER, true),
	Hourglass(EffectHourglass.class, null, true),
	Salvation(EffectSalvation.class, null, true),
	ServitorShare(EffectServitorShare.class, null, false),
	SilentMove(EffectSilentMove.class, AbnormalEffect.STEALTH, true),
	Sleep(EffectSleep.class, AbnormalEffect.SLEEP, Stats.SLEEP_RESIST, Stats.SLEEP_POWER, true),
	Stun(EffectStun.class, AbnormalEffect.STUN, Stats.STUN_RESIST, Stats.STUN_POWER, true),
	Symbol(EffectSymbol.class, null, false),
	Transformation(EffectTransformation.class, null, true),
	UnAggro(EffectUnAggro.class, null, true),
	Vitality(EffectBuff.class, AbnormalEffect.VITALITY, true),
	VitalityDamOverTime(EffectVitalityDamOverTime.class, AbnormalEffect.VITALITY, true),
	VitalityStop(EffectVitalityStop.class, null, true),
	DeffenseSpecial(EffectDeffenseSpecial.class, null, false),
	ZombiesVsHumans1(EffectZombiesVsHumans1.class, null, false),
	ZombiesVsHumans2(EffectZombiesVsHumans2.class, null, false),
	ZombiesVsHumans3(EffectZombiesVsHumans3.class, null, false),	
	Dummy(EffectDummy.class, null, false),
	Dummy2(EffectDummy2.class, null, false),
	Dummy3(EffectDummy3.class, null, false),
	VitalityMaintenance(EffectBuff.class, AbnormalEffect.VITALITY, true),
	// Сделать потом
	//AutoCp(EffectAutoCp.class, null, true),
	//BlockAction(EffectBlockAction.class, null, false),  
	//ChatBlock(EffectChatBlock.class, null, false),

	// Производные от основных эффектов
	Poison(EffectDamOverTime.class, null, Stats.POISON_RESIST, Stats.POISON_POWER, false),
	PoisonLethal(EffectDamOverTimeLethal.class, null, Stats.POISON_RESIST, Stats.POISON_POWER, false),
	Bleed(EffectDamOverTime.class, null, Stats.BLEED_RESIST, Stats.BLEED_POWER, false),
	Debuff(EffectBuff.class, null, false),
	WatcherGaze(EffectBuff.class, null, false),

	AbsorbDamageToEffector(EffectBuff.class, null, false), // абсорбирует часть дамага к еффектора еффекта
	AbsorbDamageToMp(EffectBuff.class, AbnormalEffect.S_ARCANE_SHIELD, false), // абсорбирует часть дамага в мп
	AbsorbDamageToSummon(EffectLDManaDamOverTime.class, null, true); // абсорбирует часть дамага к сумону

	private final Constructor<? extends Effect> _constructor;
	private final AbnormalEffect _abnormal;
	private final Stats _resistType;
	private final Stats _attributeType;
	private final boolean _isRaidImmune;

	private EffectType(Class<? extends Effect> clazz, AbnormalEffect abnormal, boolean isRaidImmune)
	{
		this(clazz, abnormal, null, null, isRaidImmune);
	}

	private EffectType(Class<? extends Effect> clazz, AbnormalEffect abnormal, Stats resistType, Stats attributeType, boolean isRaidImmune)
	{
		try
		{
			_constructor = clazz.getConstructor(Env.class, EffectTemplate.class);
		}
		catch(NoSuchMethodException e)
		{
			throw new Error(e);
		}
		_abnormal = abnormal;
		_resistType = resistType;
		_attributeType = attributeType;
		_isRaidImmune = isRaidImmune;
	}

	public AbnormalEffect getAbnormal()
	{
		return _abnormal;
	}

	public Stats getResistType()
	{
		return _resistType;
	}

	public Stats getAttributeType()
	{
		return _attributeType;
	}

	public boolean isRaidImmune()
	{
		return _isRaidImmune;
	}

	public Effect makeEffect(Env env, EffectTemplate template) throws IllegalArgumentException, InstantiationException, IllegalAccessException, InvocationTargetException
	{
		return _constructor.newInstance(env, template);
	}
}