package jf.gameserver.handler.voicecommands.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import jf.commons.util.Rnd;
import jf.gameserver.ai.CtrlIntention;
import jf.gameserver.Config;
import jf.gameserver.handler.voicecommands.IVoicedCommandHandler;
import jf.gameserver.instancemanager.ReflectionManager;
import jf.gameserver.model.entity.events.impl.CastleSiegeEvent;
import jf.gameserver.model.entity.Reflection;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Party;
import jf.gameserver.model.Player;
import jf.gameserver.model.pledge.Clan;
import jf.gameserver.model.pledge.UnitMember;
import jf.gameserver.scripts.Functions;
import jf.gameserver.utils.Location;
import jf.gameserver.utils.TradeHelper;

public class PledgeParty extends Functions implements IVoicedCommandHandler {
    private final String[] _commandList = new String[]{"血盟组队"};

    @Override
    public String[] getVoicedCommandList() {
        return _commandList;
    }

    @Override
    public boolean useVoicedCommand(final String command, final Player activeChar, final String target) {
        if (Config.ALLOW_VOICED_COMMANDS && Config.ALLOW_TOTAL_ONLINE && command.equals("血盟组队")) {
            if (activeChar.isInParty()) {
                activeChar.leaveParty();
            }

            final List<Player> knights = new ArrayList<>();
            final List<Player> GW = new ArrayList<>();
            final List<Player> MS = new ArrayList<>();
            final List<Player> other = new ArrayList<>();

            final Clan isClan = activeChar.getClan();
            if (isClan != null) {
                final List<UnitMember> allClanMember = isClan.getAllMembers1();
                if (allClanMember != null && !allClanMember.isEmpty()) {
                    final int minLevel = activeChar.getLevel() - 2;
                    final int maxLevel = activeChar.getLevel() + 5;

                    for (final UnitMember um : allClanMember) {
                        final Player clanMember = um.getPlayer();
                        if (clanMember == null || clanMember == activeChar || !clanMember.isFakePlayer()
                                ||!clanMember.isOnline() || clanMember.isInOfflineMode()
                                || clanMember.isInOlympiadMode() || clanMember.isInZoneBattle()
                                || clanMember.isInGvG() || clanMember.isInTvT() || clanMember.isInCtF()
                                || clanMember.isInLastHero() || clanMember.isInSiegeEvent()
                                || clanMember.isInPvPEvent() || clanMember.is_siegeAttDef() != 0
                                || clanMember.getEvent(CastleSiegeEvent.class) != null
                                || clanMember.getLevel() < minLevel || clanMember.getLevel() > maxLevel) {
                            continue;
                        }

                        switch (clanMember.getClassId().getId()) {
                            case 4:
                            case 5:
                            case 6:
                            case 19:
                            case 20:
                            case 32:
                            case 33:
                            case 90:
                            case 91:
                            case 99:
                            case 106:
                                knights.add(clanMember);
                                break;
                            case 21:
                            case 34:
                            case 100:
                            case 107:
                                GW.add(clanMember);
                                break;
                            case 15:
                            case 16:
                            case 17:
                            case 29:
                            case 30:
                            case 42:
                            case 43:
                            case 50:
                            case 51:
                            case 52:
                            case 97:
                            case 98:
                            case 105:
                            case 112:
                            case 115:
                            case 116:
                                MS.add(clanMember);
                                break;
                            default:
                                other.add(clanMember);
                                break;
                        }
                    }
                }

                final Party GMParty = new Party(activeChar, 0);
                activeChar.setParty(GMParty);

                addMemberToParty(activeChar, knights, "当前等级或骑士职业未匹配到适合的队员.");
                addMemberToParty(activeChar, GW, "当前等级或歌舞职业未匹配到适合的队员.");
                addMemberToParty(activeChar, MS, "当前等级或辅助类职业未匹配到适合的队员.");
                addOtherMembersToParty(activeChar, other, "当前等级或输出类职业未匹配到适合的队员.");
            }
            return true;
        }
        return false;
    }

    private void addMemberToParty(final Player activeChar, final List<Player> members, final String message) {
        if (!members.isEmpty()) {
            final Player member = Rnd.get(members);
            if (activeChar.isInParty() && activeChar.getParty().getMemberCount() >= Party.MAX_SIZE) {
                activeChar.sendMessage("这个队伍已经满员.");
                return;
            }
            if (member.isInParty() && member.isFakePlayer()) {
                return;
            }
            stopStore(member);
            member.joinParty(activeChar.getParty());
            teleportTo(activeChar, member, activeChar.getLocRnd(), activeChar.getReflectionId());
        } else {
            activeChar.sendMessage(message);
        }
    }

    private void addOtherMembersToParty(final Player activeChar, final List<Player> other, final String message) {
        if (!other.isEmpty()) {
            if (activeChar.isInParty() && activeChar.getParty().getMemberCount() >= Party.MAX_SIZE) {
                activeChar.sendMessage("这个队伍已经满员.");
                return;
            }
            if (other.size() < 9) {
                Collections.shuffle(other);
                for (final Player member : other) {
                    if (activeChar.getParty().getMemberCount() >= Party.MAX_SIZE) {
                        return;
                    }
                    if (member.isInParty() && member.isFakePlayer()) {
                        continue;
                    }
                    stopStore(member);
                    member.joinParty(activeChar.getParty());
                    teleportTo(activeChar, member, activeChar.getLocRnd(), activeChar.getReflectionId());
                }
            } else {
                while (activeChar.getParty().getMemberCount() < Party.MAX_SIZE) {
                    final Player member = Rnd.get(other);
                    if (member.isInParty() && member.isFakePlayer()) {
                        continue;
                    }
                    stopStore(member);
                    member.joinParty(activeChar.getParty());
                    teleportTo(activeChar, member, activeChar.getLocRnd(), activeChar.getReflectionId());
                }
            }
        } else {
            activeChar.sendMessage(message);
        }
    }

    private void stopStore(final Player member) {
        if (member.isInStoreMode()) {
            TradeHelper.addPartyStopPSS(member);
        }
    }

    private void teleportTo(final Player activeChar, final Player target, final Location loc, final int refId) {
        final Reflection ref = ReflectionManager.getInstance().get(refId);
        if (ref == null) {
            activeChar.sendMessage("找不到记录ID: " + refId + " 用于传送!");
        } else {
            if (!target.equals(activeChar)) {
                target.sendMessage("正在传送中.");
            }

            loc.correctGeoZ(ref.getGeoIndex());
            target.getAI().setIntention(CtrlIntention.AI_INTENTION_ACTIVE);
            target.teleToLocation(loc, ref);

            if (target.equals(activeChar)) {
                activeChar.sendMessage("你已经被传送到 " + loc + ", 记录id: " + refId);
            }
        }
    }
}