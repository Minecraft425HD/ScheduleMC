package de.rolandsw.schedulemc.npc.life.witness;

import de.rolandsw.schedulemc.npc.life.NPCLifeConstants;
import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.behavior.BehaviorState;
import de.rolandsw.schedulemc.npc.life.core.EmotionState;
import de.rolandsw.schedulemc.npc.life.core.MemoryType;
import de.rolandsw.schedulemc.npc.life.core.NPCLifeData;
import de.rolandsw.schedulemc.npc.life.social.FactionManager;
import de.rolandsw.schedulemc.npc.life.social.RumorNetwork;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.Tx;
import de.rolandsw.schedulemc.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * WitnessManager - Verwaltet das Zeugensystem mit JSON-Persistenz
 *
 * Funktionen:
 * - Verbrechen erkennen und Zeugen identifizieren
 * - Zeugenberichte erstellen und verwalten
 * - Meldungen an die Polizei koordinieren
 * - Fahndungslisten verwalten
 */
public class WitnessManager extends AbstractPersistenceManager<WitnessManager.WitnessData> {

    // ═══════════════════════════════════════════════════════════
    // SINGLETON
    // ═══════════════════════════════════════════════════════════

    private static volatile WitnessManager instance;
    private static final Object INSTANCE_LOCK = new Object();

    @Nullable
    public static WitnessManager getInstance() {
        return instance;
    }

    public static WitnessManager initialize(MinecraftServer server) {
        WitnessManager result = instance;
        if (result == null) {
            synchronized (INSTANCE_LOCK) {
                result = instance;
                if (result == null) {
                    instance = result = new WitnessManager(server);
                }
            }
        }
        return result;
    }

    /**
     * Gets manager instance for a specific level (convenience method).
     * Note: Manager is server-wide, not per-level.
     */
    public static WitnessManager getManager(ServerLevel level) {
        return getInstance();
    }

    // ═══════════════════════════════════════════════════════════
    // CONSTANTS
    // ═══════════════════════════════════════════════════════════

    /** Maximale Anzahl an Berichten pro Spieler */
    public static final int MAX_REPORTS_PER_PLAYER = 50;

    /** Wie oft wird geprüft ob Berichte gemeldet werden sollen (Ticks) */
    public static final int REPORT_CHECK_INTERVAL = 200; // 10 Sekunden

    // ═══════════════════════════════════════════════════════════
    // DATA
    // ═══════════════════════════════════════════════════════════

    /** Alle Zeugenberichte, nach Täter-UUID gruppiert */
    private final Map<UUID, List<WitnessReport>> reportsByCriminal = new ConcurrentHashMap<>();

    /** Tick-Counter für periodische Prüfungen */
    private int tickCounter = 0;

    // ═══════════════════════════════════════════════════════════
    // CONSTRUCTOR
    // ═══════════════════════════════════════════════════════════

    private WitnessManager(MinecraftServer server) {
        super(
            de.rolandsw.schedulemc.util.WorldPaths.file("npc_life_witness.json"),
            GsonHelper.get()
        );
        load();
    }

    // ═══════════════════════════════════════════════════════════
    // CRIME DETECTION
    // ═══════════════════════════════════════════════════════════

