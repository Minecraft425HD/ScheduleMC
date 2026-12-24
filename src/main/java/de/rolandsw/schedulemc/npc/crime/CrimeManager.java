package de.rolandsw.schedulemc.npc.crime;

import com.google.gson.Gson;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.npc.life.witness.CrimeType;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.File;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Verwaltet Wanted-Level (Fahndungsstufen) fuer Spieler
 * 0 Sterne = Sauber
 * 1-2 Sterne = Kleinkriminalitaet
 * 3-4 Sterne = Schwere Straftaten
 * 5 Sterne = Hoechste Fahndungsstufe
 *
 * FIX 2: BountyManager-Anbindung bei addWantedLevel
 * FIX 5: Escape-Timer werden jetzt persistiert
 * FIX 8: CrimeRecord-Historie wird gefuehrt
 */
public class CrimeManager {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = GsonHelper.get();
    private static final int MAX_WANTED_LEVEL = 5;

    /** Abstand zur Polizei, ab dem "zu nah" gemeldet wird (Nachricht). */
    public static final double ESCAPE_DISTANCE = 40.0;

    // SICHERHEIT: ConcurrentHashMap fuer Thread-Sicherheit
    private static final Map<UUID, Integer> wantedLevels = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> lastCrimeDay = new ConcurrentHashMap<>();
    // FIX 5: Escape-Timer werden jetzt persistiert (vorher NOT PERSISTED)
    private static final Map<UUID, Long> escapeTimers = new ConcurrentHashMap<>();

    // FIX 8: Crime-Historie fuer Beweisketten
    private static final Map<UUID, List<CrimeRecord>> crimeHistory = new ConcurrentHashMap<>();
    private static final int MAX_RECORDS_PER_PLAYER = 100;

    // Client-side data (nur fuer HUD Overlay)
    private static int clientWantedLevel = 0;
    private static long clientEscapeTime = 0;
    private static boolean clientSearching = false;
    private static int clientSearchX = 0;
    private static int clientSearchZ = 0;
    private static int clientSearchRadius = 0;
    private static int clientEligibleTotalTicks = 0;
    private static long clientSurrenderEndMillis = 0;

    // Letzte bekannte Position pro Spieler (wird zusammen mit dem Such-Timer persistiert)
    private static final Map<UUID, double[]> lastKnownPositions = new ConcurrentHashMap<>();
    private static volatile SearchModel.Tuning searchTuning = SearchModel.Tuning.DEFAULT;

