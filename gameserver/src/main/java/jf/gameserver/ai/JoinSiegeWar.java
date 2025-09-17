package jf.gameserver.ai;

import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import jf.commons.util.Rnd;
import jf.commons.threading.RunnableImpl;
import jf.gameserver.Announcements;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.data.BuffereReaderFile;
import jf.gameserver.data.xml.holder.ResidenceHolder;
import jf.gameserver.model.Player;
import jf.gameserver.model.Zone;
import jf.gameserver.model.entity.events.impl.SiegeEvent;
import jf.gameserver.model.entity.events.objects.SiegeClanObject;
import jf.gameserver.model.entity.residence.Dominion;
import jf.gameserver.model.entity.residence.Residence;
import jf.gameserver.model.entity.olympiad.Olympiad;
import jf.gameserver.model.entity.olympiad.OlympiadGame;
import jf.gameserver.model.pledge.Clan;
import jf.gameserver.model.pledge.UnitMember;
import jf.gameserver.network.l2.c2s.RequestJoinCastleSiege;
import jf.gameserver.scripts.VarPublic;
import jf.gameserver.utils.Location;
import jf.gameserver.utils.TradeHelper;

public class JoinSiegeWar extends RequestJoinCastleSiege {
    private static final JoinSiegeWar _instance = new JoinSiegeWar();
    private List<Location> locations;

    public static JoinSiegeWar getInstance() {
        return _instance;
    }

    public void join(Player player, boolean isAttacker, boolean isJoining) {
        if (player == null) {
            return;
        }
        int castleId = Rnd.get(1, 9);
        join(player, castleId, isAttacker, isJoining);
    }

    private String getCastleName(int id) {
        switch (id) {
            case 1:
                return "古鲁丁城";
            case 2:
                return "狄恩城";
            case 3:
                return "奇岩城";
            case 4:
                return "欧瑞城";
            case 5:
                return "亚丁城";
            case 6:
                return "因纳德立城";
            case 7:
                return "高达特城";
            case 8:
                return "鲁因城";
            case 9:
                return "修加特城";
            default:
                return "未知";
        }
    }

    public void teleTo(int id) {
        Residence r = ResidenceHolder.getInstance().getResidence(id);
        if (r == null) {
            return;
        }
        SiegeEvent<?, ?> siegeEvent = r.getSiegeEvent();
        List<SiegeClanObject> attackersClans = getSiegeClanObjects(siegeEvent, "attackers");
        List<SiegeClanObject> defendersClans = getSiegeClanObjects(siegeEvent, "defenders");

        processClans(attackersClans, siegeEvent, id, "data\\fake_players\\attackers", 1);
        processClans(defendersClans, siegeEvent, id, "data\\fake_players\\defenders", 2);
    }

    private List<SiegeClanObject> getSiegeClanObjects(SiegeEvent<?, ?> siegeEvent, String key) {
        return siegeEvent != null ? siegeEvent.getObjects(key) : new ArrayList<>();
    }

    private void processClans(List<SiegeClanObject> clans, SiegeEvent<?, ?> siegeEvent, int id, String path, int flag) {
        for (SiegeClanObject cobs : clans) {
            if (cobs != null) {
                Clan clan = cobs.getClan();
                Player leader = clan.getLeader().getPlayer();
                if (leader == null) {
                    Announcements.getInstance().announceToAll(clan.getName() + " 血盟，盟主不在线，攻城事件结束.");
                    stopEvent(siegeEvent);
                    break;
                }
                if (readAttacker_Defenders(id, path)) {
                    return;
                }
                List<Player> allClanMember = clan.getOnlineMembers(0);
                if (allClanMember != null && !allClanMember.isEmpty()) {
                    for (Player clanMember : allClanMember) {
                        processPlayer(clanMember, flag);
                    }
                }
            }
        }
    }

    private void processPlayer(Player clanMember, int flag) {
        if (clanMember != null && !clanMember.isInZone(Zone.ZoneType.SIEGE) && clanMember.getLevel() >= 40 && locations != null) {
            if (isInExcludedMode(clanMember)) {
                return;
            }
            if (clanMember.isInParty()) {
                clanMember.leaveParty();
            }
            if (clanMember.is_olympiad()) {
                Olympiad.logoutPlayer(clanMember);
                clanMember.set_isOlympiad(false);
                clanMember.setOlympiadGame(null);
                clanMember.setIsInOlympiadMode(false);
            }
            if (clanMember.isInStoreMode()) {
                handleStoreMode(clanMember);
            }
            if (clanMember.isSitting()) {
                clanMember.standUp();
            }
            setPlayerFlags(clanMember, flag);
            clanMember.teleToLocation(locations.get(0));
        }
    }