    /**
     * Registriert ein Verbrechen und findet Zeugen
     *
     * @param criminal Der Spieler der das Verbrechen begangen hat
     * @param crimeType Art des Verbrechens
     * @param location Ort des Verbrechens
     * @param level Die ServerLevel
     * @param victim Optional: Opfer des Verbrechens
     * @return Liste der erstellten Zeugenberichte
     */
    public List<WitnessReport> registerCrime(ServerPlayer criminal, CrimeType crimeType,
                                             BlockPos location, ServerLevel level,
                                             @Nullable UUID victim) {

        // Gang perk 'Intimidation': NPCs inside the gang's own territory do not report crimes
        if (de.rolandsw.schedulemc.gang.GangEffects.hasPerkAt(criminal.getUUID(), de.rolandsw.schedulemc.gang.GangPerk.CRIME_INTIMIDATION, location)) {
            return new ArrayList<>();
        }

        long currentTime = level.getGameTime();
        // Tageszaehler wie bei Ablauf und Sternen (Spieltag, nicht Laufzeit der Welt)
        long currentDay = level.getDayTime() / 24000;

        List<WitnessReport> newReports = new ArrayList<>();

        // Zeugen: nur NPCs, die den Taeter sehen (Blickfeld, Sichtlinie, Tageszeit)
        List<CustomNPCEntity> potentialWitnesses = findWitnesses(level, criminal);

        for (CustomNPCEntity witness : potentialWitnesses) {
            // Zeugenbericht erstellen
            WitnessReport report = new WitnessReport(
                criminal.getUUID(),
                witness.getNpcData().getNpcUUID(),
                crimeType,
                location,
                currentTime,
                currentDay
            );

            if (victim != null) {
                report.setVictimUUID(victim);
            }

            // Glaubwürdigkeit basierend auf NPC-Traits
            NPCLifeData lifeData = witness.getLifeData();
            if (lifeData != null) {
                float credibility = 70.0f + lifeData.getTraits().getHonesty() * 0.3f;
                report.setWitnessCredibility(credibility);
            }

            // Ruft dieser Zeuge die Polizei? Dann laeuft ein Anruf, der unterbrochen werden kann
            double callChance = de.rolandsw.schedulemc.npc.personality.NPCPersonalityTrait
                .forNpc(report.getWitnessNPCUUID()).getPoliceCallChance();
            if (WitnessCallRules.willCall(ThreadLocalRandom.current().nextDouble(), callChance)) {
                report.setWillCall(true);
                report.startCall(WitnessCallRules.callSeconds(ThreadLocalRandom.current().nextDouble()));
                // Mehrere Zeugen: die Warnung kommt nur einmal
                if (newReports.stream().noneMatch(WitnessReport::willCall)) {
                    criminal.sendSystemMessage(Tx.c("§e⚠ A witness is calling the police! Silence them before the call goes through."));
                }
            }

            // Report speichern
            addReport(report);
            newReports.add(report);

            // NPC reagiert auf das Verbrechen
            reactToCrime(witness, criminal, crimeType, report.willCall());
        }

        // Gerücht erstellen
        RumorNetwork network = RumorNetwork.getNetwork(level);
        network.createRumor(
            criminal.getUUID(),
            crimeType.getAssociatedRumor(),
            crimeType.getDisplayName() + " at " + location.toShortString(),
            currentDay,
            potentialWitnesses.isEmpty() ? null : potentialWitnesses.get(0).getNpcData().getNpcUUID()
        );

        // Fraktions-Reputation anpassen
        FactionManager.getManager(level).onCrimeCommitted(
            criminal.getUUID(),
            crimeType.name(),
            crimeType.getSeverity()
        );

        return newReports;
    }

    /** NPCs, die den Taeter gerade sehen koennen (wach, Life-System aktiv, Blickfeld und Sichtlinie). */
    public List<CustomNPCEntity> findWitnesses(ServerLevel level, ServerPlayer criminal) {
        AABB box = criminal.getBoundingBox().inflate(PerceptionRules.DAY_RANGE);
        return level.getEntitiesOfClass(CustomNPCEntity.class, box, npc ->
            npc.getBehaviorState() != BehaviorState.SLEEPING
                && npc.getNpcType() != de.rolandsw.schedulemc.npc.data.NPCType.POLICE
                && npc.getLifeData() != null && npc.isLifeSystemEnabled()
                && !npc.getPersistentData().getBoolean("IsKnockedOut")
                && PerceptionService.canSee(npc, criminal));
    }

    /** Gibt es mindestens einen NPC, der den Taeter sieht? */
    public boolean hasWitnessNear(ServerLevel level, ServerPlayer criminal) {
        return !findWitnesses(level, criminal).isEmpty();
    }

