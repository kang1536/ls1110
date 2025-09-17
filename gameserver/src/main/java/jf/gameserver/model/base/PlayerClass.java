package jf.gameserver.model.base;

import static jf.gameserver.model.base.ClassLevel.NONE;
import static jf.gameserver.model.base.ClassLevel.THIRD;
import static jf.gameserver.model.base.ClassLevel.FIRST;
import static jf.gameserver.model.base.ClassLevel.SECOND;
import static jf.gameserver.model.base.ClassType.FIGHTER;
import static jf.gameserver.model.base.ClassType.MYSTIC;
import static jf.gameserver.model.base.ClassType.PRIEST;
import static jf.gameserver.model.base.Race.DARKELF;
import static jf.gameserver.model.base.Race.DWARF;
import static jf.gameserver.model.base.Race.ELF;
import static jf.gameserver.model.base.Race.HUMAN;
import static jf.gameserver.model.base.Race.KAMAEL;
import static jf.gameserver.model.base.Race.ORC;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Set;

public enum PlayerClass
{
	Humanfighter(HUMAN, FIGHTER, NONE), //0
	Warrior(HUMAN, FIGHTER, FIRST), //1
	Gladiator(HUMAN, FIGHTER, SECOND), //2
	Warlord(HUMAN, FIGHTER, SECOND), //3
	HumanKnight(HUMAN, FIGHTER, FIRST), //4
	Paladin(HUMAN, FIGHTER, SECOND), //5
	DarkAvenger(HUMAN, FIGHTER, SECOND), //6
	Rogue(HUMAN, FIGHTER, FIRST), //7
	TreasureHunter(HUMAN, FIGHTER, SECOND), //8
	Hawkeye(HUMAN, FIGHTER, SECOND), //9
	Humanmystic(HUMAN, MYSTIC, NONE), //10
	HumanWizard(HUMAN, MYSTIC, FIRST), //11
	Sorceror(HUMAN, MYSTIC, SECOND), //12
	Necromancer(HUMAN, MYSTIC, SECOND), //13
	Warlock(HUMAN, MYSTIC, SECOND), //14
	Cleric(HUMAN, PRIEST, FIRST), //15
	Bishop(HUMAN, PRIEST, SECOND), //16
	Prophet(HUMAN, PRIEST, SECOND), //17

	Elvenfighter(ELF, FIGHTER, NONE), //18
	ElvenKnight(ELF, FIGHTER, FIRST), //19
	TempleKnight(ELF, FIGHTER, SECOND), //20
	Swordsinger(ELF, FIGHTER, SECOND), //21
	ElvenScout(ELF, FIGHTER, FIRST), //22
	Plainswalker(ELF, FIGHTER, SECOND), //23
	SilverRanger(ELF, FIGHTER, SECOND), //24
	Elvenmystic(ELF, MYSTIC, NONE), //25
	ElvenWizard(ELF, MYSTIC, FIRST), //26
	Spellsinger(ELF, MYSTIC, SECOND), //27
	ElementalSummoner(ELF, MYSTIC, SECOND), //28
	ElvenOracle(ELF, PRIEST, FIRST), //29
	ElvenElder(ELF, PRIEST, SECOND), //30

	DarkElvenfighter(DARKELF, FIGHTER, NONE), //31
	PalusKnight(DARKELF, FIGHTER, FIRST), //32
	ShillienKnight(DARKELF, FIGHTER, SECOND), //33
	Bladedancer(DARKELF, FIGHTER, SECOND), //34
	Assassin(DARKELF, FIGHTER, FIRST), //35
	AbyssWalker(DARKELF, FIGHTER, SECOND), //36
	PhantomRanger(DARKELF, FIGHTER, SECOND), //37
	DarkElvenmystic(DARKELF, MYSTIC, NONE), //38
	DarkElvenWizard(DARKELF, MYSTIC, FIRST), //39
	Spellhowler(DARKELF, MYSTIC, SECOND), //40
	PhantomSummoner(DARKELF, MYSTIC, SECOND), //41
	ShillienOracle(DARKELF, PRIEST, FIRST), //42
	ShillienElder(DARKELF, PRIEST, SECOND), //43

