package jf.gameserver.model.pledge;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import jf.commons.collections.JoinedIterator;
import jf.commons.dbutils.DbUtils;
import jf.commons.time.cron.SchedulingPattern;
import jf.gameserver.Config;
import jf.gameserver.cache.CrestCache;
import jf.gameserver.cache.Msg;
import jf.gameserver.data.xml.holder.ResidenceHolder;
import jf.gameserver.database.DatabaseFactory;
import jf.gameserver.database.mysql;
import jf.gameserver.model.Effect;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.entity.boat.ClanAirShip;
import jf.gameserver.model.entity.residence.Castle;
import jf.gameserver.model.entity.residence.Fortress;
import jf.gameserver.model.entity.residence.ResidenceType;
import jf.gameserver.model.items.ClanWarehouse;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.World;
import jf.gameserver.network.l2.components.CustomMessage;
import jf.gameserver.network.l2.components.IStaticPacket;
import jf.gameserver.network.l2.s2c.L2GameServerPacket;
import jf.gameserver.network.l2.s2c.PledgeReceiveSubPledgeCreated;
import jf.gameserver.network.l2.s2c.PledgeShowInfoUpdate;
import jf.gameserver.network.l2.s2c.PledgeShowMemberListAll;
import jf.gameserver.network.l2.s2c.PledgeShowMemberListDeleteAll;
import jf.gameserver.network.l2.s2c.PledgeSkillList;
import jf.gameserver.network.l2.s2c.PledgeSkillListAdd;
import jf.gameserver.network.l2.s2c.PledgeStatusChanged;
import jf.gameserver.model.entity.events.impl.DominionSiegeEvent;
import jf.gameserver.network.l2.s2c.JoinPledge;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.data.xml.holder.EventHolder;
import jf.gameserver.network.l2.s2c.PledgeShowMemberListAdd;
import jf.gameserver.network.l2.s2c.SkillList;
import jf.gameserver.skills.effects.EffectTemplate;
import jf.gameserver.stats.Env;
import jf.gameserver.tables.ClanTable;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.network.l2.s2c.SystemMessage2;
import jf.gameserver.utils.Log;
import jf.gameserver.utils.SiegeUtils;