    /**
     * NPC-Reaktion auf beobachtetes Verbrechen
     */
    private void reactToCrime(CustomNPCEntity witness, ServerPlayer criminal, CrimeType crimeType, boolean callsPolice) {
        NPCLifeData lifeData = witness.getLifeData();
        if (lifeData == null) return;

        // Erinnerung speichern
        lifeData.getMemory().addMemory(
            criminal.getUUID(),
            MemoryType.CRIME_WITNESSED,
            "Witnessed: " + crimeType.getDisplayName(),
            crimeType.getSeverity() + 2
        );

        // Tags hinzufügen
        lifeData.getMemory().addPlayerTag(criminal.getUUID(), NPCLifeConstants.PlayerTags.CRIMINAL);
        if (crimeType.isViolent()) {
            lifeData.getMemory().addPlayerTag(criminal.getUUID(), "Dangerous");
        }

        // Zuruf des Zeugen
        de.rolandsw.schedulemc.npc.overhead.NPCOverhead.say(witness, crimeType.isViolent() ? "overhead.witness.help" : "overhead.witness.hey",
            de.rolandsw.schedulemc.npc.overhead.OverheadStatus.Style.WARNING);

        // Emotion auslösen
        float emotionIntensity = crimeType.getSeverity() * 10.0f;
        if (crimeType.isViolent()) {
            lifeData.getEmotions().trigger(EmotionState.FEARFUL, emotionIntensity);
        } else {
            lifeData.getEmotions().trigger(EmotionState.SUSPICIOUS, emotionIntensity * 0.7f);
        }

        // Sicherheit reduzieren
        lifeData.getNeeds().modifySafety(-crimeType.getSafetyImpact());

        // Behavior Engine informieren
        if (witness.getBehaviorEngine() != null) {
            witness.getBehaviorEngine().onWitnessCrime(
                criminal,
                crimeType.name(),
                crimeType.getSeverity(),
                callsPolice
            );
        }
    }

    // ═══════════════════════════════════════════════════════════
    // REPORT MANAGEMENT
    // ═══════════════════════════════════════════════════════════

    /**
     * Fügt einen Zeugenbericht hinzu
     */
    public void addReport(WitnessReport report) {
        List<WitnessReport> reports = reportsByCriminal.computeIfAbsent(
            report.getCriminalUUID(), k -> new ArrayList<>()
        );

        // Limit einhalten: Direkte Index-Suche statt O(n²) stream().min() in while-Loop
        while (reports.size() >= MAX_REPORTS_PER_PLAYER) {
            int oldestIdx = 0;
            long oldestTs = Long.MAX_VALUE;
            for (int i = 0; i < reports.size(); i++) {
                long ts = reports.get(i).getTimestamp();
                if (ts < oldestTs) { oldestTs = ts; oldestIdx = i; }
            }
            reports.remove(oldestIdx);
        }

        reports.add(report);
        markDirty();
    }

    /**
     * Holt alle Berichte über einen Spieler
     */
    public List<WitnessReport> getReportsAbout(UUID criminalUUID) {
        return reportsByCriminal.getOrDefault(criminalUUID, Collections.emptyList());
    }

    /**
     * Holt alle nicht gemeldeten Berichte über einen Spieler
     */
    public List<WitnessReport> getUnreportedReports(UUID criminalUUID) {
        List<WitnessReport> all = getReportsAbout(criminalUUID);
        List<WitnessReport> result = new ArrayList<>();
        for (WitnessReport r : all) {
            if (!r.isReported() && !r.isBribed()) result.add(r);
        }
        return result;
    }

    /**
     * Holt den Bericht eines bestimmten Zeugen über einen Spieler
     */
    @Nullable
    public WitnessReport getReportByWitness(UUID criminalUUID, UUID witnessNPCUUID) {
        for (WitnessReport r : getReportsAbout(criminalUUID)) {
            if (r.getWitnessNPCUUID().equals(witnessNPCUUID) && !r.isReported() && !r.isBribed()) {
                return r;
            }
        }
        return null;
    }

    // ═══════════════════════════════════════════════════════════
    // TICK / UPDATE
    // ═══════════════════════════════════════════════════════════

    /**
     * Wird jede Sekunde aufgerufen: laufende Zeugen-Anrufe weiterzaehlen, abbrechen oder abschliessen.
     */
    public void tick(ServerLevel level) {
        tickCounter++;
        tickCalls(level);

        if (tickCounter >= REPORT_CHECK_INTERVAL) {
            tickCounter = 0;
            removeExpired(level);
        }
    }

    private void removeExpired(ServerLevel level) {
        long currentDay = level.getDayTime() / 24000;
        for (List<WitnessReport> reports : reportsByCriminal.values()) {
            reports.removeIf(r -> !r.isValid(currentDay));
        }
        reportsByCriminal.entrySet().removeIf(e -> e.getValue().isEmpty());
    }