	Orcfighter(ORC, FIGHTER, NONE), //44
	orcRaider(ORC, FIGHTER, FIRST), //45
	Destroyer(ORC, FIGHTER, SECOND), //46
	orcMonk(ORC, FIGHTER, FIRST), //47
	Tyrant(ORC, FIGHTER, SECOND), //48
	orcmystic(ORC, MYSTIC, NONE), //49
	orcShaman(ORC, MYSTIC, FIRST), //50
	Overlord(ORC, MYSTIC, SECOND), //51
	Warcryer(ORC, MYSTIC, SECOND), //52

	Dwarvenfighter(DWARF, FIGHTER, NONE), //53
	DwarvenScavenger(DWARF, FIGHTER, FIRST), //54
	BountyHunter(DWARF, FIGHTER, SECOND), //55
	DwarvenArtisan(DWARF, FIGHTER, FIRST), //56
	Warsmith(DWARF, FIGHTER, SECOND), //57

	DummyEntry1(null, null, null), //58
	DummyEntry2(null, null, null), //59
	DummyEntry3(null, null, null), //60
	DummyEntry4(null, null, null), //61
	DummyEntry5(null, null, null), //62
	DummyEntry6(null, null, null), //63
	DummyEntry7(null, null, null), //64
	DummyEntry8(null, null, null), //65
	DummyEntry9(null, null, null), //66
	DummyEntry10(null, null, null), //67
	DummyEntry11(null, null, null), //68
	DummyEntry12(null, null, null), //69
	DummyEntry13(null, null, null), //70
	DummyEntry14(null, null, null), //71
	DummyEntry15(null, null, null), //72
	DummyEntry16(null, null, null), //73
	DummyEntry17(null, null, null), //74
	DummyEntry18(null, null, null), //75
	DummyEntry19(null, null, null), //76
	DummyEntry20(null, null, null), //77
	DummyEntry21(null, null, null), //78
	DummyEntry22(null, null, null), //79
	DummyEntry23(null, null, null), //80
	DummyEntry24(null, null, null), //81
	DummyEntry25(null, null, null), //82
	DummyEntry26(null, null, null), //83
	DummyEntry27(null, null, null), //84
	DummyEntry28(null, null, null), //85
	DummyEntry29(null, null, null), //86
	DummyEntry30(null, null, null), //87

	Duelist(HUMAN, FIGHTER, THIRD), //88
	Dreadnought(HUMAN, FIGHTER, THIRD), //89
	PhoenixKnight(HUMAN, FIGHTER, THIRD), //90
	HellKnight(HUMAN, FIGHTER, THIRD), //91
	Sagittarius(HUMAN, FIGHTER, THIRD), //92
	Adventurer(HUMAN, FIGHTER, THIRD), //93
	Archmage(HUMAN, MYSTIC, THIRD), //94
	Soultaker(HUMAN, MYSTIC, THIRD), //95
	ArcanaLord(HUMAN, MYSTIC, THIRD), //96
	Cardinal(HUMAN, PRIEST, THIRD), //97
	Hierophant(HUMAN, PRIEST, THIRD), //98

	EvaTemplar(ELF, FIGHTER, THIRD), //99
	SwordMuse(ELF, FIGHTER, THIRD), //100
	WindRider(ELF, FIGHTER, THIRD), //101
	MoonlightSentinel(ELF, FIGHTER, THIRD), //102
	mysticMuse(ELF, MYSTIC, THIRD), //103
	ElementalMaster(ELF, MYSTIC, THIRD), //104
	EvaSaint(ELF, PRIEST, THIRD), //105

	ShillienTemplar(DARKELF, FIGHTER, THIRD), //106
	SpectralDancer(DARKELF, FIGHTER, THIRD), //107
	GhostHunter(DARKELF, FIGHTER, THIRD), //108
	GhostSentinel(DARKELF, FIGHTER, THIRD), //109
	StormScreamer(DARKELF, MYSTIC, THIRD), //110
	SpectralMaster(DARKELF, MYSTIC, THIRD), //111
	ShillienSaint(DARKELF, PRIEST, THIRD), //112

	Titan(ORC, FIGHTER, THIRD), //113
	GrandKhauatari(ORC, FIGHTER, THIRD), //114
	Dominator(ORC, MYSTIC, THIRD), //115
	Doomcryer(ORC, MYSTIC, THIRD), //116

	FortuneSeeker(DWARF, FIGHTER, THIRD), //117
	Maestro(DWARF, FIGHTER, THIRD), //118

	DummyEntry31(null, null, null), //119
	DummyEntry32(null, null, null), //120
	DummyEntry33(null, null, null), //121
	DummyEntry34(null, null, null), //122