    private static final CrimePersistenceManager persistence =
        new CrimePersistenceManager(() -> de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_crimes.json"), GSON);

    public static void load() {
        persistence.load();
    }

    public static void save() {
        persistence.save();
    }

    public static void saveIfNeeded() {
        persistence.saveIfNeeded();
    }

    private static void markDirty() {
        persistence.markDirty();
    }

    public static int getWantedLevel(UUID playerUUID) {
        return wantedLevels.getOrDefault(playerUUID, 0);
    }

    /**
     * Gibt alle Spieler mit Wanted-Level > 0 zurueck
     */
    public static Map<UUID, Integer> getAllWantedPlayers() {
        return Collections.unmodifiableMap(new HashMap<>(wantedLevels));
    }

    /**
     * Fuegt Wanted-Level hinzu (max 5)
     * FIX 2: Ruft BountyManager.createAutoBounty() auf wenn Level >= 3
     */
    public static void addWantedLevel(UUID playerUUID, int amount, long currentDay) {
        wantedLevels.compute(playerUUID, (key, current) -> {
            int currentLevel = current != null ? current : 0;
            int cap = de.rolandsw.schedulemc.gang.GangEffects.maxWantedLevel(playerUUID, MAX_WANTED_LEVEL);
            return Math.max(currentLevel, Math.min(cap, currentLevel + amount));
        });
        lastCrimeDay.put(playerUUID, currentDay);
        markDirty();

        // FIX 2: BountyManager-Anbindung
        int newLevel = getWantedLevel(playerUUID);
        try {
            BountyManager bountyManager = BountyManager.getInstance();
            if (bountyManager != null && newLevel >= 3) {
                bountyManager.createAutoBounty(playerUUID, newLevel);
            }
        } catch (Exception e) {
            LOGGER.debug("BountyManager not available: {}", e.getMessage(), e);
        }
    }

    /**
     * Fuegt Wanted-Level hinzu UND erstellt CrimeRecord.
     * Nutzt die wantedStars des CrimeType fuer severity-basierte Eskalation.
     * Der amount-Parameter wird ignoriert zugunsten von crimeType.getWantedStars().
     */
    public static void addWantedLevel(UUID playerUUID, int amount, long currentDay,
                                       CrimeType crimeType, @Nullable BlockPos location) {
        // Severity-basiert: nutze die Wanted-Stars des CrimeType statt dem rohen amount
        int severityBasedAmount = crimeType.getWantedStars();
        addWantedLevel(playerUUID, severityBasedAmount, currentDay);
        addCrimeRecord(playerUUID, crimeType, location);
    }

    /**
     * Erstellt einen CrimeRecord in der Historie
     */
    public static void addCrimeRecord(UUID playerUUID, CrimeType crimeType, @Nullable BlockPos location) {
        CrimeRecord record = new CrimeRecord(playerUUID, crimeType, location);
        List<CrimeRecord> records = crimeHistory.computeIfAbsent(playerUUID, k -> new CopyOnWriteArrayList<>());

        // Limit einhalten
        while (records.size() >= MAX_RECORDS_PER_PLAYER) {
            records.remove(0);
        }
        records.add(record);
        markDirty();
        LOGGER.debug("CrimeRecord added for {}: {}", playerUUID, crimeType.name());
    }

    /**
     * Gibt die Crime-Historie fuer einen Spieler zurueck
     */
    public static List<CrimeRecord> getCrimeHistory(UUID playerUUID) {
        return crimeHistory.getOrDefault(playerUUID, Collections.emptyList());
    }

    /**
     * Gibt die Anzahl ungesuehnter Verbrechen zurueck
     */
    public static int getUnservedCrimeCount(UUID playerUUID) {
        int count = 0;
        for (CrimeRecord record : getCrimeHistory(playerUUID)) {
            if (!record.isServed()) count++;
        }
        return count;
    }

    /**
     * Markiert alle CrimeRecords als abgesessen (nach Gefaengnis)
     */
    public static void markAllCrimesServed(UUID playerUUID) {
        List<CrimeRecord> records = crimeHistory.get(playerUUID);
        if (records != null) {
            for (CrimeRecord record : records) {
                if (!record.isServed()) {
                    record.markServed();
                }
            }
            markDirty();
        }
    }

    public static void clearWantedLevel(UUID playerUUID) {
        wantedLevels.remove(playerUUID);
        lastCrimeDay.remove(playerUUID);
        lastKnownPositions.remove(playerUUID);
        escapeTimers.remove(playerUUID);
        markAllCrimesServed(playerUUID);
        cancelAutoBounty(playerUUID);
        markDirty();
    }

    /** Ein automatisches Kopfgeld endet zusammen mit der Fahndung. */
    private static void cancelAutoBounty(UUID playerUUID) {
        BountyManager bountyManager = BountyManager.getInstance();
        if (bountyManager != null) {
            bountyManager.cancelAutoBounty(playerUUID);
        }
    }

    public static void setWantedLevel(UUID playerUUID, int level) {
        if (level <= 0) {
            clearWantedLevel(playerUUID);
        } else {
            wantedLevels.put(playerUUID, Math.min(MAX_WANTED_LEVEL, level));
            markDirty();
        }
    }

    /**
     * Beschleunigter Wanted-Decay: 1 Level pro halben Tag (12h Spielzeit).
     * Vorher: 1 Level pro Tag. Jetzt: daysPassed * 2 als Decay-Rate.
     */
    public static void decayWantedLevel(UUID playerUUID, long currentDay) {
        Long lastCrime = lastCrimeDay.get(playerUUID);
        if (lastCrime == null) return;

        long daysPassed = currentDay - lastCrime;
        if (daysPassed > 0) {
            // Beschleunigt: 2x Decay (effektiv 1 Level pro 12h statt 24h)
            final int decay = (int) Math.min(MAX_WANTED_LEVEL, daysPassed * 2 * de.rolandsw.schedulemc.gang.GangEffects.decayMultiplier(playerUUID));

            wantedLevels.compute(playerUUID, (key, current) -> {
                if (current == null) return null;
                int newLevel = Math.max(0, current - decay);
                return newLevel <= 0 ? null : newLevel;
            });

            if (!wantedLevels.containsKey(playerUUID)) {
                lastCrimeDay.remove(playerUUID);
                // Verjaehrt: sonst wuerden alte Taten bei der naechsten Festnahme mitbestraft
                markAllCrimesServed(playerUUID);
                cancelAutoBounty(playerUUID);
            } else {
                lastCrimeDay.put(playerUUID, currentDay);
            }
            markDirty();
        }
    }

    // ========== ESCAPE SYSTEM (FIX 5: jetzt persistiert) ==========

    public static void startEscapeTimer(UUID playerUUID, long currentTick) {
        escapeTimers.put(playerUUID, currentTick);
        markDirty(); // FIX 5: Persistieren
        LOGGER.info("Player {} Escape-Timer gestartet (Tick {})", playerUUID, currentTick);
    }

    public static void stopEscapeTimer(UUID playerUUID) {
        if (escapeTimers.remove(playerUUID) != null) {
            markDirty(); // FIX 5: Persistieren
        }
    }

    public static boolean isHiding(UUID playerUUID) {
        return escapeTimers.containsKey(playerUUID);
    }

    /** Vergangene Sekunden seit dem Verlust der Sichtung (0 wenn nicht versteckt). */
    public static double secondsOutOfSight(UUID playerUUID, long currentTick) {
        Long startTick = escapeTimers.get(playerUUID);
        if (startTick == null) {
            return 0;
        }
        return Math.max(0, currentTick - startTick) / 20.0;
    }

    /** Setzt die Suchmodell-Skalierung (aus der Config; vom Polizei-Handler je Tick aktualisiert). */
    public static void setSearchTuning(SearchModel.Tuning tuning) {
        searchTuning = tuning;
    }

    public static SearchModel.Tuning getSearchTuning() {
        return searchTuning;
    }

    /** Merkt die Position, an der die Polizei den Spieler zuletzt gesehen hat. */
    public static void setLastKnownPosition(UUID playerUUID, double x, double z) {
        lastKnownPositions.put(playerUUID, new double[]{x, z});
    }

    /** Letzte bekannte Position {x, z} oder {@code null}. */
    @Nullable
    public static double[] getLastKnownPosition(UUID playerUUID) {
        return lastKnownPositions.get(playerUUID);
    }

    /** Verbleibende Ticks bis die Mindestzeit außer Sicht erreicht ist (für die HUD-Anzeige). */
    public static long getEscapeTimeRemaining(UUID playerUUID, long currentTick) {
        if (!escapeTimers.containsKey(playerUUID)) {
            return 0;
        }
        int level = getWantedLevel(playerUUID);
        double mult = de.rolandsw.schedulemc.gang.GangEffects.escapeTimeMultiplier(playerUUID);
        double seconds = SearchModel.secondsUntilEligible(level, secondsOutOfSight(playerUUID, currentTick), mult, searchTuning);
        return (long) Math.ceil(seconds * 20.0);
    }

    /**
     * Prüft die GTA-Entkommen-Bedingung (siehe {@link SearchModel#escaped}).
     *
     * @param distanceToLastKnown Abstand des Spielers zur letzten bekannten Position
     */
    public static boolean checkEscapeSuccess(UUID playerUUID, long currentTick, double distanceToLastKnown) {
        if (!isHiding(playerUUID)) return false;

        int level = getWantedLevel(playerUUID);
        double mult = de.rolandsw.schedulemc.gang.GangEffects.escapeTimeMultiplier(playerUUID);
        if (SearchModel.escaped(level, secondsOutOfSight(playerUUID, currentTick), distanceToLastKnown, mult, searchTuning)) {
            // Erfolgreich abgeschüttelt: ALLE Sterne entfernen
            wantedLevels.remove(playerUUID);
            lastCrimeDay.remove(playerUUID);
            lastKnownPositions.remove(playerUUID);
            markAllCrimesServed(playerUUID);
            cancelAutoBounty(playerUUID);
            markDirty();
            stopEscapeTimer(playerUUID);
            de.rolandsw.schedulemc.achievement.AchievementTracker.trackPoliceEscape(playerUUID);
            var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            var escaped = server == null ? null : server.getPlayerList().getPlayer(playerUUID);
            if (escaped != null) {
                de.rolandsw.schedulemc.mission.MissionEventBridge.fireCustom(escaped, "police_escape", 1);
            }
            return true;
        }
        return false;
    }

    // ========== HEALTH MONITORING ==========

    public static boolean isHealthy() {
        return persistence.isHealthy();
    }

    @Nullable
    public static String getLastError() {
        return persistence.getLastError();
    }

    public static String getHealthInfo() {
        return persistence.getHealthInfo();
    }

    // ========== CLIENT-SIDE METHODS ==========

    public static void setClientWantedLevel(int level) {
        clientWantedLevel = level;
    }

    public static void setClientEscapeTime(long timeRemaining) {
        clientEscapeTime = timeRemaining;
    }

    public static int getClientWantedLevel() {
        return clientWantedLevel;
    }

    public static long getClientEscapeTime() {
        return clientEscapeTime;
    }

    public static void setClientSurrender(int ticks) {
        clientSurrenderEndMillis = ticks > 0 ? System.currentTimeMillis() + ticks * 50L : 0L;
    }

    /** Verbleibende Sekunden der Kapitulation auf dem Client (0 = keine). */
    public static int getClientSurrenderSeconds() {
        long left = clientSurrenderEndMillis - System.currentTimeMillis();
        return left <= 0 ? 0 : (int) Math.ceil(left / 1000.0);
    }

    public static void setClientSearch(boolean searching, int x, int z, int radius, int eligibleTotalTicks) {
        clientEligibleTotalTicks = eligibleTotalTicks;
        clientSearching = searching;
        clientSearchX = x;
        clientSearchZ = z;
        clientSearchRadius = radius;
    }

    /** {@code true} solange die Polizei nach dem Spieler sucht (Sterne blinken). */
    public static boolean isClientSearching() {
        return clientSearching;
    }

    public static int getClientEligibleTotalTicks() {
        return clientEligibleTotalTicks;
    }

    public static int getClientSearchX() {
        return clientSearchX;
    }

    public static int getClientSearchZ() {
        return clientSearchZ;
    }

    public static int getClientSearchRadius() {
        return clientSearchRadius;
    }

    // ========== PERSISTENCE ==========

    private static class CrimePersistenceManager extends AbstractPersistenceManager<CrimeData> {

        public CrimePersistenceManager(java.util.function.Supplier<File> dataFile, Gson gson) {
            super(dataFile, gson);
        }

        @Override
        protected Type getDataType() {
            return CrimeData.class;
        }

        @Override
        protected void onDataLoaded(CrimeData data) {
            wantedLevels.clear();
            lastCrimeDay.clear();
            escapeTimers.clear();
            crimeHistory.clear();

            int invalidCount = 0;
            int correctedCount = 0;

            if (data == null) {
                LOGGER.warn("Null data loaded for crime manager");
                return;
            }

            // Load wantedLevels
            if (data.wantedLevels != null) {
                for (Map.Entry<String, Integer> entry : data.wantedLevels.entrySet()) {
                    try {
                        if (entry.getKey() == null || entry.getKey().isEmpty()) {
                            invalidCount++;
                            continue;
                        }
                        UUID playerUUID = UUID.fromString(entry.getKey());
                        Integer level = entry.getValue();
                        if (level == null || level < 0) {
                            level = 0;
                            correctedCount++;
                        }
                        wantedLevels.put(playerUUID, level);
                    } catch (IllegalArgumentException e) {
                        LOGGER.error("Invalid UUID in wanted levels: {}", entry.getKey(), e);
                        invalidCount++;
                    }
                }
            }

            // Load lastCrimeDay
            if (data.lastCrimeDay != null) {
                for (Map.Entry<String, Long> entry : data.lastCrimeDay.entrySet()) {
                    try {
                        if (entry.getKey() == null || entry.getKey().isEmpty()) {
                            invalidCount++;
                            continue;
                        }
                        UUID playerUUID = UUID.fromString(entry.getKey());
                        Long day = entry.getValue();
                        if (day == null || day < 0) {
                            day = 0L;
                            correctedCount++;
                        }
                        lastCrimeDay.put(playerUUID, day);
                    } catch (IllegalArgumentException e) {
                        LOGGER.error("Invalid UUID in last crime day: {}", entry.getKey(), e);
                        invalidCount++;
                    }
                }
            }

            // FIX 5: Load escape timers
            if (data.escapeTimers != null) {
                for (Map.Entry<String, Long> entry : data.escapeTimers.entrySet()) {
                    try {
                        if (entry.getKey() == null || entry.getKey().isEmpty()) continue;
                        UUID playerUUID = UUID.fromString(entry.getKey());
                        Long startTick = entry.getValue();
                        if (startTick != null && startTick >= 0) {
                            escapeTimers.put(playerUUID, startTick);
                        }
                    } catch (IllegalArgumentException e) {
                        LOGGER.error("Invalid UUID in escape timers: {}", entry.getKey(), e);
                    }
                }
                LOGGER.info("Loaded {} escape timers", escapeTimers.size());
            }

            // Letzte bekannte Positionen (Mittelpunkt des Suchkreises)
            if (data.lastKnown != null) {
                for (Map.Entry<String, double[]> entry : data.lastKnown.entrySet()) {
                    try {
                        if (entry.getKey() == null || entry.getValue() == null || entry.getValue().length < 2) continue;
                        lastKnownPositions.put(UUID.fromString(entry.getKey()), entry.getValue());
                    } catch (IllegalArgumentException e) {
                        LOGGER.error("Invalid UUID in last known positions: {}", entry.getKey(), e);
                    }
                }
            }

            // FIX 8: Load crime history
            if (data.crimeRecords != null) {
                for (Map.Entry<String, List<CrimeRecord>> entry : data.crimeRecords.entrySet()) {
                    try {
                        if (entry.getKey() == null || entry.getKey().isEmpty()) continue;
                        UUID playerUUID = UUID.fromString(entry.getKey());
                        List<CrimeRecord> records = entry.getValue();
                        if (records != null) records.removeIf(r -> r == null || r.getType() == null); // entfernte Typen
                        if (records != null && !records.isEmpty()) {
                            crimeHistory.put(playerUUID, new CopyOnWriteArrayList<>(records));
                        }
                    } catch (IllegalArgumentException e) {
                        LOGGER.error("Invalid UUID in crime records: {}", entry.getKey(), e);
                    }
                }
                LOGGER.info("Loaded {} crime history entries", crimeHistory.size());
            }

            if (invalidCount > 0 || correctedCount > 0) {
                LOGGER.warn("Data validation: {} invalid entries, {} corrected entries",
                    invalidCount, correctedCount);
                if (correctedCount > 0) {
                    markDirty();
                }
            }
        }

        @Override
        protected CrimeData getCurrentData() {
            CrimeData data = new CrimeData();

            for (Map.Entry<UUID, Integer> entry : wantedLevels.entrySet()) {
                data.wantedLevels.put(entry.getKey().toString(), entry.getValue());
            }

            for (Map.Entry<UUID, Long> entry : lastCrimeDay.entrySet()) {
                data.lastCrimeDay.put(entry.getKey().toString(), entry.getValue());
            }

            // FIX 5: Persist escape timers
            for (Map.Entry<UUID, Long> entry : escapeTimers.entrySet()) {
                data.escapeTimers.put(entry.getKey().toString(), entry.getValue());
            }

            // Letzte bekannte Positionen
            for (Map.Entry<UUID, double[]> entry : lastKnownPositions.entrySet()) {
                data.lastKnown.put(entry.getKey().toString(), entry.getValue());
            }

            // FIX 8: Persist crime records
            for (Map.Entry<UUID, List<CrimeRecord>> entry : crimeHistory.entrySet()) {
                data.crimeRecords.put(entry.getKey().toString(), entry.getValue());
            }

            return data;
        }

        @Override
        protected String getComponentName() {
            return "Crime System";
        }

        @Override
        protected String getHealthDetails() {
            return String.format("%d Wanted Players, %d Escape Timers, %d Crime Records",
                wantedLevels.size(), escapeTimers.size(), crimeHistory.size());
        }

        @Override
        protected void onCriticalLoadFailure() {
            wantedLevels.clear();
            lastCrimeDay.clear();
            escapeTimers.clear();
            lastKnownPositions.clear();
            crimeHistory.clear();
        }
    }

    private static class CrimeData {
        Map<String, Integer> wantedLevels = new HashMap<>();  // NOPMD
        Map<String, Long> lastCrimeDay = new HashMap<>();  // NOPMD
        Map<String, Long> escapeTimers = new HashMap<>(); // FIX 5  // NOPMD
        Map<String, double[]> lastKnown = new HashMap<>();  // NOPMD
        Map<String, List<CrimeRecord>> crimeRecords = new HashMap<>(); // FIX 8  // NOPMD
    }

    /** Clears all in-memory data so that the next world does not inherit data of the previous one. */
    public static void resetForNewWorld() {
        wantedLevels.clear();
        lastCrimeDay.clear();
        escapeTimers.clear();
        lastKnownPositions.clear();
        crimeHistory.clear();
        persistence.resetPersistenceState();
    }
}
