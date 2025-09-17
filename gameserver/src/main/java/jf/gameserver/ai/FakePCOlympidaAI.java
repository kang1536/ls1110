package jf.gameserver.ai;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import jf.commons.util.Rnd;
import jf.gameserver.geodata.GeoEngine;
import jf.gameserver.listener.actor.OnDeathListener;
import jf.gameserver.model.Creature;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Player;
import jf.gameserver.model.Servitor;
import jf.gameserver.model.Skill;
import jf.gameserver.model.base.Race;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.templates.fakeplayer.FakePlayerAITemplate;
import jf.gameserver.utils.FakePlayerUtils;
import jf.gameserver.utils.TradeHelper;

public class FakePCOlympidaAI extends FakeAI implements OnDeathListener {
    // 提取为静态常量
    private static final List<Integer> BUFFS = Arrays.asList(1499, 1519, 1501, 1502, 1503, 1504, 4358, 1388, 4349, 4346, 4352, 1500, 1501, 1504, 4355, 1303, 1389, 1461, 4346, 4350, 4351, 4352, 1397, 1460);
    private static final List<Integer> MUSICS = Arrays.asList(264, 265, 266, 267, 268, 269, 270, 304, 305, 306, 308, 349, 363, 364, 529, 271, 272, 273, 274, 275, 276, 277, 307, 309, 310, 311, 365, 530);

    private final Player noble;
    private int _next_buff_index;
    private boolean _shot_buff;

    public FakePCOlympidaAI(Player player, FakePlayerAITemplate aiTemplate) throws IOException {
        super(player, aiTemplate);
        noble = player;
    }

    public boolean startOlyEvent() {
        fightAI();
        return true;
    }

    private void fightAI() {
        if (noble.isInZonePeace()) {
            return;
        }
        if (noble.isInStoreMode()) {
            TradeHelper.addPartyStopPSS(noble);
        }
        if (noble.isSitting()) {
            noble.standUp();
        }
        if (noble.is_started()) {
            if (!_shot_buff) {
                useShotBuff();
            }
            buff();
        }
        if (!noble.is_started() && _next_buff_index > 0) {
            _next_buff_index = 0;
            _shot_buff = false;
        }
        Creature target = (Creature) noble.getTarget();
        if (target != null) {
            if (target.isAlikeDead()) {
                noble.abortAttack(true, false);
                noble.abortCast(true, false);
                noble.setTarget((GameObject) null);
            } else {
                noble.setTarget(target);
                AttackOfOlympida(target);
                return;
            }
        }
        for (Creature cha : noble.getAroundCharacters(1000, 100)) {
            if (cha.isAlikeDead() || cha.getPlayer() == null || !cha.isVisible() || cha.isInvul() || cha.isServitor()
                    || (cha.getPlayer() != null && noble.isInSameParty(cha.getPlayer()))
                    || (!GeoEngine.canSeeTarget(noble, cha, false) && !noble.isMoving && !noble.moveToLocation(cha.getLoc(), 0, true))) {
                continue;
            }
            noble.setTarget(cha);
            AttackOfOlympida(cha);
            break;
        }
        if (!noble.isMoving) {
            noble.moveToLocation(noble.getLocRandom(-500, 500), 0, true);
        }
    }

    private void buff() {
        if (isPriest(noble)) {
            useBuffSkill(BUFFS);
        }
        if (noble.getClassId().getId() == 100 || noble.getClassId().getId() == 107) {
            if (noble.getCurrentMp() < noble.getMaxMp() * 0.5) {
                noble.setCurrentMp(noble.getMaxMp());
            }
            useBuffSkill(MUSICS);
        }
    }

    private void useBuffSkill(List<Integer> skills) {
        if (!noble.isCastingNow() && _next_buff_index < skills.size() && Rnd.chance(50)) {
            int id = skills.get(_next_buff_index);
            int level = SkillTable.getInstance().getBaseLevel(id);
            Skill skill = SkillTable.getInstance().getInfo(id, level);
            Cast(skill, noble);
            _next_buff_index++;
        }
    }

    private void useShotBuff() {
        if (noble.isFakePlayer()) {
            if (noble.isMageClass()) {
                FakeAI.mageBuff(noble);
            } else {
                FakeAI.fighterBuff(noble);
            }
            FakePlayerUtils.addShot(noble);
            noble.setCurrentHpMp(noble.getMaxHp(), noble.getMaxMp(), false);
            noble.setCurrentCp(noble.getMaxCp());
            _shot_buff = true;
        }
    }

    protected void AttackOfOlympida(Creature target) {
        if (noble.isOutOfControl()) {
            return;
        }
        if (noble.isWeaponEquipBlocked() && Rnd.chance(5)) {
            FakePlayerUtils.weaponIsequipped(this);
        }
        if (ElementalMaster(noble)) {
            Servitor servitor = noble.getServitor();
            if (servitor == null) {
                Skill eskill = ElementalSkills(noble);
                if (eskill != null && eskill.getId() != 13 && eskill.getId() != 299 && eskill.getId() != 831) {
                    Cast(eskill, noble);
                    try {
                        Thread.sleep(4000L);
                        servitorEffects();
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            } else {
                servitorAttack(target);
            }
        }
        Skill skill = getRandomSkill(noble, target);
        if (noble.isMageClass() && !GeoEngine.canSeeTarget(noble, target, false) && !noble.isMoving) {
            noble.moveToLocation(target.getLocRandom(-250, 250), 0, true);
            return;
        }
        if (skill != null && skill.getSkillType() != Skill.SkillType.BUFF && skill.getSkillType() != Skill.SkillType.SPOIL && skill.getSkillType() != Skill.SkillType.SWEEP) {
            Cast(skill, target, true, false);
        }
        if (noble.getClassId().isOfRace(Race.ORC) || !noble.isMageClass()) {
            if (Rnd.chance(20) && noble.isInRange(target, 80L) && !noble.isMoving) {
                noble.abortAttack(true, false);
                noble.moveToLocation(target.getLocRandom(-80, 80), 0, true);
                return;
            }
            Attack(target, true, false);
        }
    }

    public void onDeath(Creature actor, Creature killer) {
        synchronized (this) {
            if (ElementalMaster(noble)) {
                Servitor servitor = noble.getServitor();
                if (servitor != null) {
                    noble.doDie(servitor);
                }
            }
        }
    }
}