	/** Kamael */
	MaleSoldier(KAMAEL, FIGHTER, NONE), // 123
	FemaleSoldier(KAMAEL, FIGHTER, NONE), //124
	Troopier(KAMAEL, FIGHTER, FIRST), // 125
	Warder(KAMAEL, FIGHTER, FIRST), //126
	Berserker(KAMAEL, FIGHTER, SECOND), //127
	MaleSoulbreaker(KAMAEL, FIGHTER, SECOND), //128
	FemaleSoulbreaker(KAMAEL, FIGHTER, SECOND), //129
	Arbalester(KAMAEL, FIGHTER, SECOND), //130

	/** kamael */
	Doombringer(KAMAEL, FIGHTER, THIRD), //131
	MaleSoulHound(KAMAEL, FIGHTER, THIRD), //132
	FemaleSoulHound(KAMAEL, FIGHTER, THIRD), //133
	Trickster(KAMAEL, FIGHTER, THIRD), //134
	Inspector(KAMAEL, FIGHTER, SECOND), //135
	Judicator(KAMAEL, FIGHTER, THIRD); //136

	public static final PlayerClass[] VALUES = values();

	private Race _race;
	private ClassLevel _level;
	private ClassType _type;

	private static final Set<PlayerClass> mainSubclassSet;
	private static final Set<PlayerClass> kamaelSubclassSet;
	private static final Set<PlayerClass> neverSubclassed = EnumSet.of(Overlord, Warsmith);

	private static final Set<PlayerClass> subclasseSet1 = EnumSet.of(DarkAvenger, Paladin, TempleKnight, ShillienKnight);
	private static final Set<PlayerClass> subclasseSet2 = EnumSet.of(TreasureHunter, AbyssWalker, Plainswalker);
	private static final Set<PlayerClass> subclasseSet3 = EnumSet.of(Hawkeye, SilverRanger, PhantomRanger);
	private static final Set<PlayerClass> subclasseSet4 = EnumSet.of(Warlock, ElementalSummoner, PhantomSummoner);
	private static final Set<PlayerClass> subclasseSet5 = EnumSet.of(Sorceror, Spellsinger, Spellhowler);

	/** kamael SubClasses */
	private static final Set<PlayerClass> subclasseSet6 = EnumSet.of(Inspector);

	private static final EnumMap<PlayerClass, Set<PlayerClass>> subclassSetMap = new EnumMap<PlayerClass, Set<PlayerClass>>(PlayerClass.class);

	static
	{
		kamaelSubclassSet = getSet(KAMAEL, SECOND);

		Set<PlayerClass> subclasses = getSet(null, SECOND);
		subclasses.removeAll(neverSubclassed);
		subclasses.removeAll(kamaelSubclassSet);

		mainSubclassSet = subclasses;

		subclassSetMap.put(DarkAvenger, subclasseSet1);
		subclassSetMap.put(HellKnight, subclasseSet1);
		subclassSetMap.put(Paladin, subclasseSet1);
		subclassSetMap.put(PhoenixKnight, subclasseSet1);
		subclassSetMap.put(TempleKnight, subclasseSet1);
		subclassSetMap.put(EvaTemplar, subclasseSet1);
		subclassSetMap.put(ShillienKnight, subclasseSet1);
		subclassSetMap.put(ShillienTemplar, subclasseSet1);

		subclassSetMap.put(TreasureHunter, subclasseSet2);
		subclassSetMap.put(Adventurer, subclasseSet2);
		subclassSetMap.put(AbyssWalker, subclasseSet2);
		subclassSetMap.put(GhostHunter, subclasseSet2);
		subclassSetMap.put(Plainswalker, subclasseSet2);
		subclassSetMap.put(WindRider, subclasseSet2);

		subclassSetMap.put(Hawkeye, subclasseSet3);
		subclassSetMap.put(Sagittarius, subclasseSet3);
		subclassSetMap.put(SilverRanger, subclasseSet3);
		subclassSetMap.put(MoonlightSentinel, subclasseSet3);
		subclassSetMap.put(PhantomRanger, subclasseSet3);
		subclassSetMap.put(GhostSentinel, subclasseSet3);

		subclassSetMap.put(Warlock, subclasseSet4);
		subclassSetMap.put(ArcanaLord, subclasseSet4);
		subclassSetMap.put(ElementalSummoner, subclasseSet4);
		subclassSetMap.put(ElementalMaster, subclasseSet4);
		subclassSetMap.put(PhantomSummoner, subclasseSet4);
		subclassSetMap.put(SpectralMaster, subclasseSet4);

		subclassSetMap.put(Sorceror, subclasseSet5);
		subclassSetMap.put(Archmage, subclasseSet5);
		subclassSetMap.put(Spellsinger, subclasseSet5);
		subclassSetMap.put(mysticMuse, subclasseSet5);
		subclassSetMap.put(Spellhowler, subclasseSet5);
		subclassSetMap.put(StormScreamer, subclasseSet5);

		subclassSetMap.put(Doombringer, subclasseSet6);
		subclassSetMap.put(MaleSoulHound, subclasseSet6);
		subclassSetMap.put(FemaleSoulHound, subclasseSet6);
		subclassSetMap.put(Trickster, subclasseSet6);

		subclassSetMap.put(Duelist, EnumSet.of(Gladiator));
		subclassSetMap.put(Dreadnought, EnumSet.of(Warlord));
		subclassSetMap.put(Soultaker, EnumSet.of(Necromancer));
		subclassSetMap.put(Cardinal, EnumSet.of(Bishop));
		subclassSetMap.put(Hierophant, EnumSet.of(Prophet));
		subclassSetMap.put(SwordMuse, EnumSet.of(Swordsinger));
		subclassSetMap.put(EvaSaint, EnumSet.of(ElvenElder));
		subclassSetMap.put(SpectralDancer, EnumSet.of(Bladedancer));
		subclassSetMap.put(Titan, EnumSet.of(Destroyer));
		subclassSetMap.put(GrandKhauatari, EnumSet.of(Tyrant));
		subclassSetMap.put(Dominator, EnumSet.of(Overlord));
		subclassSetMap.put(Doomcryer, EnumSet.of(Warcryer));
	}