    /**
     * Laufende Anrufe. Ein Anruf bricht ab, wenn der Zeuge bewusstlos oder weg ist, bestochen wurde
     * oder vom Taeter mit einer Waffe bedroht wird. Beim Abbruch geht die Tat (Sterne und Record) an einen
     * anderen Anrufer; gibt es keinen, passiert nichts.
     */
    private void tickCalls(ServerLevel level) {
        long currentDay = level.getDayTime() / 24000;
        for (Map.Entry<UUID, List<WitnessReport>> entry : reportsByCriminal.entrySet()) {
            ServerPlayer criminal = level.getServer().getPlayerList().getPlayer(entry.getKey());
            for (WitnessReport report : new ArrayList<>(entry.getValue())) {
                if (!report.hasRunningCall()) continue;
                CustomNPCEntity witness = de.rolandsw.schedulemc.managers.NPCEntityRegistry
                    .getNPCByDataId(report.getWitnessNPCUUID(), level); // Berichte speichern die Daten-ID
                boolean knockedOut = witness != null && witness.getPersistentData().getBoolean("IsKnockedOut");
                boolean threatened = witness != null && criminal != null
                    && WitnessCallRules.isThreatened(witness.distanceTo(criminal),
                        de.rolandsw.schedulemc.npc.events.NPCKnockoutHandler.isHoldingWeapon(criminal));
                if (witness == null || knockedOut || threatened || report.isBribed()) {
                    interrupt(report, entry.getValue(), criminal);
                    continue;
                }
                de.rolandsw.schedulemc.npc.overhead.NPCOverhead.status(witness, de.rolandsw.schedulemc.npc.overhead.OverheadStatus.CALLING_POLICE);
                if (report.tickCall()) {
                    completeCall(level, report, criminal, currentDay);
                }
            }
        }
    }

    /** Der Taeter trifft diesen Zeugen: ein laufender Anruf von ihm bricht ab. */
    public void interruptCallsOf(UUID criminalUUID, UUID witnessNpcUUID) {
        List<WitnessReport> reports = reportsByCriminal.get(criminalUUID);
        if (reports == null) return;
        for (WitnessReport report : new ArrayList<>(reports)) {
            if (report.hasRunningCall() && report.getWitnessNPCUUID().equals(witnessNpcUUID)) {
                interrupt(report, reports, null);
            }
        }
    }

    private void interrupt(WitnessReport report, List<WitnessReport> sameCriminal, @Nullable ServerPlayer criminal) {
        int stars = report.carriesCrime() ? report.releaseCrime() : -1;
        boolean carried = stars >= 0;
        report.cancelCall();
        if (carried) {
            for (WitnessReport other : sameCriminal) {
                if (other != report && other.isCallActive() && other.getTimestamp() == report.getTimestamp()) {
                    other.carryCrime(stars);
                    carried = false;
                    break;
                }
            }
        }
        if (criminal != null) {
            criminal.sendSystemMessage(carried
                ? Tx.c("§aThe witness's call was interrupted. Nobody reported you.")
                : Tx.c("§aA witness's call was interrupted."));
        }
    }

    private void completeCall(ServerLevel level, WitnessReport report, @Nullable ServerPlayer criminal, long currentDay) {
        report.markAsReported();
        if (report.carriesCrime()) {
            int stars = report.releaseCrime();
            de.rolandsw.schedulemc.npc.crime.CrimeManager.addCrimeRecord(
                report.getCriminalUUID(), report.getCrimeType(), report.getCrimeLocation());
            if (stars > 0) {
                de.rolandsw.schedulemc.npc.crime.CrimeManager.addWantedLevel(report.getCriminalUUID(), stars, currentDay);
            }
            var type0 = de.rolandsw.schedulemc.npc.crime.evidence.Evidence.EvidenceType.WITNESS_TESTIMONY;
            de.rolandsw.schedulemc.npc.crime.evidence.EvidenceManager.initialize(level.getServer())
                .addEvidence(report.getCriminalUUID(), type0, report.getCrimeLocation(), type0.baseReliability,
                    report.getCrimeType().name(), report.getWitnessNPCUUID());
            if (criminal != null) {
                criminal.sendSystemMessage(Tx.c("§c§lA witness has reported you to the police!"));
            }
        }
    }

    /**
     * Wird bei Tageswechsel aufgerufen
     */
    public void onDayChange(long currentDay) {
        // Berichte altern lassen
        reportsByCriminal.values().forEach(reports ->
            reports.removeIf(r -> !r.isValid(currentDay))
        );
    }

    // ═══════════════════════════════════════════════════════════
    // QUERIES
    // ═══════════════════════════════════════════════════════════

