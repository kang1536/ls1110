package jf.gameserver.model.entity.achievements;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ScheduledFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

import jf.gameserver.Config;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.listener.actor.OnKillListener;
import jf.gameserver.model.Creature;
import jf.gameserver.model.GameObjectsStorage;
import jf.gameserver.model.Player;
import jf.gameserver.model.actor.listener.CharListenerList;
import jf.gameserver.model.instances.GuardInstance;
import jf.gameserver.model.instances.TreasureChestInstance;
import jf.gameserver.model.instances.SiegeGuardInstance;
import jf.gameserver.network.l2.s2c.TutorialShowQuestionMark;

/**
 * 
 * @author Midnex
 * @author Promo (htmls)
 *
 */
public class AchievementNotification {
    private static final Logger LOGGER = Logger.getLogger(AchievementNotification.class.getName());
    private static AchievementNotification _instance;
    private static Listener _listener;
    
    private static final Map<Integer, String> NPC_COUNTER_MAP = new HashMap<>();

    static {
        NPC_COUNTER_MAP.put(29001, "antQueenKilled");
        NPC_COUNTER_MAP.put(29006, "coreKilled");
        NPC_COUNTER_MAP.put(29014, "orfenKilled");
        NPC_COUNTER_MAP.put(29019, "antharasKilled");
        NPC_COUNTER_MAP.put(29066, "antharasKilled");
        NPC_COUNTER_MAP.put(29067, "antharasKilled");
        NPC_COUNTER_MAP.put(29068, "antharasKilled");
        NPC_COUNTER_MAP.put(29020, "baiumKilled");
        NPC_COUNTER_MAP.put(29022, "zakenKilled");
        NPC_COUNTER_MAP.put(29176, "zakenKilled");
        NPC_COUNTER_MAP.put(29181, "zakenKilled");
        NPC_COUNTER_MAP.put(29028, "valakasKilled");
        NPC_COUNTER_MAP.put(29047, "frintezzaKilled");
        NPC_COUNTER_MAP.put(29065, "sailrenKilled");
        NPC_COUNTER_MAP.put(29099, "baylorKilled");
        NPC_COUNTER_MAP.put(29186, "baylorKilled");
        NPC_COUNTER_MAP.put(29118, "belethKilled");
        NPC_COUNTER_MAP.put(29163, "tiatKilled");
        NPC_COUNTER_MAP.put(29175, "tiatKilled");
        NPC_COUNTER_MAP.put(29179, "freyaKilled");
        NPC_COUNTER_MAP.put(29180, "freyaKilled");
    }

    public static AchievementNotification getInstance() {
        if (_instance == null) {
            _instance = new AchievementNotification(3000);
        }
        return _instance;
    }

    private ScheduledFuture<?> _globalNotification;

    public AchievementNotification(int intervalInMiliseconds) {
        _globalNotification = ThreadPoolManager.getInstance().scheduleAtFixedRate(() -> {
            try {
                for (Player player : GameObjectsStorage.getAllPlayersForIterate()) {
                    if (player == null) {
                        continue;
                    }
                    for (Entry<Integer, Integer> arco : player.getAchievements().entrySet()) {
                        int achievementId = arco.getKey();
                        int achievementLevel = arco.getValue();
                        if (Achievements.getInstance().getMaxLevel(achievementId) <= achievementLevel) {
                            continue;
                        }
                        Achievement nextLevelAchievement = Achievements.getInstance().getAchievement(achievementId, ++achievementLevel);
                        if (nextLevelAchievement != null && nextLevelAchievement.isDone(player.getCounters().getPoints(nextLevelAchievement.getType()))) {
                            // Make a question mark button.
                            player.sendPacket(new TutorialShowQuestionMark(player.getObjectId()));
                            break;
                        }
                    }
                }
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error in global achievement notification task", e);
            }
        }, intervalInMiliseconds, intervalInMiliseconds);

        _listener = new Listener();
        CharListenerList.addGlobal(_listener);
    }

    public void stopNotification() {
        if (_globalNotification != null) {
            _globalNotification.cancel(true);
            _globalNotification = null;
        }
    }

    private static class Listener implements OnKillListener {
        @Override
        public void onKill(Creature actor, Creature victim) {
            if (!Config.ENABLE_ACHIEVEMENTS) {
                return;
            }
            Player player = actor.getPlayer();
            if (player == null) {
                return;
            }
            if (victim.isPlayer()) {
                victim.getPlayer().getCounters().timesDied++;
            }
            if (victim.isNpc()) {
                if (victim instanceof TreasureChestInstance) {
                    player.getCounters().treasureBoxesOpened++;
                } else if (victim instanceof GuardInstance) {
                    player.getCounters().townGuardsKilled++;
                } else if (victim instanceof SiegeGuardInstance) {
                    player.getCounters().siegeGuardsKilled++;
                }
            }
            if (player.getLevel() - victim.getLevel() >= 10) { // 10 levels difference
                return;
            }
            if (victim.isMonster()) {
                player.getCounters().mobsKilled++;
                player.updateMobsKills();
            }
            if (victim.isRaid()) {
                player.getPlayerGroup().getMembersInRange(victim, 5000).forEach(plr -> plr.getCounters().raidsKilled++);
            }
            if (victim.isChampion()) {
                player.getCounters().championsKilled++;
            }
            if (victim.isNpc()) {
                String counterName = NPC_COUNTER_MAP.get(victim.getNpcId());
                if (counterName != null) {
                    player.getPlayerGroup().getMembersInRange(victim, 5000).forEach(plr -> {
                        try {
                            java.lang.reflect.Field field = plr.getCounters().getClass().getField(counterName);
                            int value = field.getInt(plr.getCounters());
                            field.setInt(plr.getCounters(), value + 1);
                        } catch (NoSuchFieldException | IllegalAccessException e) {
                            LOGGER.log(Level.SEVERE, "Error updating counter for NPC ID: " + victim.getNpcId(), e);
                        }
                    });
                }
            }
        }

        @Override
        public boolean ignorePetOrSummon() {
            return true;
        }
    }
}