import org.napile.primitive.maps.IntObjectMap;
import org.napile.primitive.maps.impl.CTreeIntObjectMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Clan implements Iterable<UnitMember>
{
	private static final Logger _log = LoggerFactory.getLogger(Clan.class);

	private final int _clanId;

	private int _allyId;
	private int _level;

	private int _hasCastle;
	private int _castleDefendCount;

	private int _hasFortress;
	private int _hasHideout;
	private int _warDominion;

	private int _crestId;
	private int _crestLargeId;

	private long _expelledMemberTime;
	private long _leavedAllyTime;
	private long _dissolvedAllyTime;
	private long _disbandEndTime;  // время удаления клана
	private long _disbandPenaltyTime; // время окончания штрафа на удаления клана
	private ClanAirShip _airship;
	private boolean _airshipLicense;
	private int _airshipFuel;
    private Player _event_member;	

	// all these in milliseconds
	public static long EXPELLED_MEMBER_PENALTY = Config.CLAN_EXPELLED_MEMBER_PENALTY * 60 * 60 * 1000L; // 24
	public static long LEAVED_ALLY_PENALTY = Config.CLAN_LEAVED_ALLY_PENALTY * 60 * 60 * 1000L; // 24
	public static long DISSOLVED_ALLY_PENALTY = Config.CLAN_DISSOLVED_ALLY_PENALTY * 60 * 60 * 1000L; // 24
	public static long DISBAND_PENALTY = 7 * 24 * 60 * 60 * 1000L;

	public static SchedulingPattern DISBAND_TIME_PATTERN = new SchedulingPattern(Config.CLAN_DELETE_TIME);
	public static SchedulingPattern CHANGE_LEADER_TIME_PATTERN = new SchedulingPattern(Config.CLAN_CHANGE_LEADER_TIME);

	// for player
	public static long JOIN_PLEDGE_PENALTY = 1 * 24 * 60 * 60 * 1000L;
	public static long CREATE_PLEDGE_PENALTY = 10 * 24 * 60 * 60 * 1000L;

	private final ClanWarehouse _warehouse;
	private int _whBonus = 0;
	private String _notice = null;

	private List<Clan> _atWarWith = new ArrayList<Clan>();
	private List<Clan> _underAttackFrom = new ArrayList<Clan>();

	protected IntObjectMap<Skill> _skills = new CTreeIntObjectMap<Skill>();
	protected IntObjectMap<RankPrivs> _privs = new CTreeIntObjectMap<RankPrivs>();
	protected IntObjectMap<SubUnit> _subUnits = new CTreeIntObjectMap<SubUnit>();
	private ArrayList<SinglePetition> _petitions = new ArrayList<SinglePetition>();
	private List<Integer> _classesNeeded = new ArrayList<Integer>();	
	private String[] _questions = new String[8];
	private boolean _recruting = false;	

	private int _reputation = 0;
	
	private final static Skill _clanLeaderSkill = SkillTable.getInstance().getInfo(19009, 1);	

	//	Clan Privileges: system
	public static final int CP_NOTHING = 0;
	public static final int CP_CL_INVITE_CLAN = 2; // Join clan
	public static final int CP_CL_MANAGE_TITLES = 4; // Give a title
	public static final int CP_CL_WAREHOUSE_SEARCH = 8; // View warehouse content
	public static final int CP_CL_MANAGE_RANKS = 16; // manage clan ranks
	public static final int CP_CL_CLAN_WAR = 32;
	public static final int CP_CL_DISMISS = 64;
	public static final int CP_CL_EDIT_CREST = 128; // Edit clan crest
	public static final int CP_CL_APPRENTICE = 256;
	public static final int CP_CL_TROOPS_FAME = 512;
	public static final int CP_CL_SUMMON_AIRSHIP = 1024;

	//	Clan Privileges: clan hall
	public static final int CP_CH_ENTRY_EXIT = 2048; // open a door
	public static final int CP_CH_USE_FUNCTIONS = 4096;
	public static final int CP_CH_AUCTION = 8192;
	public static final int CP_CH_DISMISS = 16384; // Выгнать чужаков из КХ
	public static final int CP_CH_SET_FUNCTIONS = 32768;

	//	Clan Privileges: castle/fotress
	public static final int CP_CS_ENTRY_EXIT = 65536;
	public static final int CP_CS_MANOR_ADMIN = 131072;
	public static final int CP_CS_MANAGE_SIEGE = 262144;
	public static final int CP_CS_USE_FUNCTIONS = 524288;
	public static final int CP_CS_DISMISS = 1048576; // Выгнать чужаков из замка/форта
	public static final int CP_CS_TAXES = 2097152;
	public static final int CP_CS_MERCENARIES = 4194304;
	public static final int CP_CS_SET_FUNCTIONS = 8388606;
	public static final int CP_ALL = 16777214;

	public static final int RANK_FIRST = 1;
	public static final int RANK_LAST = 9;

	// Sub-unit types
	public static final int SUBUNIT_NONE 		= Byte.MIN_VALUE;
	public static final int SUBUNIT_ACADEMY 	= -1;
	public static final int SUBUNIT_MAIN_CLAN 	= 0;
	public static final int SUBUNIT_ROYAL1 		= 100;
	public static final int SUBUNIT_ROYAL2 		= 200;
	public static final int SUBUNIT_KNIGHT1 	= 1001;
	public static final int SUBUNIT_KNIGHT2 	= 1002;
	public static final int SUBUNIT_KNIGHT3 	= 2001;
	public static final int SUBUNIT_KNIGHT4 	= 2002;

	private final static ClanReputationComparator REPUTATION_COMPARATOR = new ClanReputationComparator();
	/** Количество мест в таблице рангов кланов */
	private final static int REPUTATION_PLACES = 100;

	/**
	 * Конструктор используется только внутри для восстановления из базы
	 */
	public Clan(int clanId)
	{
		_clanId = clanId;
		_level = Config.CLAN_MIN_LEVEL;
		initializePrivs();
		_warehouse = new ClanWarehouse(this);
		_warehouse.restore();
	}

	public int getClanId()
	{
		return _clanId;
	}

	public int getLeaderId()
	{
		return getLeaderId(SUBUNIT_MAIN_CLAN);
	}

	public UnitMember getLeader()
	{
		return getLeader(SUBUNIT_MAIN_CLAN);
	}

	public String getLeaderName()
	{
		return getLeaderName(SUBUNIT_MAIN_CLAN);
	}

	public String getName()
	{
		return getUnitName(SUBUNIT_MAIN_CLAN);
	}

	public UnitMember getAnyMember(int id)
	{
		for(SubUnit unit : getAllSubUnits())
		{
			UnitMember m = unit.getUnitMember(id);
			if(m != null)
			{
				return m;
			}
		}
		return null;
	}

	public UnitMember getAnyMember(String name)
	{
		for(SubUnit unit : getAllSubUnits())
		{
			UnitMember m = unit.getUnitMember(name);
			if(m != null)
			{
				return m;
			}
		}
		return null;
	}

	public int getAllSize()
	{
		int size = 0;

		for(SubUnit unit : getAllSubUnits())
		{
			size += unit.size();
		}

		return size;
	}

	public String getUnitName(int unitType)
	{
		if(unitType == SUBUNIT_NONE || !_subUnits.containsKey(unitType))
		{
			return StringUtils.EMPTY;
		}

		return getSubUnit(unitType).getName();
	}

	public String getLeaderName(int unitType)
	{
		if(unitType == SUBUNIT_NONE || !_subUnits.containsKey(unitType))
		{
			return StringUtils.EMPTY;
		}

		return getSubUnit(unitType).getLeaderName();
	}

	public int getLeaderId(int unitType)
	{
		if(unitType == SUBUNIT_NONE || !_subUnits.containsKey(unitType))
		{
			return 0;
		}

		return getSubUnit(unitType).getLeaderObjectId();
	}

	public UnitMember getLeader(int unitType)
	{
		if(unitType == SUBUNIT_NONE || !_subUnits.containsKey(unitType))
		{
			return null;
		}

		return getSubUnit(unitType).getLeader();
	}

	public void flush()
	{
		for(UnitMember member : this)
			removeClanMember(member.getObjectId());
		_warehouse.writeLock();
		try
		{
			for(ItemInstance item : _warehouse.getItems())
				_warehouse.destroyItem(item);
		}
		finally
		{
			_warehouse.writeUnlock();
		}
		if(_hasCastle != 0)
			ResidenceHolder.getInstance().getResidence(Castle.class, _hasCastle).changeOwner(null);
		if(_hasFortress != 0)
			ResidenceHolder.getInstance().getResidence(Fortress.class, _hasFortress).changeOwner(null);
	}

	public void removeClanMember(int id)
	{
		if(id == getLeaderId(SUBUNIT_MAIN_CLAN))
			return;

		// удаляем реквест на смену лидера - если он вышел из клана
		ClanChangeLeaderRequest changeLeaderRequest = ClanTable.getInstance().getRequest(getClanId());
		if(changeLeaderRequest != null && changeLeaderRequest.getNewLeaderId() == id)
			ClanTable.getInstance().cancelRequest(changeLeaderRequest, false);

		for(SubUnit unit : getAllSubUnits())
		{
			if(unit.isUnitMember(id))
			{
				removeClanMember(unit.getType(), id);
				break;
			}
		}
	}

	public void removeClanMember(int subUnitId, int objectId)
	{
		SubUnit subUnit = getSubUnit(subUnitId);
		if(subUnit == null)
			return;

		subUnit.removeUnitMember(objectId);
	}

	public List<UnitMember> getAllMembers()
	{
		Collection<SubUnit> units = getAllSubUnits();
		int size = 0;

		for(SubUnit unit : units)
		{
			size += unit.size();
		}
		List<UnitMember> members = new ArrayList<UnitMember>(size);

		for(SubUnit unit : units)
		{
			members.addAll(unit.getUnitMembers());
		}
		return members;
	}
	
    public List<UnitMember> getAllMembers1() 
	{
        List<UnitMember> members = new ArrayList<UnitMember>();
        Collection<SubUnit> units = this.getAllSubUnits();
		
        for (SubUnit unit : units) 
		{
            members.addAll(unit.getUnitMembers());
        }
        return members;
    }	

	public List<Player> getOnlineMembers(int exclude)
	{
		final List<Player> result = new ArrayList<Player>(getAllSize() - 1);

		for(final UnitMember temp : this)
		{
			if(temp != null && temp.isOnline() && temp.getObjectId() != exclude)
				result.add(temp.getPlayer());
		}

		return result;
	}

	public int getAllyId()
	{
		return _allyId;
	}

	public int getLevel()
	{
		return _level;
	}

	/**
	 * Возвращает замок, которым владеет клан
	 * @return ID замка
	 */
	public int getCastle()
	{
		return _hasCastle;
	}

	/**
	 * Возвращает крепость, которой владеет клан
	 * @return ID крепости
	 */
	public int getHasFortress()
	{
		return _hasFortress;
	}

	/**
	 * Возвращает кланхолл, которым владеет клан
	 * @return ID кланхолла
	 */
	public int getHasHideout()
	{
		return _hasHideout;
	}

	public int getResidenceId(ResidenceType r)
	{
		switch(r)
		{
			case Castle:
				return _hasCastle;
			case Fortress:
				return _hasFortress;
			case ClanHall:
				return _hasHideout;
			default:
				return 0;
		}
	}

	public void setAllyId(int allyId)
	{
		_allyId = allyId;
	}

	/**
	 * Устанавливает замок, которым владеет клан.<BR>
	 * Одновременно владеть и замком и крепостью нельзя
	 * @param castle ID замка
	 */
	public void setHasCastle(int castle)
	{
		if(_hasFortress == 0)
			_hasCastle = castle;
	}

	/**
	 * Устанавливает крепость, которой владеет клан.<BR>
	 * Одновременно владеть и крепостью и замком нельзя
	 * @param fortress ID крепости
	 */
	public void setHasFortress(int fortress)
	{
		if(_hasCastle == 0)
			_hasFortress = fortress;
	}

	public void setHasHideout(int hasHideout)
	{
		_hasHideout = hasHideout;
	}

	public void setLevel(int level)
	{
		_level = level;
	}

	public boolean isAnyMember(int id)
	{
		for(SubUnit unit : getAllSubUnits())
		{
			if(unit.isUnitMember(id))
			{
				return true;
			}
		}
		return false;
	}

	public void updateClanInDB()
	{
		if(getLeaderId() == 0)
		{
			_log.warn("updateClanInDB with empty LeaderId");
			Thread.dumpStack();
			return;
		}

		if(getClanId() == 0)
		{
			_log.warn("updateClanInDB with empty ClanId");
			Thread.dumpStack();
			return;
		}
		Connection con = null;
		PreparedStatement statement = null;
		try
		{
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("UPDATE clan_data SET ally_id=?,reputation_score=?,expelled_member=?,leaved_ally=?,dissolved_ally=?,clan_level=?,warehouse=?,airship=?,castle_defend_count=?,disband_end=?,disband_penalty=? WHERE clan_id=?");
			statement.setInt(1, getAllyId());
			statement.setInt(2, getReputationScore());
			statement.setLong(3, getExpelledMemberTime() / 1000);
			statement.setLong(4, getLeavedAllyTime() / 1000);
			statement.setLong(5, getDissolvedAllyTime() / 1000);
			statement.setInt(6, _level);
			statement.setInt(7, getWhBonus());
			statement.setInt(8, isHaveAirshipLicense() ? getAirshipFuel() : -1);
			statement.setInt(9, getCastleDefendCount());
			statement.setInt(10, (int)(getDisbandEndTime() / 1000L));
			statement.setInt(11, (int)(getDisbandPenaltyTime() / 1000L));
			statement.setInt(12, getClanId());
			statement.execute();
		}
		catch(Exception e)
		{
			_log.warn("error while updating clan '" + getClanId() + "' data in db");
			_log.error("", e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement);
		}
	}

	public void store()
	{
		Connection con = null;
		PreparedStatement statement = null;
		try
		{
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("INSERT INTO clan_data (clan_id,clan_level,hasCastle,hasFortress,hasHideout,ally_id,expelled_member,leaved_ally,dissolved_ally,airship) values (?,?,?,?,?,?,?,?,?,?)");
			statement.setInt(1, _clanId);
			statement.setInt(2, _level);
			statement.setInt(3, _hasCastle);
			statement.setInt(4, _hasFortress);
			statement.setInt(5, _hasHideout);
			statement.setInt(6, _allyId);
			statement.setLong(7, getExpelledMemberTime() / 1000);
			statement.setLong(8, getLeavedAllyTime() / 1000);
			statement.setLong(9, getDissolvedAllyTime() / 1000);
			statement.setInt(10, isHaveAirshipLicense() ? getAirshipFuel() : -1);
			statement.execute();
			DbUtils.close(statement);

			SubUnit mainSubUnit = _subUnits.get(SUBUNIT_MAIN_CLAN);

			statement = con.prepareStatement("INSERT INTO clan_subpledges (clan_id, type, leader_id, name) VALUES (?,?,?,?)");
			statement.setInt(1, _clanId);
			statement.setInt(2, mainSubUnit.getType());
			statement.setInt(3, mainSubUnit.getLeaderObjectId());
			statement.setString(4, mainSubUnit.getName());
			statement.execute();
			DbUtils.close(statement);

			statement = con.prepareStatement("UPDATE characters SET clanid=?,pledge_type=? WHERE obj_Id=?");
			statement.setInt(1, getClanId());
			statement.setInt(2, mainSubUnit.getType());
			statement.setInt(3, getLeaderId());
			statement.execute();
		}
		catch(Exception e)
		{
			_log.warn("Exception: " + e, e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement);
		}
	}

	public static Clan restore(int clanId)
	{
		if(clanId == 0) // no clan
			return null;

		Clan clan = null;

		Connection con1 = null;
		PreparedStatement statement1 = null;
		ResultSet clanData = null;
		try
		{
			con1 = DatabaseFactory.getInstance().getConnection();
			statement1 = con1.prepareStatement("SELECT clan_level,hasCastle,hasFortress,hasHideout,ally_id,reputation_score,expelled_member,leaved_ally,dissolved_ally,warehouse,airship,castle_defend_count,disband_end,disband_penalty FROM clan_data where clan_id=?");
			statement1.setInt(1, clanId);
			clanData = statement1.executeQuery();

			if(clanData.next())
			{
				clan = new Clan(clanId);
				clan.setLevel(clanData.getInt("clan_level"));
				clan.setHasCastle(clanData.getInt("hasCastle"));
				clan.setHasFortress(clanData.getInt("hasFortress"));
				clan.setHasHideout(clanData.getInt("hasHideout"));
				clan.setAllyId(clanData.getInt("ally_id"));
				clan._reputation = clanData.getInt("reputation_score");
				clan.setExpelledMemberTime(clanData.getLong("expelled_member") * 1000L);
				clan.setLeavedAllyTime(clanData.getLong("leaved_ally") * 1000L);
				clan.setDissolvedAllyTime(clanData.getLong("dissolved_ally") * 1000L);
				clan.setDisbandEndTime(clanData.getLong("disband_end") * 1000L);
				clan.setDisbandPenaltyTime(clanData.getLong("disband_penalty") * 1000L);
				clan.setWhBonus(clanData.getInt("warehouse"));
				clan.setCastleDefendCount(clanData.getInt("castle_defend_count"));
				clan.setAirshipLicense(clanData.getInt("airship") != -1);
				if(clan.isHaveAirshipLicense())
					clan.setAirshipFuel(clanData.getInt("airship"));
			}
			else
			{
				_log.warn("Clan " + clanId + " doesnt exists!");
				return null;
			}
		}
		catch(Exception e)
		{
			_log.error("Error while restoring clan!", e);
		}
		finally
		{
			DbUtils.closeQuietly(con1, statement1, clanData);
		}

		if(clan == null)
		{
			_log.warn("Clan " + clanId + " does't exist");
			return null;
		}

		clan.restoreSkills();
		clan.restoreSubPledges();

		for(SubUnit unit : clan.getAllSubUnits())
		{
			unit.restore();
			unit.restoreSkills();
		}

		clan.restoreRankPrivs();
		clan.setCrestId(CrestCache.getInstance().getPledgeCrestId(clanId));
		clan.setCrestLargeId(CrestCache.getInstance().getPledgeCrestLargeId(clanId));

		return clan;
	}

	public void broadcastToOnlineMembers(IStaticPacket... packets)
	{
		for(UnitMember member : this)
			if(member.isOnline())
				member.getPlayer().sendPacket(packets);
	}

	public void broadcastToOnlineMembers(L2GameServerPacket... packets)
	{
		for(UnitMember member : this)
			if(member.isOnline())
				member.getPlayer().sendPacket(packets);
	}

	public void broadcastToOtherOnlineMembers(L2GameServerPacket packet, Player player)
	{
		for(UnitMember member : this)
			if(member.isOnline() && member.getPlayer() != player)
				member.getPlayer().sendPacket(packet);
	}

	@Override
	public String toString()
	{
		return getName();
	}

	public void setCrestId(int newcrest)
	{
		_crestId = newcrest;
	}

	public int getCrestId()
	{
		return getCrestId(null);
	}	
		
	public int getCrestId(Player player)
	{
		if(player == null) //if it's not from the packet
			return _crestId;
		if(player.isInLastHero() && Config.LAST_HERO_HIDE_NAMES)	
			return 0;
		return _crestId;
	}

	public boolean hasCrest()
	{
		return _crestId > 0;
	}

	public int getCrestLargeId()
	{
		return _crestLargeId;
	}

	public void setCrestLargeId(int newcrest)
	{
		_crestLargeId = newcrest;
	}

	public boolean hasCrestLarge()
	{
		return _crestLargeId > 0;
	}

	public long getAdenaCount()
	{
		return _warehouse.getCountOfAdena();
	}

	public ClanWarehouse getWarehouse()
	{
		return _warehouse;
	}
	
	public boolean isAtWar()
	{
		return _atWarWith != null && !_atWarWith.isEmpty();
	}

	public boolean isAtWarOrUnderAttack()
	{
		return _atWarWith != null && !_atWarWith.isEmpty() || _underAttackFrom != null && !_underAttackFrom.isEmpty();
	}

	public boolean isAtWarWith(int id)
	{
		Clan clan = ClanTable.getInstance().getClan(id);
		if(_atWarWith != null && !_atWarWith.isEmpty())
			if(_atWarWith.contains(clan))
				return true;
		return false;
	}

	public boolean isUnderAttackFrom(int id)
	{
		Clan clan = ClanTable.getInstance().getClan(id);
		if(_underAttackFrom != null && !_underAttackFrom.isEmpty())
			if(_underAttackFrom.contains(clan))
				return true;
		return false;
	}

	public void setEnemyClan(Clan clan)
	{
		_atWarWith.add(clan);
	}

	public void deleteEnemyClan(Clan clan)
	{
		_atWarWith.remove(clan);
	}

	// clans that are attacking this clan
	public void setAttackerClan(Clan clan)
	{
		_underAttackFrom.add(clan);
	}

	public void deleteAttackerClan(Clan clan)
	{
		_underAttackFrom.remove(clan);
	}

	public List<Clan> getEnemyClans()
	{
		return _atWarWith;
	}

	public int getWarsCount()
	{
		return _atWarWith.size();
	}

	public List<Clan> getAttackerClans()
	{
		return _underAttackFrom;
	}

	public void broadcastClanStatus(boolean updateList, boolean needUserInfo, boolean relation)
	{
		List<L2GameServerPacket> listAll = updateList ? listAll() : null;
		PledgeShowInfoUpdate update = new PledgeShowInfoUpdate(this);

		for(UnitMember member : this)
			if(member.isOnline())
			{
				if(updateList)
				{
					member.getPlayer().sendPacket(PledgeShowMemberListDeleteAll.STATIC);
					member.getPlayer().sendPacket(listAll);
				}
				member.getPlayer().sendPacket(update);
				if(needUserInfo)
					member.getPlayer().broadcastCharInfo();
				if(relation)
				{
					member.getPlayer().broadcastRelationChanged();
					if(member.getPlayer().getServitor() != null)
						member.getPlayer().getServitor().broadcastCharInfo();
				}
			}
	}

	public Alliance getAlliance()
	{
		return _allyId == 0 ? null : ClanTable.getInstance().getAlliance(_allyId);
	}

	public void setExpelledMemberTime(long time)
	{
		_expelledMemberTime = time;
	}

	public long getExpelledMemberTime()
	{
		return _expelledMemberTime;
	}

	public void setExpelledMember()
	{
		_expelledMemberTime = System.currentTimeMillis();
		updateClanInDB();
	}

	public void setLeavedAllyTime(long time)
	{
		_leavedAllyTime = time;
	}

	public long getLeavedAllyTime()
	{
		return _leavedAllyTime;
	}

	public void setLeavedAlly()
	{
		_leavedAllyTime = System.currentTimeMillis();
		updateClanInDB();
	}

	public void setDissolvedAllyTime(long time)
	{
		_dissolvedAllyTime = time;
	}

	public long getDissolvedAllyTime()
	{
		return _dissolvedAllyTime;
	}

	public void setDissolvedAlly()
	{
		_dissolvedAllyTime = System.currentTimeMillis();
		updateClanInDB();
	}

	public boolean canInvite()
	{
		return System.currentTimeMillis() - _expelledMemberTime >= EXPELLED_MEMBER_PENALTY;
	}

	public boolean canJoinAlly()
	{
		return System.currentTimeMillis() - _leavedAllyTime >= LEAVED_ALLY_PENALTY;
	}

	public boolean canCreateAlly()
	{
		return System.currentTimeMillis() - _dissolvedAllyTime >= DISSOLVED_ALLY_PENALTY;
	}

	public boolean canDisband()
	{
		return System.currentTimeMillis() > _disbandPenaltyTime;
	}

	public int getRank()
	{
		Clan[] clans = ClanTable.getInstance().getClans();
		Arrays.sort(clans, REPUTATION_COMPARATOR);

		int place = 1;
		for(int i = 0; i < clans.length; i++)
		{
			if(i == REPUTATION_PLACES)
				return 0;

			Clan clan = clans[i];
			if(clan == this)
				return place + i;
		}

		return 0;
	}

	public int getReputationScore()
	{
		return _reputation;
	}

	public void setReputationScore(int rep)
	{
		if(_reputation >= 0 && rep < 0)
		{
			broadcastToOnlineMembers(Msg.SINCE_THE_CLAN_REPUTATION_SCORE_HAS_DROPPED_TO_0_OR_LOWER_YOUR_CLAN_SKILLS_WILL_BE_DE_ACTIVATED);
			for(UnitMember member : this)
				if(member.isOnline() && member.getPlayer() != null)
					disableSkills(member.getPlayer());
		}
		else if(_reputation < 0 && rep >= 0)
		{
			broadcastToOnlineMembers(Msg.THE_CLAN_SKILL_WILL_BE_ACTIVATED_BECAUSE_THE_CLANS_REPUTATION_SCORE_HAS_REACHED_TO_0_OR_HIGHER);
			for(UnitMember member : this)
				if(member.isOnline() && member.getPlayer() != null)
					enableSkills(member.getPlayer());
		}

		if(_reputation != rep)
		{
			_reputation = rep;
			broadcastToOnlineMembers(new PledgeShowInfoUpdate(this));
		}

		updateClanInDB();
	}

	public int incReputation(int inc, boolean rate, String source)
	{
		if(_level < 5)
			return 0;

		if(rate && Math.abs(inc) <= Config.RATE_CLAN_REP_SCORE_MAX_AFFECTED)
			inc = (int) Math.round(inc * Config.RATE_CLAN_REP_SCORE);

		setReputationScore(_reputation + inc);
		
		Log.LogEvent(getName(), "null", "ClanReputation", "add reputation: "+getName()+" count: "+inc+" for "+source+"");

		return inc;
	}

	/* ============================ clan skills stuff ============================ */

	private void restoreSkills()
	{
		Connection con = null;
		PreparedStatement statement = null;
		ResultSet rset = null;
		try
		{
			// Retrieve all skills of this L2Player from the database
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("SELECT skill_id,skill_level FROM clan_skills WHERE clan_id=?");
			statement.setInt(1, getClanId());
			rset = statement.executeQuery();

			// Go though the recordset of this SQL query
			while(rset.next())
			{
				int id = rset.getInt("skill_id");
				int level = rset.getInt("skill_level");
				// Create a L2Skill object for each record
				Skill skill = SkillTable.getInstance().getInfo(id, level);
				// Add the L2Skill object to the L2Clan _skills
				_skills.put(skill.getId(), skill);
			}
		}
		catch(Exception e)
		{
			_log.warn("Could not restore clan skills: " + e);
			_log.error("", e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement, rset);
		}
	}

	public Collection<Skill> getSkills()
	{
		return _skills.values();
	}

	/** used to retrieve all skills */
	public final Skill[] getAllSkills()
	{
		if(_reputation < 0)
			return Skill.EMPTY_ARRAY;

		return _skills.values().toArray(new Skill[_skills.values().size()]);
	}

	/** used to add a new skill to the list, send a packet to all online clan members, update their stats and store it in db*/
	public Skill addSkill(Skill newSkill, boolean store)
	{
		Skill oldSkill = null;
		if(newSkill != null)
		{
			// Replace oldSkill by newSkill or Add the newSkill
			oldSkill = _skills.put(newSkill.getId(), newSkill);

			if(store)
			{
				Connection con = null;
				PreparedStatement statement = null;

				try
				{
					con = DatabaseFactory.getInstance().getConnection();

					if(oldSkill != null)
					{
						statement = con.prepareStatement("UPDATE clan_skills SET skill_level=? WHERE skill_id=? AND clan_id=?");
						statement.setInt(1, newSkill.getLevel());
						statement.setInt(2, oldSkill.getId());
						statement.setInt(3, getClanId());
						statement.execute();
					}
					else
					{
						statement = con.prepareStatement("INSERT INTO clan_skills (clan_id,skill_id,skill_level) VALUES (?,?,?)");
						statement.setInt(1, getClanId());
						statement.setInt(2, newSkill.getId());
						statement.setInt(3, newSkill.getLevel());
						statement.execute();
					}
				}
				catch(Exception e)
				{
					_log.warn("Error could not store char skills: " + e);
					_log.error("", e);
				}
				finally
				{
					DbUtils.closeQuietly(con, statement);
				}
			}

			PledgeSkillListAdd p = new PledgeSkillListAdd(newSkill.getId(), newSkill.getLevel());
			PledgeSkillList p2 = new PledgeSkillList(this);
			for(UnitMember temp : this)
			{
				if (temp.isOnline())
				{
					Player player = temp.getPlayer();
					if(player != null)
					{
						addSkill(player, newSkill);
						player.sendPacket(p, p2, new SkillList(player));
						player.sendUserInfo(true);
					}
				}
			}
		}

		return oldSkill;
	}

	public void addSkillsQuietly(Player player)
	{
		for(Skill skill : _skills.values())
			addSkill(player, skill);

		final SubUnit subUnit = getSubUnit(player.getPledgeType());
		if(subUnit != null)
			subUnit.addSkillsQuietly(player);
	}

	public void enableSkills(Player player)
	{
		if (player.isInOlympiadMode()) // не разрешаем кланскиллы на олимпе
			return;

		for(Skill skill : _skills.values())
			if (skill.getMinPledgeClass() <= player.getPledgeClass())
				player.removeUnActiveSkill(skill);

		final SubUnit subUnit = getSubUnit(player.getPledgeType());
		if(subUnit != null)
			subUnit.enableSkills(player);
	}

	public void disableSkills(Player player)
	{
		for(Skill skill : _skills.values())
			player.addUnActiveSkill(skill);

		final SubUnit subUnit = getSubUnit(player.getPledgeType());
		if(subUnit != null)
			subUnit.disableSkills(player);
	}

	private void addSkill(Player player, Skill skill)
	{
		if (skill.getMinPledgeClass() <= player.getPledgeClass())
		{
			player.addSkill(skill, false);
			if (_reputation < 0 || player.isInOlympiadMode())
				player.addUnActiveSkill(skill);
		}
	}

	/**
	 * Удаляет скилл у клана, без удаления из базы. Используется для удаления скилов резиденций.
	 * После удаления скила(ов) необходимо разослать boarcastSkillListToOnlineMembers()
	 * @param skill
	 */
	public void removeSkill(int skill)
	{
		_skills.remove(skill);
		PledgeSkillListAdd p = new PledgeSkillListAdd(skill,  0);
		for(UnitMember temp : this)
		{
			Player player = temp.getPlayer();
			if(player != null && player.isOnline())
			{
				player.removeSkillById(skill);
				player.sendPacket(p, new SkillList(player));
				player.sendUserInfo(true);
			}
		}
	}

	public void broadcastSkillListToOnlineMembers()
	{
		for(UnitMember temp : this)
		{
			Player player = temp.getPlayer();
			if(player != null && player.isOnline())
			{
				player.sendPacket(new PledgeSkillList(this));
				player.sendPacket(new SkillList(player));
			}
		}
	}

	/* ============================ clan subpledges stuff ============================ */

	public static boolean isAcademy(int pledgeType)
	{
		return pledgeType == SUBUNIT_ACADEMY;
	}

	public static boolean isRoyalGuard(int pledgeType)
	{
		return pledgeType == SUBUNIT_ROYAL1 || pledgeType == SUBUNIT_ROYAL2;
	}

	public static boolean isOrderOfKnights(int pledgeType)
	{
		return pledgeType == SUBUNIT_KNIGHT1 || pledgeType == SUBUNIT_KNIGHT2 || pledgeType == SUBUNIT_KNIGHT3 || pledgeType == SUBUNIT_KNIGHT4;
	}

	public int getAffiliationRank(int pledgeType)
	{
		if(isAcademy(pledgeType))
			return 9;
		else if(isOrderOfKnights(pledgeType))
			return 8;
		else if(isRoyalGuard(pledgeType))
			return 7;
		else
			return 6;
	}

	public final SubUnit getSubUnit(int pledgeType)
	{
		return _subUnits.get(pledgeType);
	}

	public final void addSubUnit(SubUnit sp, boolean updateDb)
	{
		_subUnits.put(sp.getType(), sp);

		if(updateDb)
		{
			broadcastToOnlineMembers(new PledgeReceiveSubPledgeCreated(sp));
			Connection con = null;
			PreparedStatement statement = null;
			try
			{
				con = DatabaseFactory.getInstance().getConnection();
				statement = con.prepareStatement("INSERT INTO `clan_subpledges` (clan_id,type,leader_id,name) VALUES (?,?,?,?)");
				statement.setInt(1, getClanId());
				statement.setInt(2, sp.getType());
				statement.setInt(3, sp.getLeaderObjectId());
				statement.setString(4, sp.getName());
				statement.execute();
			}
			catch(Exception e)
			{
				_log.warn("Could not store clan Sub pledges: " + e);
				_log.error("", e);
			}
			finally
			{
				DbUtils.closeQuietly(con, statement);
			}
		}
	}

	public int createSubPledge(Player player, int pledgeType, UnitMember leader, String name)
	{
		int temp = pledgeType;
		pledgeType = getAvailablePledgeTypes(pledgeType);

		if(pledgeType == SUBUNIT_NONE)
			return SUBUNIT_NONE;

		switch(pledgeType)
		{
			case SUBUNIT_ACADEMY:
				break;
			case SUBUNIT_ROYAL1:
			case SUBUNIT_ROYAL2:
				if(getReputationScore() < 5000)
				{
					player.sendPacket(Msg.THE_CLAN_REPUTATION_SCORE_IS_TOO_LOW);
					return SUBUNIT_NONE;
				}
				incReputation(-5000, false, "SubunitCreate");
				break;
			case SUBUNIT_KNIGHT1:
			case SUBUNIT_KNIGHT2:
			case SUBUNIT_KNIGHT3:
			case SUBUNIT_KNIGHT4:
				if(getReputationScore() < 10000)
				{
					player.sendPacket(Msg.THE_CLAN_REPUTATION_SCORE_IS_TOO_LOW);
					return SUBUNIT_NONE;
				}
				incReputation(-10000, false, "SubunitCreate");
				break;
		}

		addSubUnit(new SubUnit(this, pledgeType, leader, name, false), true);
		return pledgeType;
	}

	public int getAvailablePledgeTypes(int pledgeType)
	{
		if(pledgeType == SUBUNIT_MAIN_CLAN)
			return SUBUNIT_NONE;

		if(_subUnits.get(pledgeType) != null)
			switch(pledgeType)
			{
				case SUBUNIT_ACADEMY:
					return SUBUNIT_NONE;
				case SUBUNIT_ROYAL1:
					pledgeType = getAvailablePledgeTypes(SUBUNIT_ROYAL2);
					break;
				case SUBUNIT_ROYAL2:
					return SUBUNIT_NONE;
				case SUBUNIT_KNIGHT1:
					pledgeType = getAvailablePledgeTypes(SUBUNIT_KNIGHT2);
					break;
				case SUBUNIT_KNIGHT2:
					pledgeType = getAvailablePledgeTypes(SUBUNIT_KNIGHT3);
					break;
				case SUBUNIT_KNIGHT3:
					pledgeType = getAvailablePledgeTypes(SUBUNIT_KNIGHT4);
					break;
				case SUBUNIT_KNIGHT4:
					return SUBUNIT_NONE;
			}
		return pledgeType;
	}

	private void restoreSubPledges()
	{
		Connection con = null;
		PreparedStatement statement = null;
		ResultSet rset = null;
		try
		{
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("SELECT * FROM clan_subpledges WHERE clan_id=?");
			statement.setInt(1, getClanId());
			rset = statement.executeQuery();

			// Go though the recordset of this SQL query
			while(rset.next())
			{
				int type = rset.getInt("type");
				int leaderId = rset.getInt("leader_id");
				String name = rset.getString("name");
				SubUnit pledge = new SubUnit(this, type, leaderId, name);
				pledge.setUpgraded(rset.getBoolean("upgraded"), false);
				addSubUnit(pledge, false);
			}
		}
		catch(Exception e)
		{
			_log.warn("Could not restore clan SubPledges: " + e, e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement, rset);
		}
	}

	public int getSubPledgeLimit(int pledgeType)
	{
		int limit = 0;

		SubUnit subUnit = _subUnits.get(pledgeType);
		switch(pledgeType)
		{
			case SUBUNIT_MAIN_CLAN:
				switch(_level)
				{
					case 0:
						limit = 10;
						break;
					case 1:
						limit = 15;
						break;
					case 2:
						limit = 20;
						break;
					case 3:
						limit = 30;
						break;
					default:
						limit = 40;
						break;
				}
				break;
			case SUBUNIT_ACADEMY:
				limit = 20;
				break;
			case SUBUNIT_ROYAL1:
			case SUBUNIT_ROYAL2:
				if(subUnit != null && subUnit.isUpgraded())
					limit = 30;
				else
					limit = 20;
				break;
			case SUBUNIT_KNIGHT1:
			case SUBUNIT_KNIGHT2:
				if(subUnit != null && subUnit.isUpgraded())
					limit = 25;
				else
					limit = 10;
				break;
			case SUBUNIT_KNIGHT3:
			case SUBUNIT_KNIGHT4:
				if(subUnit != null && subUnit.isUpgraded())
					limit = 25;
				else
					limit = 10;
				break;
		}
		return limit;
	}

	public int getUnitMembersSize(int pledgeType)
	{
		if(pledgeType == Clan.SUBUNIT_NONE || !_subUnits.containsKey(pledgeType))
		{
			return 0;
		}
		return getSubUnit(pledgeType).size();
	}

	/* ============================ clan privilege ranks stuff ============================ */

	private void restoreRankPrivs()
	{
		if(_privs == null)
			initializePrivs();
		Connection con = null;
		PreparedStatement statement = null;
		ResultSet rset = null;
		try
		{
			// Retrieve all skills of this L2Player from the database
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("SELECT privilleges,rank FROM clan_privs WHERE clan_id=?");
			statement.setInt(1, getClanId());
			rset = statement.executeQuery();

			// Go though the recordset of this SQL query
			while(rset.next())
			{
				int rank = rset.getInt("rank");
				//int party = rset.getInt("party"); - unused?
				int privileges = rset.getInt("privilleges");
				//noinspection ConstantConditions
				RankPrivs p = _privs.get(rank);
				if(p != null)
					p.setPrivs(privileges);
				else
					_log.warn("Invalid rank value (" + rank + "), please check clan_privs table");
			}
		}
		catch(Exception e)
		{
			_log.warn("Could not restore clan privs by rank: " + e);
			_log.error("", e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement, rset);
		}
	}

	public void initializePrivs()
	{
		for(int i = RANK_FIRST; i <= RANK_LAST; i++)
			_privs.put(i, new RankPrivs(i, 0, CP_NOTHING));
	}

	public void updatePrivsForRank(int rank)
	{
		for(UnitMember member : this)
			if(member.isOnline() && member.getPlayer() != null && member.getPlayer().getPowerGrade() == rank)
			{
				if(member.getPlayer().isClanLeader())
					continue;
				member.getPlayer().sendUserInfo();
			}
	}

	public RankPrivs getRankPrivs(int rank)
	{
		if(rank < RANK_FIRST || rank > RANK_LAST)
		{
			_log.warn("Requested invalid rank value: " + rank);
			Thread.dumpStack();
			return null;
		}
		if(_privs.get(rank) == null)
		{
			_log.warn("Request of rank before init: " + rank);
			Thread.dumpStack();
			setRankPrivs(rank, CP_NOTHING);
		}
		return _privs.get(rank);
	}

	public int countMembersByRank(int rank)
	{
		int ret = 0;
		for(UnitMember m : this)
			if(m.getPowerGrade() == rank)
				ret++;
		return ret;
	}

	public void setRankPrivs(int rank, int privs)
	{
		if(rank < RANK_FIRST || rank > RANK_LAST)
		{
			_log.warn("Requested set of invalid rank value: " + rank);
			Thread.dumpStack();
			return;
		}

		if(_privs.get(rank) != null)
			_privs.get(rank).setPrivs(privs);
		else
			_privs.put(rank, new RankPrivs(rank, countMembersByRank(rank), privs));

		Connection con = null;
		PreparedStatement statement = null;
		try
		{
			//_log.warn("requested store clan privs in db for rank: " + rank + ", privs: " + privs);
			// Retrieve all skills of this L2Player from the database
			con = DatabaseFactory.getInstance().getConnection();
			statement = con.prepareStatement("REPLACE INTO clan_privs (clan_id,rank,privilleges) VALUES (?,?,?)");
			statement.setInt(1, getClanId());
			statement.setInt(2, rank);
			statement.setInt(3, privs);
			statement.execute();
		}
		catch(Exception e)
		{
			_log.warn("Could not store clan privs for rank: " + e);
			_log.error("", e);
		}
		finally
		{
			DbUtils.closeQuietly(con, statement);
		}
	}

	/** used to retrieve all privilege ranks */
	public final RankPrivs[] getAllRankPrivs()
	{
		if(_privs == null)
			return new RankPrivs[0];
		return _privs.values().toArray(new RankPrivs[_privs.values().size()]);
	}

	private static class ClanReputationComparator implements Comparator<Clan>
	{
		@Override
		public int compare(Clan o1, Clan o2)
		{
			if(o1 == null || o2 == null)
				return 0;
			return o2.getReputationScore() - o1.getReputationScore();
		}
	}

	public int getWhBonus()
	{
		return _whBonus;
	}

	public void setWhBonus(int i)
	{
		mysql.set("UPDATE `clan_data` SET `warehouse`=? WHERE `clan_id`=?", i, getClanId());
		_whBonus = i;
	}

	public void setAirshipLicense(boolean val)
	{
		_airshipLicense = val;
	}

	public boolean isHaveAirshipLicense()
	{
		return _airshipLicense;
	}

	public ClanAirShip getAirship()
	{
		return _airship;
	}

	public void setAirship(ClanAirShip airship)
	{
		_airship = airship;
	}

	public int getAirshipFuel()
	{
		return _airshipFuel;
	}

	public void setAirshipFuel(int fuel)
	{
		_airshipFuel = fuel;
	}

	public final Collection<SubUnit> getAllSubUnits()
	{
		return _subUnits.values();
	}

	public List<L2GameServerPacket> listAll()
	{
		List<L2GameServerPacket> p = new ArrayList<L2GameServerPacket>(_subUnits.size());
		for(SubUnit unit : getAllSubUnits())
			p.add(new PledgeShowMemberListAll(this, unit));

		return p;
	}

	public String getNotice()
	{
		return _notice;
	}

	/**
	 * Назначить новое сообщение
	 */
	public void setNotice(String notice)
	{
		_notice = notice;
	}

	public int getSkillLevel(int id, int def)
	{
		Skill skill = _skills.get(id);
		return skill == null ? def : skill.getLevel();
	}

	public int getSkillLevel(int id)
	{
		return getSkillLevel(id, -1);
	}

	public int getWarDominion()
	{
		return _warDominion;
	}

	public void setWarDominion(int warDominion)
	{
		_warDominion = warDominion;
	}

	@Override
	public Iterator<UnitMember> iterator()
	{
		List<Iterator<UnitMember>> iterators = new ArrayList<Iterator<UnitMember>>(_subUnits.size());
		for(SubUnit subUnit : _subUnits.values())
			iterators.add(subUnit.getUnitMembers().iterator());
		return new JoinedIterator<UnitMember>(iterators);
	}
	
	public void addMember(Player player, int pledgeType)
	{
		player.sendPacket(new JoinPledge(getClanId()));
    
		SubUnit subUnit = getSubUnit(pledgeType);
		if (subUnit == null)
		{
			return;
		}
		UnitMember member = new UnitMember(this, player.getName(), player.getTitle(), player.getLevel(), player.getClassId().getId(), player.getObjectId(), pledgeType, player.getPowerGrade(), player.getApprentice(), player.getSex(), -128);
		subUnit.addUnitMember(member);
    
		player.setPledgeType(pledgeType);
		player.setClan(this);
    	player.getListeners().onClanInvite();
		member.setPlayerInstance(player, false);
		if (pledgeType == -1)
		{
			player.setLvlJoinedAcademy(player.getLevel());
		}
		member.setPowerGrade(getAffiliationRank(player.getPledgeType()));
		
		broadcastToOtherOnlineMembers(new PledgeShowMemberListAdd(member), player);
		broadcastToOnlineMembers(new L2GameServerPacket[] { new SystemMessage2(SystemMsg.S1_HAS_JOINED_THE_CLAN).addString(player.getName()), new PledgeShowInfoUpdate(this) });
    

		player.sendPacket(SystemMsg.ENTERED_THE_CLAN);
		player.sendPacket(player.getClan().listAll());
		player.updatePledgeClass();
    
		addSkillsQuietly(player);
    
		player.sendPacket(new PledgeSkillList(this));
		player.sendPacket(new SkillList(player));
    
		EventHolder.getInstance().findEvent(player);
		if (getWarDominion() > 0)
		{
			DominionSiegeEvent siegeEvent = player.getEvent(DominionSiegeEvent.class);
      
			siegeEvent.updatePlayer(player, true);
		}
		else
		{
	    	player.broadcastCharInfo();
		}
		if(getLevel() >= 5)
		{
			if(getLeader().isOnline())
			   _clanLeaderSkill.getEffects(getLeader().getPlayer(), player, false, false);	
		}		
		player.store(false);
	}
  
	private void restoreClanRecruitment()
	{
		try
		{
			Connection con = DatabaseFactory.getInstance().getConnection();Throwable localThrowable6 = null;
			try
			{
				PreparedStatement statement = con.prepareStatement("SELECT * FROM clan_requiements where clan_id=" + getClanId());Throwable localThrowable7 = null;
				Throwable localThrowable8;
				try
				{
					ResultSet rset = statement.executeQuery();localThrowable8 = null;
					try
					{
						while (rset.next())
						{
							_recruting = (rset.getInt("recruting") == 1);
							for (String clas : rset.getString("classes").split(","))
							{
								if (clas.length() > 0) 
								{
									_classesNeeded.add(Integer.valueOf(Integer.parseInt(clas)));
								}
							}
							for (int i = 1; i <= 8; i++) 
							{
								_questions[(i - 1)] = rset.getString("question" + i);
							}
						}
					}
					catch (Throwable localThrowable1)
					{
						localThrowable8 = localThrowable1;throw localThrowable1;
					}
					finally {}
				}
				catch (Throwable localThrowable2)
				{
					localThrowable7 = localThrowable2;throw localThrowable2;
				}
				finally {}
				statement = con.prepareStatement("SELECT * FROM clan_petitions where clan_id=" + getClanId());localThrowable7 = null;
				try
				{
					ResultSet rset = statement.executeQuery();localThrowable8 = null;
					try
					{
						while (rset.next())
						{
							String[] answers = new String[8];
							for (int i = 1; i <= 8; i++)
							{
								answers[(i - 1)] = rset.getString("answer" + i);
							}
							_petitions.add(new SinglePetition(rset.getInt("sender_id"), answers, rset.getString("comment")));
						}
					}
					catch (Throwable localThrowable3)
					{
						localThrowable8 = localThrowable3;throw localThrowable3;
					}
					finally {}
				}
				catch (Throwable localThrowable4)
				{
					localThrowable7 = localThrowable4;throw localThrowable4;
				}
				finally {}
			}
			catch (Throwable localThrowable5)
			{
				localThrowable6 = localThrowable5;throw localThrowable5;
			}
			finally
			{
				if (con != null)
				{
					if (localThrowable6 != null)
					{
						try
						{
							con.close();
						}
						catch (Throwable x2)
						{
							localThrowable6.addSuppressed(x2);
						}
					} 
					else
					{
						con.close();
					}
				}
			}
		}
		catch (Exception e)
		{
			_log.error("", e);
		}
	}
  
	public void updateRecrutationData()
	{
		try
		{
			Connection con = DatabaseFactory.getInstance().getConnection();Throwable localThrowable5 = null;
			try
			{
				PreparedStatement statement = con.prepareStatement("INSERT INTO clan_requiements VALUES(" + getClanId() + ",0,'','','','','','','','','') ON DUPLICATE KEY UPDATE recruting=?,classes=?,question1=?,question2=?,question3=?,question4=?,question5=?,question6=?,question7=?,question8=?");Throwable localThrowable6 = null;
				try
				{
					statement.setInt(1, _recruting == true ? 1 : 0);
					statement.setString(2, getClassesForData());
					for (int i = 0; i < 8; i++)
					{
						statement.setString(i + 3, _questions[i] == null ? "" : _questions[i]);
					}
					statement.execute();
				}
				catch (Throwable localThrowable1)
				{
					localThrowable6 = localThrowable1;throw localThrowable1;
				}
				finally {}
				statement = con.prepareStatement("DELETE FROM clan_petitions WHERE clan_id=" + getClanId());localThrowable6 = null;
				try
				{
					statement.execute();
				}
				catch (Throwable localThrowable2)
				{
					localThrowable6 = localThrowable2;throw localThrowable2;
				}
				finally {}
				for (SinglePetition petition : getPetitions())
				{
					statement = con.prepareStatement("INSERT IGNORE INTO clan_petitions VALUES(?,?,?,?,?,?,?,?,?,?,?)");Throwable localThrowable7 = null;
					try
					{
						statement.setInt(1, petition.getSenderId());
						statement.setInt(2, getClanId());
						for (int i = 0; i < 8; i++)
						{
							statement.setString(i + 3, petition.getAnswers()[i] == null ? "" : petition.getAnswers()[i]);
						}
						statement.setString(11, petition.getComment());
						statement.execute();
					}
					catch (Throwable localThrowable3)
					{
						localThrowable7 = localThrowable3;throw localThrowable3;
					}
					finally {}
				}
			}
			catch (Throwable localThrowable4)
			{
				localThrowable5 = localThrowable4;throw localThrowable4;
			}
			finally
			{
				if (con != null)
				{
					if (localThrowable5 != null)
					{
						try
						{
							con.close();
						}
						catch (Throwable x2)
						{
							localThrowable5.addSuppressed(x2);
						}
					}
					else 
					{
						con.close();
					}
				}
			}
		}
		catch (Exception e)
		{
			_log.warn("error while updating clan recruitment system on clan id '" + getClanId() + "' in db");
			_log.error("", e);
		}
	}
  
	public void setQuestions(String[] questions)
	{
		_questions = questions;
	}
  
	public class SinglePetition
	{
		int _sender;
		String[] _answers;
		String _comment;
    
		private SinglePetition(int sender, String[] answers, String comment)
		{
			_sender = sender;
			_answers = answers;
			_comment = comment;
		}
    
		public int getSenderId()
		{
			return _sender;
		}
    
		public String[] getAnswers()
		{
			return _answers;
		}
    
		public String getComment()
		{
			return _comment;
		}
	}
  
	public synchronized boolean addPetition(int senderId, String[] answers, String comment)
	{
		if (getPetition(senderId) != null)
		{
			return false;
		}
		_petitions.add(new SinglePetition(senderId, answers, comment));
		if (World.getPlayer(getLeaderId()) != null)
		{
			World.getPlayer(getLeaderId()).sendMessage("收到新的血盟诉求信息!");
		}
		return true;
	}
  
	public SinglePetition getPetition(int senderId)
	{
		for (SinglePetition petition : _petitions)
		{
			if (petition.getSenderId() == senderId)
			{
				return petition;
			}
		}
		return null;
	}
  
	public ArrayList<SinglePetition> getPetitions()
	{
		return _petitions;
	}
  
	public synchronized void deletePetition(int senderId)
	{
		for (SinglePetition petition : _petitions)
		{
			if (petition.getSenderId() == senderId)
			{
				_petitions.remove(petition);
				break;
			}
		}
	}
  
	public void deletePetition(SinglePetition petition)
	{
		_petitions.remove(petition);
	}
  
	public void setRecrutating(boolean b)
	{
		_recruting = b;
	}
  
	public void addClassNeeded(int clas)
	{
		_classesNeeded.add(Integer.valueOf(clas));
	}
  
	public void deleteClassNeeded(int clas)
	{
		_classesNeeded.remove(clas);
	}
  
	public String getClassesForData()
	{
		String text = "";
		for (int i = 0; i < getClassesNeeded().size(); i++)
		{
			if (i != 0)
			{
				text = text + ",";
			}
			text = text + getClassesNeeded().get(i);
		}
		return text;
	}
  
	public List<Integer> getClassesNeeded()
	{
		return _classesNeeded;
	}
  
	public boolean isRecruting()
	{
		return _recruting;
	}
  
	public String[] getQuestions()
	{
		return _questions;
	}	
	
	public boolean isFull()
	{
		for(SubUnit unit : getAllSubUnits())
		{
			if(getUnitMembersSize(unit.getType()) < getSubPledgeLimit(unit.getType())) 
				return false;
		}
		return true;
	}

	public void onLevelChange(int oldLevel, int newLevel)
	{
		if(getLeader().isOnline())
		{
			Player clanLeader = getLeader().getPlayer();
			if(oldLevel < SiegeUtils.MIN_CLAN_SIEGE_LEVEL && newLevel >= SiegeUtils.MIN_CLAN_SIEGE_LEVEL)
				SiegeUtils.addSiegeSkills(clanLeader);

			if(newLevel == 5)
				clanLeader.sendPacket(SystemMsg.NOW_THAT_YOUR_CLAN_LEVEL_IS_ABOVE_LEVEL_5_IT_CAN_ACCUMULATE_CLAN_REPUTATION_POINTS);
				
    			 
            if ((newLevel > oldLevel) && (oldLevel < 5) && (newLevel >= 5))
            {
                for (Player clanMember : getOnlineMembers(0))
                   _clanLeaderSkill.getEffects(clanLeader, clanMember, false, false);
            }
            else if ((newLevel < 5) && (oldLevel >= 5))
            {
                for (Player member : getOnlineMembers(0)) 
				{
                    member.getEffectList().stopEffect(_clanLeaderSkill);
                }
            }			 
		}

		// notify all the members about it
		PledgeShowInfoUpdate pu = new PledgeShowInfoUpdate(this);
		PledgeStatusChanged ps = new PledgeStatusChanged(this);
		for(Player member : getOnlineMembers(0))
		{
			member.updatePledgeClass();
			member.sendPacket(SystemMsg.YOUR_CLANS_LEVEL_HAS_INCREASED, pu, ps);
			member.broadcastUserInfo(true);
		}
	}

	public int getCastleDefendCount()
	{
		return _castleDefendCount;
	}

	public void setCastleDefendCount(int castleDefendCount)
	{
		_castleDefendCount = castleDefendCount;
	}

	public boolean isPlacedForDisband()
	{
		return _disbandEndTime != 0;
	}

	public void placeForDisband()
	{
		_disbandEndTime = DISBAND_TIME_PATTERN.next(System.currentTimeMillis());

		updateClanInDB();
	}

	public void unPlaceDisband()
	{
		_disbandEndTime = 0;
		_disbandPenaltyTime = System.currentTimeMillis() + DISBAND_PENALTY;

		updateClanInDB();
	}

	public long getDisbandEndTime()
	{
		return _disbandEndTime;
	}

	public void setDisbandEndTime(long disbandEndTime)
	{
		_disbandEndTime = disbandEndTime;
	}

	public long getDisbandPenaltyTime()
	{
		return _disbandPenaltyTime;
	}

	public void setDisbandPenaltyTime(long disbandPenaltyTime)
	{
		_disbandPenaltyTime = disbandPenaltyTime;
	}
	
    public void setEventMember(Player player) 
	{
        _event_member = player;
    }
    
    public Player getEventMember() 
	{
        return _event_member;
    }	
	
	public int getAverageLevel()
	{
		int size = 0;
		int level = 0;

		for(SubUnit unit : getAllSubUnits())
		{
			for(UnitMember member : unit.getUnitMembers())
			{
				size++;
				level += member.getLevel();
			}
		}

		return level / size;
	}

	/**
	 * Method startNotifyClanEnterWorld.
	 * @param activeChar Player
	 */
	public void startNotifyClanEnterWorld(Player activeChar)
	{
		if (activeChar.isClanLeader())
		{
			for (Player member : getOnlineMembers(0))
			{
				for (EffectTemplate et : _clanLeaderSkill.getEffectTemplates())
				{
					Effect effect = et.getEffect(new Env(member, member, _clanLeaderSkill));
					if (effect != null)
					{
						member.getEffectList().addEffect(effect);
					}
				}		
			}
		}
		else if (getLeader().isOnline())
		{
			for (EffectTemplate et : _clanLeaderSkill.getEffectTemplates())
			{
				Effect effect = et.getEffect(new Env(activeChar, activeChar, _clanLeaderSkill));
				if (effect != null)
				{
					activeChar.getEffectList().addEffect(effect);
				}
			}		
		}
	}

	/**
	 * Method startNotifyClanLogOut.
	 * @param activeChar Player
	 */
	public void startNotifyClanLogOut(Player activeChar)
	{
		if (activeChar.isClanLeader())
		{
			for (Player member : getOnlineMembers(0))
			{
				member.getEffectList().stopEffect(_clanLeaderSkill);
			}
		}
	}
	

}