    /**
     * Gibt das schwerwiegendste ungemeldete Verbrechen zurück
     */
    @Nullable
    public WitnessReport getMostSevereCrime(UUID playerUUID) {
        WitnessReport best = null;
        int bestSeverity = Integer.MIN_VALUE;
        for (WitnessReport r : getUnreportedReports(playerUUID)) {
            int severity = r.getCrimeType().getSeverity();
            if (severity > bestSeverity) { bestSeverity = severity; best = r; }
        }
        return best;
    }

    // ═══════════════════════════════════════════════════════════
    // ABSTRACT PERSISTENCE MANAGER IMPLEMENTATION
    // ═══════════════════════════════════════════════════════════

    @Override
    protected Type getDataType() {
        return new TypeToken<WitnessData>(){}.getType();
    }

    @Override
    protected void onDataLoaded(WitnessData data) {
        reportsByCriminal.clear();

        int invalidCount = 0;
        int correctedCount = 0;

        // Validate and load reports
        if (data.reports != null) {
            // Check collection size
            if (data.reports.size() > 10000) {
                LOGGER.warn("Reports map size ({}) exceeds limit, potential corruption",
                    data.reports.size());
                correctedCount++;
            }

            for (Map.Entry<UUID, List<WitnessReport>> entry : data.reports.entrySet()) {
                try {
                    UUID criminalUUID = entry.getKey();
                    List<WitnessReport> reports = entry.getValue();

                    // NULL CHECK
                    if (reports == null) {
                        LOGGER.warn("Null reports list for criminal {}, skipping", criminalUUID);
                        invalidCount++;
                        continue;
                    }

                    reports.removeIf(r -> r == null || r.getCrimeType() == null); // entfernte Typen

                    // VALIDATE LIST SIZE
                    if (reports.size() > 1000) {
                        LOGGER.warn("Criminal {} has too many reports ({}), truncating to 1000",
                            criminalUUID, reports.size());
                        reports = new ArrayList<>(reports.subList(0, 1000));
                        correctedCount++;
                    }

                    // VALIDATE REPORTS - check for null entries
                    List<WitnessReport> validReports = new ArrayList<>();
                    for (WitnessReport report : reports) {
                        if (report == null) {
                            LOGGER.warn("Criminal {} has null report, skipping", criminalUUID);
                            invalidCount++;
                            continue;
                        }
                        validReports.add(report);
                    }

                    if (validReports.size() != reports.size()) {
                        correctedCount++;
                    }

                    reportsByCriminal.put(criminalUUID, validReports);
                } catch (Exception e) {
                    LOGGER.error("Error loading reports for criminal {}", entry.getKey(), e);
                    invalidCount++;
                }
            }
        }

        // SUMMARY
        if (invalidCount > 0 || correctedCount > 0) {
            LOGGER.warn("Data validation: {} invalid entries, {} corrected entries",
                invalidCount, correctedCount);
            if (correctedCount > 0) {
                markDirty(); // Re-save corrected data
            }
        }
    }

    @Override
    protected WitnessData getCurrentData() {
        WitnessData data = new WitnessData();
        data.reports = new HashMap<>(reportsByCriminal);
        return data;
    }

    @Override
    protected String getComponentName() {
        return "WitnessManager";
    }

    @Override
    protected String getHealthDetails() {
        int totalReports = 0;
        for (List<WitnessReport> reports : reportsByCriminal.values()) totalReports += reports.size();
        return String.format("%d reports", totalReports);
    }

    @Override
    protected void onCriticalLoadFailure() {
        reportsByCriminal.clear();
    }

    // ═══════════════════════════════════════════════════════════
    // DATA CLASSES FOR JSON SERIALIZATION
    // ═══════════════════════════════════════════════════════════

    public static class WitnessData {
        public Map<UUID, List<WitnessReport>> reports;
    }

    // ═══════════════════════════════════════════════════════════
    // Utility
    // ═══════════════════════════════════════════════════════════

    @Override
    public String toString() {
        int totalReports = 0;
        for (List<WitnessReport> reports : reportsByCriminal.values()) totalReports += reports.size();
        return String.format("WitnessManager{reports=%d}", totalReports);
    }

    /** Drops the singleton so that the next world starts with fresh state and its own data files. */
    public static synchronized void resetInstance() {
        instance = null;
    }
}