	PlayerClass(Race race, ClassType type, ClassLevel level)
	{
		_race = race;
		_level = level;
		_type = type;
	}

	public final Set<PlayerClass> getAvailableSubclasses()
	{
		if(_race == Race.KAMAEL)
			return EnumSet.copyOf(kamaelSubclassSet);

		Set<PlayerClass> subclasses = null;

		if(_level == SECOND || _level == THIRD)
		{
			subclasses = EnumSet.copyOf(mainSubclassSet);

			subclasses.removeAll(neverSubclassed);
			subclasses.remove(this);

			switch(_race)
			{
				case ELF:
					subclasses.removeAll(getSet(DARKELF, SECOND));
					break;
				case DARKELF:
					subclasses.removeAll(getSet(ELF, SECOND));
					break;
			}

			Set<PlayerClass> unavailableClasses = subclassSetMap.get(this);

			if(unavailableClasses != null)
				subclasses.removeAll(unavailableClasses);
		}

		return subclasses;
	}

	public static EnumSet<PlayerClass> getSet(Race race, ClassLevel level)
	{
		EnumSet<PlayerClass> allOf = EnumSet.noneOf(PlayerClass.class);

		for(PlayerClass playerClass : EnumSet.allOf(PlayerClass.class))
			if(race == null || playerClass.isOfRace(race))
				if(level == null || playerClass.isOfLevel(level))
					allOf.add(playerClass);

		return allOf;
	}
	
    public ClassType getType() 
	{
        return _type;
    }	
	
	public final Race getRace()
	{
		return _race;
	}	

	public final boolean isOfRace(Race race)
	{
		return _race == race;
	}

	public final boolean isOfType(ClassType type)
	{
		return _type == type;
	}

	public final boolean isOfLevel(ClassLevel level)
	{
		return _level == level;
	}

	public static boolean areClassesComportable(PlayerClass c1, PlayerClass c2)
	{
		if(c1.isOfRace(Race.KAMAEL) != c2.isOfRace(Race.KAMAEL))
			return false; 
		if(c1.isOfRace(Race.ELF) && c2.isOfRace(Race.DARKELF) || c1.isOfRace(Race.DARKELF) && c2.isOfRace(Race.ELF))
			return false; 
		if(c1 == PlayerClass.Overlord || c1 == PlayerClass.Warsmith || c2 == PlayerClass.Overlord || c2 == PlayerClass.Warsmith)
			return false;
		if(subclassSetMap.get(c1) == subclassSetMap.get(c2))
			return false;
		return true;
	}
}