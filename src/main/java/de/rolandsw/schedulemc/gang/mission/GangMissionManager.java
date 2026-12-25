package de.rolandsw.schedulemc.gang.mission;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.gang.Gang;
import de.rolandsw.schedulemc.gang.GangManager;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Verwaltet alle Gang-Missionen (Auftraege).
 *
 * Features:
 * - Automatische Generierung bei Reset (stuendlich/taeglich/woechentlich)
 * - Fortschritts-Tracking via trackingKey
 * - Zustandsbasierte Pruefungen (Territorien, Online-Mitglieder, Kasse)
 * - Belohnungs-Einloesung
 * - JSON-Persistenz
 */
public class GangMissionManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(GangMissionManager.class);
    private static volatile GangMissionManager instance;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // gangId -> Liste aktiver Missionen
    private final Map<UUID, List<GangMission>> gangMissions = new ConcurrentHashMap<>();

    // gangId -> MissionType -> Letzter Reset-Timestamp
    private final Map<UUID, Map<MissionType, Long>> lastResets = new ConcurrentHashMap<>();

    // gangId -> Woechentliche Statistik
    private final Map<UUID, WeeklyStats> weeklyStats = new ConcurrentHashMap<>();

    private final Path saveFile;
    private final AtomicInteger missionIdCounter = new AtomicInteger(0);

    private GangMissionManager(Path saveDir) {
        this.saveFile = saveDir.resolve("schedulemc_gang_missions.json");
        load();
    }

    public static GangMissionManager getInstance() {
        return instance;
    }

    public static GangMissionManager initialize(Path saveDir) {
        if (instance == null) {
            synchronized (GangMissionManager.class) {
                if (instance == null) {
                    instance = new GangMissionManager(saveDir);
                }
            }
        }
        return instance;
    }

    public static void resetInstance() {
        synchronized (GangMissionManager.class) {
            if (instance != null) {
                instance.save();
                instance = null;
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // MISSION-GENERIERUNG
    // ═══════════════════════════════════════════════════════════

    /**
     * Prueft und generiert neue Missionen fuer alle Gangs.
     * Wird im Tick-Handler aufgerufen.
     */
    public void checkAndGenerateMissions(MinecraftServer server) {
        GangManager gm = GangManager.getInstance();
        if (gm == null) return;

        long now = System.currentTimeMillis();

        for (Gang gang : gm.getAllGangs()) {
            UUID gangId = gang.getGangId();

            // Sicherstellen dass die Gang Eintraege hat
            gangMissions.computeIfAbsent(gangId, k -> new CopyOnWriteArrayList<>());
            lastResets.computeIfAbsent(gangId, k -> new EnumMap<>(MissionType.class));

            for (MissionType type : MissionType.values()) {
                Map<MissionType, Long> resets = lastResets.get(gangId);
                long lastReset = resets.getOrDefault(type, 0L);
                long nextReset = type.getNextResetAfter(lastReset);

                if (now >= nextReset || lastReset == 0) {
                    generateMissions(gangId, type);
                    resets.put(type, now);
                    if (type == MissionType.WEEKLY) {
                        resetWeeklyStats(gangId);
                    }
                }
                syncScenarioJob(gang, type);
            }

            // Zustandsbasierte Missionen pruefen
            checkThresholdMissions(gang, server);
        }
    }

    /**
     * Generiert sofort alle Missionen fuer eine neu gegruendete Gang.
     * Wird direkt nach Gang-Erstellung aufgerufen.
     */
    public void generateInitialMissions(UUID gangId) {
        gangMissions.computeIfAbsent(gangId, k -> new CopyOnWriteArrayList<>());
        Map<MissionType, Long> resets = lastResets.computeIfAbsent(gangId, k -> new EnumMap<>(MissionType.class));

        long now = System.currentTimeMillis();
        for (MissionType type : MissionType.values()) {
            generateMissions(gangId, type);
            resets.put(type, now);
        }
        LOGGER.info("Generated initial missions for new gang {}", gangId);
    }

    private void generateMissions(UUID gangId, MissionType type) {
        List<GangMission> missions = gangMissions.get(gangId);
        if (missions == null) return;

        // Alte Missionen dieses Typs entfernen (laufende Szenarien abbrechen)
        missions.stream().filter(m -> m.getType() == type && m.getScenarioId() != null)
                .forEach(m -> de.rolandsw.schedulemc.mission.scenario.engine.ScenarioEngine
                        .stopGangJob(gangId, m.getMissionId()));
        missions.removeIf(m -> m.getType() == type);

        // Zufaellige Templates waehlen
        MissionTemplate[] pool = MissionTemplate.getByType(type);
        List<MissionTemplate> shuffled = new ArrayList<>(Arrays.asList(pool));
        Collections.shuffle(shuffled);

        int count = Math.min(type.getMissionCount(), shuffled.size());
        for (int i = 0; i < count; i++) {
            String id = "m_" + missionIdCounter.incrementAndGet();
            missions.add(shuffled.get(i).generate(id));
        }
    }

    /**
     * Aktive Szenarien aus dem Missionseditor kommen je Zeitraum als zusaetzlicher Auftrag dazu;
     * wird ein Szenario abgeschaltet, verschwindet der noch nicht begonnene Auftrag wieder.
     */
    private void syncScenarioJob(Gang gang, MissionType type) {
        de.rolandsw.schedulemc.gang.scenario.ScenarioManager scenarios =
                de.rolandsw.schedulemc.gang.scenario.ScenarioManager.getInstance();
        List<GangMission> missions = gangMissions.get(gang.getGangId());
        if (scenarios == null || missions == null) return;

        GangMission job = null;
        for (GangMission mission : missions) {
            if (mission.getType() == type && mission.getScenarioId() != null) job = mission;
        }
        if (job != null) {
            var scenario = scenarios.getScenario(job.getScenarioId());
            boolean wanted = scenario != null && scenario.isActive() && type.name().equals(scenario.getMissionType());
            if (!wanted && !job.isCompleted() && !de.rolandsw.schedulemc.mission.scenario.engine.ScenarioEngine
                    .isGangJobRunning(gang.getGangId(), job.getMissionId())) {
                missions.remove(job);
            }
            return;
        }

        var pool = scenarios.getAllScenarios().stream()
                .filter(s -> s.isActive() && type.name().equals(s.getMissionType())
                        && s.getMinGangLevel() <= gang.getGangLevel())
                .toList();
        if (pool.isEmpty()) return;
        var scenario = pool.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(pool.size()));
        GangMission mission = new GangMission("m_" + missionIdCounter.incrementAndGet(),
                MissionTemplate.scenarioFor(type), scenario.getName(), Math.max(1, scenario.getStepCount()),
                scenario.getTotalXP(), scenario.getTotalMoney());
        mission.setScenarioId(scenario.getId());
        missions.add(mission);
    }

    /** Gerade aktivierte Szenarien sollen beim Oeffnen der Gang-App schon da sein. */
    public void refreshScenarioJobs(Gang gang) {
        if (!gangMissions.containsKey(gang.getGangId())) return;
        for (MissionType type : MissionType.values()) syncScenarioJob(gang, type);
    }

    @javax.annotation.Nullable
    public GangMission getMission(UUID gangId, String missionId) {
        for (GangMission mission : getMissions(gangId)) {
            if (mission.getMissionId().equals(missionId)) return mission;
        }
        return null;
    }

    public void setScenarioProgress(UUID gangId, String missionId, int steps) {
        GangMission mission = getMission(gangId, missionId);
        if (mission != null) mission.setStepProgress(steps);
    }

    public void completeScenarioJob(UUID gangId, String missionId) {
        GangMission mission = getMission(gangId, missionId);
        if (mission != null && mission.setProgress(mission.getTargetAmount())) {
            onMissionCompleted(gangId, mission);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // FORTSCHRITTS-TRACKING
    // ═══════════════════════════════════════════════════════════

    /**
     * Trackt Fortschritt fuer eine Gang (INCREMENTAL Missionen).
     * Wird aufgerufen wenn ein Event stattfindet (z.B. Verkauf).
     *
     * @param gangId     Gang-UUID
     * @param trackingKey Tracking-Schluessel (z.B. "SELL", "EARN")
     * @param amount     Menge (z.B. 1 fuer 1 Verkauf, 500 fuer 500€)
     */
    public void trackProgress(UUID gangId, String trackingKey, int amount) {
        List<GangMission> missions = gangMissions.get(gangId);
        if (missions == null) return;

        for (GangMission mission : missions) {
            if (mission.getTrackingKey().equals(trackingKey)
                    && mission.getTrackingMode() == MissionTemplate.TrackingMode.INCREMENTAL
                    && !mission.isCompleted()) {
                boolean justCompleted = mission.addProgress(amount);
                if (justCompleted) {
                    onMissionCompleted(gangId, mission);
                }
            }
        }
    }

    /**
     * Tracks a distinct value (e.g. a product type): each value counts only once per mission.
     */
    public void trackDistinct(UUID gangId, String trackingKey, String value) {
        List<GangMission> missions = gangMissions.get(gangId);
        if (missions == null) return;

        for (GangMission mission : missions) {
            if (mission.getTrackingKey().equals(trackingKey)
                    && mission.getTrackingMode() == MissionTemplate.TrackingMode.INCREMENTAL
                    && !mission.isCompleted()) {
                if (mission.addDistinct(value)) {
                    onMissionCompleted(gangId, mission);
                }
            }
        }
    }

    /**
     * Prueft zustandsbasierte Missionen (THRESHOLD).
     */
    private void checkThresholdMissions(Gang gang, MinecraftServer server) {
        List<GangMission> missions = gangMissions.get(gang.getGangId());
        if (missions == null) return;

        for (GangMission mission : missions) {
            if (mission.getTrackingMode() != MissionTemplate.TrackingMode.THRESHOLD) continue;
            if (mission.isCompleted()) continue;

            int currentValue = getThresholdValue(gang, mission.getTrackingKey(), server);
            if (currentValue > 0) {
                boolean justCompleted = mission.setProgress(currentValue);
                if (justCompleted) {
                    onMissionCompleted(gang.getGangId(), mission);
                }
            }
        }
    }

    private int getThresholdValue(Gang gang, String key, MinecraftServer server) {
        return switch (key) {
            case "TERRITORY_COUNT" -> gang.getTerritoryCount();
            case "GANG_BALANCE" -> gang.getGangBalance();
            case "ONLINE_MEMBERS" -> {
                int online = 0;
                for (UUID member : gang.getMembers().keySet()) {
                    if (server.getPlayerList().getPlayer(member) != null) online++;
                }
                yield online;
            }
            default -> 0;
        };
    }

    private void onMissionCompleted(UUID gangId, GangMission mission) {
        // Meta-Mission-Tracking: "X Auftraege erledigen"
        trackProgress(gangId, "COMPLETE_MISSION", 1);

        // Woechentliche Stats updaten
        WeeklyStats stats = weeklyStats.computeIfAbsent(gangId, k -> new WeeklyStats());
        switch (mission.getType()) {
            case HOURLY -> stats.hourlyCompleted++;
            case DAILY -> stats.dailyCompleted++;
            case WEEKLY -> stats.weeklyCompleted++;
            default -> {}
        }
    }

    // ═══════════════════════════════════════════════════════════
    // BELOHNUNGEN
    // ═══════════════════════════════════════════════════════════

    /**
     * Loest eine Missions-Belohnung ein.
     *
     * @return int[]{xpReward, moneyReward} oder null wenn nicht einloesbar
     */
    public int[] claimReward(UUID gangId, String missionId) {
        List<GangMission> missions = gangMissions.get(gangId);
        if (missions == null) return new int[0];

        for (GangMission mission : missions) {
            if (mission.getMissionId().equals(missionId) && mission.isClaimable()) {
                mission.claim();
                // Bonus when all missions of this type are claimed (100 gang XP)
                if (isBonusClaimed(gangId, mission.getType())) {
                    de.rolandsw.schedulemc.gang.GangManager gangManager = de.rolandsw.schedulemc.gang.GangManager.getInstance();
                    de.rolandsw.schedulemc.gang.Gang gang = gangManager != null ? gangManager.getGang(gangId) : null;
                    if (gang != null && gang.getBoss() != null) {
                        // Wie in der Auftragsliste angekuendigt: XP und Geld in die Gang-Kasse
                        gang.deposit(mission.getType().getBonusMoney());
                        gangManager.addMissionXP(gang.getBoss(), mission.getType().getBonusXP());
                    }
                }
                return new int[]{mission.getXpReward(), mission.getMoneyReward()};
            }
        }
        return new int[0];
    }

    /**
     * Prueft ob der Bonus bereits eingeloest wurde.
     */
    public boolean isBonusClaimed(UUID gangId, MissionType type) {
        List<GangMission> missions = gangMissions.get(gangId);
        if (missions == null) return false;  // NOPMD

        // Bonus gilt als eingeloest wenn alle Missionen des Typs claimed sind
        return missions.stream()
                .filter(m -> m.getType() == type)
                .allMatch(GangMission::isClaimed);
    }

    // ═══════════════════════════════════════════════════════════
    // ABFRAGEN
    // ═══════════════════════════════════════════════════════════

    public List<GangMission> getMissions(UUID gangId) {
        return gangMissions.getOrDefault(gangId, Collections.emptyList());
    }

    public List<GangMission> getMissionsByType(UUID gangId, MissionType type) {
        return getMissions(gangId).stream()
                .filter(m -> m.getType() == type)
                .toList();
    }

    /**
     * Berechnet verbleibende MS bis zum naechsten Reset fuer einen MissionType.
     */
    public long getResetRemainingMs(UUID gangId, MissionType type) {
        Map<MissionType, Long> resets = lastResets.get(gangId);
        if (resets == null) return 0;
        long lastReset = resets.getOrDefault(type, System.currentTimeMillis());
        long nextReset = type.getNextResetAfter(lastReset);
        return Math.max(0, nextReset - System.currentTimeMillis());
    }

    /** New week: the weekly statistics of the gang start from zero. */
    void resetWeeklyStats(UUID gangId) {
        weeklyStats.computeIfAbsent(gangId, k -> new WeeklyStats()).reset();
    }

    public WeeklyStats getWeeklyStats(UUID gangId) {
        return weeklyStats.computeIfAbsent(gangId, k -> new WeeklyStats());
    }

    // ═══════════════════════════════════════════════════════════
    // TRACKING-HOOKS (fuer externe Systeme)
    // ═══════════════════════════════════════════════════════════

    /**
     * Wird aufgerufen wenn Gang-XP vergeben wird.
     */
    public void onGangXPAwarded(UUID gangId, int amount) {
        trackProgress(gangId, "GANG_XP", amount);
        WeeklyStats stats = weeklyStats.computeIfAbsent(gangId, k -> new WeeklyStats());
        stats.xpGained = (int) Math.min((long) stats.xpGained + amount, Integer.MAX_VALUE);
    }

    /**
     * Wird aufgerufen wenn ein Gang-Mitglied Geld verdient (Verkauf, Beute).
     */
    public void onMoneyEarned(UUID gangId, int amount) {
        if (amount <= 0) return;
        trackProgress(gangId, "EARN", amount);
        WeeklyStats stats = weeklyStats.computeIfAbsent(gangId, k -> new WeeklyStats());
        stats.moneyEarned = (int) Math.min((long) stats.moneyEarned + amount, Integer.MAX_VALUE);
    }

    /**
     * Wird aufgerufen wenn die Gang einen Perk freischaltet.
     */
    public void onPerkUnlocked(UUID gangId) {
        trackProgress(gangId, "UNLOCK_PERK", 1);
    }

    /**
     * Wird aufgerufen wenn Geld in die Gang-Kasse eingezahlt wird.
     */
    public void onGangDeposit(UUID gangId, int amount) {
        trackProgress(gangId, "DEPOSIT", amount);
    }

    /**
     * Wird aufgerufen wenn ein Mitglied geworben wird.
     */
    public void onMemberRecruited(UUID gangId) {
        trackProgress(gangId, "RECRUIT", 1);
    }

    /**
     * Wird aufgerufen wenn ein Mitglied befoerdert wird.
     */
    public void onMemberPromoted(UUID gangId) {
        trackProgress(gangId, "PROMOTE", 1);
    }

    /**
     * Wird aufgerufen wenn Beitraege kassiert werden.
     */
    public void onFeesCollected(UUID gangId, int amount) {
        WeeklyStats stats = weeklyStats.computeIfAbsent(gangId, k -> new WeeklyStats());
        stats.feesCollected = (int) Math.min((long) stats.feesCollected + amount, Integer.MAX_VALUE);
    }

    // ═══════════════════════════════════════════════════════════
    // WOECHENTLICHE STATISTIK
    // ═══════════════════════════════════════════════════════════

    public static class WeeklyStats {
        public int xpGained;
        public int moneyEarned;
        public int feesCollected;
        public int hourlyCompleted;
        public int dailyCompleted;
        public int weeklyCompleted;

        void reset() {
            xpGained = 0;
            moneyEarned = 0;
            feesCollected = 0;
            hourlyCompleted = 0;
            dailyCompleted = 0;
            weeklyCompleted = 0;
        }

    }

    public static class WeekSnapshot {
        public int xpGained;
        public int moneyEarned;

        public WeekSnapshot() {}

        WeekSnapshot(WeeklyStats from) {
            this.xpGained = from.xpGained;
            this.moneyEarned = from.moneyEarned;
        }
    }

    // ═══════════════════════════════════════════════════════════
    // PERSISTENZ
    // ═══════════════════════════════════════════════════════════

    public void save() {
        try {
            Map<String, SavedGangMissions> saveData = new HashMap<>();  // NOPMD
            for (Map.Entry<UUID, List<GangMission>> entry : gangMissions.entrySet()) {
                SavedGangMissions saved = new SavedGangMissions();
                saved.missionIdCounter = missionIdCounter.get();

                // Resets
                Map<MissionType, Long> resets = lastResets.get(entry.getKey());
                if (resets != null) {
                    saved.lastHourlyReset = resets.getOrDefault(MissionType.HOURLY, 0L);
                    saved.lastDailyReset = resets.getOrDefault(MissionType.DAILY, 0L);
                    saved.lastWeeklyReset = resets.getOrDefault(MissionType.WEEKLY, 0L);
                }

                // Missionen
                for (GangMission m : entry.getValue()) {
                    SavedMission sm = new SavedMission();
                    sm.id = m.getMissionId();
                    sm.templateName = m.getTemplate().name();
                    sm.description = m.getDescription();
                    sm.target = m.getTargetAmount();
                    sm.xp = m.getXpReward();
                    sm.money = m.getMoneyReward();
                    sm.createdAt = m.getCreatedAt();
                    sm.progress = m.getCurrentProgress();
                    sm.completed = m.isCompleted();
                    sm.claimed = m.isClaimed();
                    if (!m.getDistinctValues().isEmpty()) sm.seen = new ArrayList<>(m.getDistinctValues());
                    sm.scenarioId = m.getScenarioId();
                    saved.missions.add(sm);
                }

                // Weekly Stats
                WeeklyStats ws = weeklyStats.get(entry.getKey());
                if (ws != null) {
                    saved.weeklyXP = ws.xpGained;
                    saved.weeklyMoney = ws.moneyEarned;
                    saved.weeklyFees = ws.feesCollected;
                    saved.weeklyHourly = ws.hourlyCompleted;
                    saved.weeklyDaily = ws.dailyCompleted;
                    saved.weeklyWeekly = ws.weeklyCompleted;
                }

                saveData.put(entry.getKey().toString(), saved);
            }

            de.rolandsw.schedulemc.util.DiskWriter.write(saveFile.toFile(),
                    GSON.toJson(saveData).getBytes(java.nio.charset.StandardCharsets.UTF_8), false,
                    e -> LOGGER.error("Failed to save gang missions", e));
        } catch (Exception e) {
            LOGGER.error("Failed to save gang missions", e);
        }
    }

    private void load() {
        if (!Files.exists(saveFile)) return;
        try {
            String json = Files.readString(saveFile);
            Type type = new TypeToken<Map<String, SavedGangMissions>>() {}.getType();
            Map<String, SavedGangMissions> saveData = GSON.fromJson(json, type);
            if (saveData == null) return;

            for (Map.Entry<String, SavedGangMissions> entry : saveData.entrySet()) {
                UUID gangId = UUID.fromString(entry.getKey());
                SavedGangMissions saved = entry.getValue();
                if (saved == null) continue;

                missionIdCounter.accumulateAndGet(saved.missionIdCounter, Math::max);

                // Resets
                Map<MissionType, Long> resets = new EnumMap<>(MissionType.class);  // NOPMD
                resets.put(MissionType.HOURLY, saved.lastHourlyReset);
                resets.put(MissionType.DAILY, saved.lastDailyReset);
                resets.put(MissionType.WEEKLY, saved.lastWeeklyReset);
                lastResets.put(gangId, resets);

                // Missionen
                List<GangMission> missions = new CopyOnWriteArrayList<>();
                for (SavedMission sm : saved.missions) {
                    try {
                        MissionTemplate tpl = MissionTemplate.valueOf(sm.templateName);
                        GangMission restored = new GangMission(
                                sm.id, tpl, sm.description, sm.target,
                                sm.xp, sm.money, sm.createdAt,
                                sm.progress, sm.completed, sm.claimed
                        );
                        restored.restoreDistinctValues(sm.seen);
                        restored.setScenarioId(sm.scenarioId);
                        missions.add(restored);
                    } catch (IllegalArgumentException exception) {
                        // Template wurde entfernt, Mission ueberspringen
                        LOGGER.warn("Skipping mission {} because template '{}' is invalid or removed", sm.id, sm.templateName, exception);
                    }
                }
                gangMissions.put(gangId, missions);

                // Weekly Stats
                WeeklyStats ws = new WeeklyStats();
                ws.xpGained = saved.weeklyXP;
                ws.moneyEarned = saved.weeklyMoney;
                ws.feesCollected = saved.weeklyFees;
                ws.hourlyCompleted = saved.weeklyHourly;
                ws.dailyCompleted = saved.weeklyDaily;
                ws.weeklyCompleted = saved.weeklyWeekly;
                weeklyStats.put(gangId, ws);
            }

            LOGGER.info("Loaded missions for {} gangs", gangMissions.size());
        } catch (Exception e) {
            LOGGER.error("Failed to load gang missions", e);
        }
    }

    // Serialisierungs-Klassen
    private static class SavedGangMissions {
        int missionIdCounter;
        long lastHourlyReset, lastDailyReset, lastWeeklyReset;
        List<SavedMission> missions = new ArrayList<>();  // NOPMD
        int weeklyXP, weeklyMoney, weeklyFees;
        int weeklyHourly, weeklyDaily, weeklyWeekly;
    }

    private static class SavedMission {
        String id, templateName, description;
        int target, xp, money, progress;
        long createdAt;
        boolean completed, claimed;
        List<String> seen;
        String scenarioId;
    }
}