    private boolean isInExcludedMode(Player clanMember) {
        return clanMember.isInTvT() || clanMember.isInGvG() || clanMember.isInCtF() || clanMember.isInLastHero();
    }

    private void handleStoreMode(Player clanMember) {
        if (clanMember.isInPKCZone()) {
            if (clanMember.get_MSGroups() != null) {
                VarPublic.recipeGroups.add(clanMember.get_MSGroups());
            }
            if (VarPublic.manufactureLoc != null) {
                VarPublic.manufactureLoc.add(clanMember.getPKCLocation());
            }
            clanMember.setInPKCZone(false);
        }
        TradeHelper.addPartyStopPSS(clanMember);
    }

    private void setPlayerFlags(Player clanMember, int flag) {
        if (flag == 1) {
            clanMember.set_siegeAttDef(1);
            clanMember.set_Attacker_flag(false);
        } else {
            clanMember.set_siegeAttDef(2);
            clanMember.set_Defenders_flag(false);
        }
    }

    private void abdicate(Residence r, SiegeEvent<?, ?> siegeEvent, Clan clan) {
        siegeEvent.clearActions();
        if (r instanceof Dominion) {
            r.changeOwner(clan);
        } else {
            r.getLastSiegeDate().setTimeInMillis(clan == null ? 0L : System.currentTimeMillis());
            r.getOwnDate().setTimeInMillis(clan == null ? 0L : System.currentTimeMillis());
            r.changeOwner(clan);
            siegeEvent.reCalcNextTime(false);
        }
        ThreadPoolManager.getInstance().execute(new RunnableImpl() {
            public void runImpl() throws Exception {
                siegeEvent.stopEvent();
            }
        });
    }

    private void stopEvent(SiegeEvent<?, ?> siegeEvent) {
        siegeEvent.clearActions();
        ThreadPoolManager.getInstance().execute(new RunnableImpl() {
            public void runImpl() throws Exception {
                siegeEvent.stopEvent();
            }
        });
    }

    private boolean readAttacker_Defenders(int id, String castlePath) {
        List<String> filePaths = new ArrayList<>();
        File castle = new File(castlePath);
        if (!castle.isDirectory()) {
            return true;
        }
        File[] listOfFiles = castle.listFiles();
        if (listOfFiles != null) {
            for (File file : listOfFiles) {
                if (file.isFile() && file.getName().startsWith(String.valueOf(id))) {
                    filePaths.add(castlePath + "\\" + file.getName());
                }
            }
            if (!filePaths.isEmpty()) {
                locations = BuffereReaderFile.findLocations(Rnd.get(filePaths));
                return false;
            }
        }
        return true;
    }

    public void teleTo2(int id) {
        Residence r = ResidenceHolder.getInstance().getResidence(id);
        if (r == null) {
            return;
        }
        SiegeEvent<?, ?> siegeEvent = r.getSiegeEvent();
        List<SiegeClanObject> attackersClans = getSiegeClanObjects(siegeEvent, "attackers");
        List<SiegeClanObject> defendersClans = getSiegeClanObjects(siegeEvent, "defenders");

        processClans2(attackersClans, siegeEvent, id, "data\\fake_players\\attackers", 1);
        processClans2(defendersClans, siegeEvent, id, "data\\fake_players\\defenders", 2);
    }

    private void processClans2(List<SiegeClanObject> clans, SiegeEvent<?, ?> siegeEvent, int id, String path, int flag) {
        for (SiegeClanObject cobs : clans) {
            if (cobs != null) {
                Clan clan = cobs.getClan();
                Player leader = clan.getLeader().getPlayer();
                if (leader == null || !leader.isOnline()) {
                    Announcements.getInstance().announceToAll(clan.getName() + " 血盟，盟主不在线，攻城事件结束.");
                    stopEvent(siegeEvent);
                    break;
                }
                if (readAttacker_Defenders(id, path)) {
                    return;
                }
                List<UnitMember> allClanMember = clan.getAllMembers1();
                if (allClanMember != null && !allClanMember.isEmpty()) {
                    for (UnitMember um : allClanMember) {
                        Player clanMember = um.getPlayer();
                        if (clanMember != null && !clanMember.is_olympiad() && !clanMember.isInZone(Zone.ZoneType.battle_zone) && clanMember.getLevel() >= 40) {
                            if (clanMember.isInParty()) {
                                clanMember.leaveParty();
                            }
                            setPlayerFlags(clanMember, flag);
                            clanMember.teleToLocation(locations.get(0));
                            TradeHelper.addPartyStopPSS(clanMember);
                            if (clanMember.isSitting()) {
                                clanMember.standUp();
                            }
                        }
                    }
                }
            }
        }
    }
}