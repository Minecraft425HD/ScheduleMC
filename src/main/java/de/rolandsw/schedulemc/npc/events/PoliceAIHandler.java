package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.util.EventHelper;
import de.rolandsw.schedulemc.util.ConfigCache;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.crime.PoliceBalance;
import de.rolandsw.schedulemc.npc.crime.SearchModel;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.npc.network.WantedLevelSyncPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;

/**
 * Polizei-KI System:
 * - Patrouilliert und sucht Verbrecher
 * - Verfolgt Spieler mit Wanted-Level
 * - Festnahme bei Kontakt (konfigurierbarer Cooldown)
 * - Gefängnis-System mit Timer
 * - Indoor-Versteck-System
 * - Polizei sucht in Gebieten wo Spieler zuletzt gesehen wurde
 */
public class PoliceAIHandler {

    private static final Logger LOGGER = LogUtils.getLogger();

    // Konstanten
    private static final int AI_UPDATE_INTERVAL_TICKS = 20; // Alle 1 Sekunde
    private static final int MAX_ARREST_TIMER_ENTRIES = 1000;
    private static final int MAX_CACHE_ENTRIES = 500; // Max Einträge für LRU-Caches

    /** Zuletzt gemeldete Restsekunde der Festnahme, damit nur einer von mehreren Beamten sie meldet. */
    private static final Map<UUID, Integer> announcedArrestSecond = new java.util.concurrent.ConcurrentHashMap<>();

    /** Fahndungsstufe, nach der die Polizei handelt: Haeftlinge werden nicht gesucht. */
    static int huntedLevel(UUID playerUUID) {
        return de.rolandsw.schedulemc.npc.crime.prison.PrisonManager.getInstance().isPrisoner(playerUUID)
            ? 0 : CrimeManager.getWantedLevel(playerUUID);
    }

    /** Last tick an officer was in arrest range of the player. */
    private static final Map<UUID, Long> arrestHeld = new java.util.concurrent.ConcurrentHashMap<>();
    private static final long ARREST_HOLD_TICKS = 45;
    private static final double ARREST_SLACK = 1.5;
    // UUID -> Arrest Start Time (in Ticks) - mit automatischem Cleanup
    // SICHERHEIT: Collections.synchronizedMap wrapper, da LinkedHashMap nicht thread-safe ist
    private static final Map<UUID, Long> arrestTimers = Collections.synchronizedMap(
        new LinkedHashMap<UUID, Long>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<UUID, Long> eldest) {
                return size() > MAX_ARREST_TIMER_ENTRIES;
            }
        }
    );

    // NPC UUID -> Last Pursuit Target (um zu wissen wen wir verfolgt haben) - LRU Cache
    // SICHERHEIT: Collections.synchronizedMap wrapper, da LinkedHashMap nicht thread-safe ist
    private static final Map<UUID, UUID> lastPursuitTarget = Collections.synchronizedMap(
        new LinkedHashMap<UUID, UUID>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<UUID, UUID> eldest) {
                return size() > MAX_CACHE_ENTRIES;
            }
        }
    );

    // Wanted-Level Sync Cache (verhindert unnötige Netzwerk-Pakete) - LRU Cache
    // SICHERHEIT: Collections.synchronizedMap wrapper, da LinkedHashMap nicht thread-safe ist
    private static final Map<UUID, Integer> lastSyncedWantedLevel = Collections.synchronizedMap(
        new LinkedHashMap<UUID, Integer>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<UUID, Integer> eldest) {
                return size() > MAX_CACHE_ENTRIES;
            }
        }
    );

    // Suchkreis-Sync Cache (Radius/Mittelpunkt, 0 = keine Suche)
    private static final Map<UUID, Long> lastSyncedSearch = new java.util.concurrent.ConcurrentHashMap<>();

    // Escape-Time Sync Cache (verhindert unnötige Netzwerk-Pakete) - LRU Cache
    // SICHERHEIT: Collections.synchronizedMap wrapper, da LinkedHashMap nicht thread-safe ist
    private static final Map<UUID, Long> lastSyncedEscapeTime = Collections.synchronizedMap(
        new LinkedHashMap<UUID, Long>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<UUID, Long> eldest) {
                return size() > MAX_CACHE_ENTRIES;
            }
        }
    );

    // ═══════════════════════════════════════════════════════════════════════════
    // OPTIMIERUNG: Globaler Spieler-Cache (aktualisiert alle 5 Ticks = 250ms)
    // Verhindert teure getEntitiesOfClass() Aufrufe für jeden Polizisten
    // Atomic swap statt clear()+put() verhindert Race Conditions
    // ═══════════════════════════════════════════════════════════════════════════
    private static volatile Map<UUID, CachedPlayerData> playerCache = Map.of();
    private static volatile long lastCacheUpdateTick = -1;
    private static final int CACHE_UPDATE_INTERVAL = 5; // Alle 5 Ticks (250ms) statt jeden Tick

    // ═══════════════════════════════════════════════════════════════════════════
    // OPTIMIERUNG: Polizei-NPC-Cache (aktualisiert alle 10 Ticks = 500ms)
    // Verhindert teuren getEntitiesOfClass() World-Scan pro Spieler pro Tick
    // ═══════════════════════════════════════════════════════════════════════════
    private static volatile List<CachedPoliceData> policeCache = List.of();
    private static volatile long lastPoliceCacheUpdateTick = -1;
    private static final int POLICE_CACHE_UPDATE_INTERVAL = 10; // Alle 10 Ticks (500ms)

    /**
     * Gecachte Spielerdaten für schnellen Zugriff
     */
    private static class CachedPlayerData {
        final ServerPlayer player;
        final Vec3 position;

        CachedPlayerData(ServerPlayer player) {
            this.player = player;
            this.position = player.position();
        }
    }

    /**
     * Gecachte Polizei-NPC-Daten für schnellen Zugriff ohne World-Scan
     */
    private static class CachedPoliceData {
        final CustomNPCEntity npc;
        final Vec3 position;
        final UUID uuid;

        CachedPoliceData(CustomNPCEntity npc) {
            this.npc = npc;
            this.position = npc.position();
            this.uuid = npc.getUUID();
        }
    }

    /**
     * Aktualisiert den Spieler-Cache alle 5 Ticks (250ms).
     * Baut neuen Cache auf und tauscht ihn atomar aus (kein clear()+put() mehr).
     * Sollte vom Server-Tick-Handler aufgerufen werden.
     *
     * @param server Der Minecraft Server
     * @param currentTick Aktueller Game-Tick
     */
    public static void updatePlayerCache(net.minecraft.server.MinecraftServer server, long currentTick) {
        // Nur alle 5 Ticks aktualisieren (250ms statt 50ms)
        if (currentTick - lastCacheUpdateTick < CACHE_UPDATE_INTERVAL) return;
        lastCacheUpdateTick = currentTick;

        // Neuen Cache aufbauen und atomar tauschen (keine Race Condition möglich)
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        Map<UUID, CachedPlayerData> newCache = new HashMap<>(players.size() * 2);  // NOPMD
        for (ServerPlayer player : players) {
            newCache.put(player.getUUID(), new CachedPlayerData(player));
        }
        playerCache = newCache;
    }

    /**
     * Aktualisiert den Polizei-NPC-Cache alle 10 Ticks (500ms).
     * Ersetzt teuren getEntitiesOfClass() World-Scan pro Spieler pro Tick.
     *
     * @param server Der Minecraft Server
     * @param currentTick Aktueller Game-Tick
     */
    public static void updatePoliceCache(net.minecraft.server.MinecraftServer server, long currentTick) {
        if (currentTick - lastPoliceCacheUpdateTick < POLICE_CACHE_UPDATE_INTERVAL) return;
        lastPoliceCacheUpdateTick = currentTick;

        List<CachedPoliceData> newCache = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (net.minecraft.world.entity.Entity entity : level.getAllEntities()) {
                if (entity instanceof CustomNPCEntity npc
                        && npc.getNpcType() == NPCType.POLICE
                        && !npc.getPersistentData().getBoolean("IsKnockedOut")) {
                    newCache.add(new CachedPoliceData(npc));
                }
            }
        }
        policeCache = newCache;
    }

    /**
     * Findet Polizei-NPCs im Radius einer Position (nutzt Cache statt World-Scan).
     * O(n) mit n = Anzahl Polizei-NPCs statt O(alle World Entities).
     *
     * @param center Zentrum der Suche
     * @param radius Suchradius
     * @param result Wiederverwendbare Liste (wird geleert und gefüllt)
     */
    public static void getPoliceInRadius(Vec3 center, double radius, List<CustomNPCEntity> result) {
        result.clear();
        double radiusSq = radius * radius;
        for (CachedPoliceData data : policeCache) {
            if (data.position.distanceToSqr(center) <= radiusSq) {
                result.add(data.npc);
            }
        }
    }

    /**
     * Findet Spieler im Radius einer Position (nutzt Cache statt Entity-Lookup)
     * O(n) mit n = Anzahl Online-Spieler (typisch 10-100) statt World-Entity-Scan
     *
     * @param center Zentrum der Suche
     * @param radius Suchradius
     * @return Liste von Spielern im Radius
     */
    private static List<ServerPlayer> getPlayersInRadius(Vec3 center, double radius) {
        List<ServerPlayer> result = new ArrayList<>();
        double radiusSq = radius * radius;

        for (CachedPlayerData data : playerCache.values()) {
            if (data.position.distanceToSqr(center) <= radiusSq) {
                result.add(data.player);
            }
        }

        return result;
    }


    /**
     * Polizei-KI: Sucht Verbrecher und verfolgt sie
     */
    @SubscribeEvent
    public void onPoliceAI(LivingEvent.LivingTickEvent event) {
        EventHelper.handleLivingTick(event, () -> {
            if (!(event.getEntity() instanceof CustomNPCEntity npc)) return;
            if (npc.getNpcType() != NPCType.POLICE) return;

        // Prüfe ob Polizei knockout ist
        if (npc.getPersistentData().getBoolean("IsKnockedOut")) {
            return; // Keine AI während knockout
        }

        // Nur alle 20 Ticks (1 Sekunde) prüfen
        if (npc.tickCount % AI_UPDATE_INTERVAL_TICKS != 0) return;

        long currentTick = npc.level().getGameTime();

        // Lade Config-Werte (aus Cache für bessere Performance)
        int detectionRadius = ConfigCache.getPoliceDetectionRadius();
        double arrestDistance = ConfigCache.getPoliceArrestDistance();
        long arrestCooldown = ConfigCache.getPoliceArrestCooldownTicks();

        // Prüfe ob Polizei gerade sucht
        if (PoliceSearchBehavior.isSearching(npc)) {
            UUID searchTarget = PoliceSearchBehavior.getSearchTarget(npc);

            if (PoliceSearchBehavior.isSearchExpired(searchTarget, currentTick)) {
                // Suche abgebrochen
                PoliceSearchBehavior.stopSearch(npc, searchTarget);
                PoliceBackupSystem.unregisterPolice(searchTarget, npc.getUUID());
                if (LOGGER.isDebugEnabled()) {
                    LOGGER.debug("[POLICE] {} has given up the search", npc.getNpcName());
                }
            } else {
                // Weiter suchen
                if (LOGGER.isDebugEnabled()) {
                    LOGGER.debug("[POLICE] {} continues search", npc.getNpcName());
                }
                PoliceSearchBehavior.searchArea(npc, searchTarget, currentTick);
            }
        }

        // Prüfe ob diese Polizei einer Verfolgung zugewiesen ist (Backup-System)
        UUID assignedTarget = PoliceBackupSystem.getAssignedTarget(npc.getUUID());
        ServerPlayer targetCriminal = null;
        int highestWantedLevel = 0;

        if (assignedTarget != null) {
            // Diese Polizei hat ein zugewiesenes Ziel (Verstärkung)
            ServerPlayer assignedPlayer = npc.level().getServer().getPlayerList().getPlayer(assignedTarget);
            if (assignedPlayer != null && huntedLevel(assignedTarget) > 0
                    && !PoliceSearchBehavior.isPlayerHidden(assignedPlayer, npc)) {
                targetCriminal = assignedPlayer;
                highestWantedLevel = huntedLevel(assignedTarget);
                if (LOGGER.isDebugEnabled()) {
                    LOGGER.debug("[BACKUP] {} pursues assigned target: {}",
                        npc.getNpcName(), assignedPlayer.getName().getString());
                }
            }
        }

        // Wenn kein zugewiesenes Ziel, suche Verbrecher in der Nähe
        if (targetCriminal == null) {
            // OPTIMIERT: Nutze gecachte Spieler-Positionen statt teuren Entity-Scan
            List<ServerPlayer> nearbyPlayers = getPlayersInRadius(npc.position(),
                    (int) Math.ceil(detectionRadius * RecognitionRules.KNOWN));

            // Finde Spieler mit höchstem Wanted-Level
            for (ServerPlayer player : nearbyPlayers) {
                int wantedLevel = huntedLevel(player.getUUID());
                // the car the police are looking for is spotted from further away
                if (npc.distanceTo(player) > detectionRadius * WantedVehicle.recognition(player)) {
                    continue;
                }

                // Hoechste Stufe zuerst, bei Gleichstand der naechste
                if (wantedLevel > 0 && (wantedLevel > highestWantedLevel || wantedLevel == highestWantedLevel
                        && targetCriminal != null && npc.distanceToSqr(player) < npc.distanceToSqr(targetCriminal))) {
                    // Prüfe ob Spieler versteckt ist
                    if (!PoliceSearchBehavior.isPlayerHidden(player, npc)) {
                        targetCriminal = player;
                        highestWantedLevel = wantedLevel;
                    }
                }
            }
        }

        // Zustand per Automat bestimmen (reine Logik, siehe PoliceStateMachine)
        boolean hasTarget = targetCriminal != null;
        boolean hidden = hasTarget && PoliceSearchBehavior.isPlayerHidden(targetCriminal, npc);
        boolean searching = PoliceSearchBehavior.isSearching(npc);
        UUID lastTarget = lastPursuitTarget.get(npc.getUUID());
        // Kampf: Gegenwehr (Angriff auf die Polizei, gezogene Waffe) oder Schiessbefehl (5 Sterne)
        boolean combatOn = ModConfigHandler.COMMON.POLICE_COMBAT_ENABLED.get();
        boolean surrendered = hasTarget && PoliceSurrender.isSurrendered(targetCriminal.getUUID(), currentTick);
        boolean resisting = hasTarget && !surrendered
            && PoliceCombat.isResisting(targetCriminal, currentTick, highestWantedLevel);
        boolean armed = hasTarget && NPCKnockoutHandler.isHoldingWeapon(targetCriminal);
        PoliceCombatRules.FireMode fireMode = combatOn && hasTarget && !surrendered
            ? PoliceCombatRules.fireMode(highestWantedLevel, resisting) : PoliceCombatRules.FireMode.NONE;
        boolean wasRetreating = npc.getPersistentData().getBoolean("PoliceRetreating");
        boolean retreat = fireMode != PoliceCombatRules.FireMode.NONE
            && PoliceCombatRules.shouldRetreat(npc.getHealth(), npc.getMaxHealth(), wasRetreating);
        if (wasRetreating && !retreat && !PoliceCombatRules.shouldRetreat(npc.getHealth(), npc.getMaxHealth(), true)) {
            npc.getPersistentData().remove("PoliceRetreating");
        } else if (retreat && !wasRetreating) {
            npc.getPersistentData().putBoolean("PoliceRetreating", true);
            de.rolandsw.schedulemc.npc.overhead.NPCOverhead.say(npc, "overhead.police.backup", de.rolandsw.schedulemc.npc.overhead.OverheadStatus.Style.ALERT);
        }
        boolean engage = fireMode != PoliceCombatRules.FireMode.NONE
            && npc.distanceTo(targetCriminal) <= PoliceCombatRules.ENGAGE_DISTANCE;
        // Laeuft die Festnahme schon, darf der Abstand etwas schwanken, sonst bricht jeder Schritt sie ab
        double reach = hasTarget && arrestTimers.containsKey(targetCriminal.getUUID())
            ? arrestDistance + ARREST_SLACK : arrestDistance;
        boolean arrestRange = hasTarget && npc.distanceTo(targetCriminal) < reach
            && PoliceCombatRules.arrestAllowed(highestWantedLevel, combatOn, surrendered)
            // Waehrend einer Verwarnung laeuft die Frist: kein anderer Beamter nimmt dabei fest
            && !PoliceWarningSystem.isWarned(targetCriminal.getUUID());

        // Verwarnen kann nur, wer nah genug ist; entfernte Einheiten laufen erst hin
        boolean warnEligible = hasTarget && fireMode == PoliceCombatRules.FireMode.NONE && !surrendered
            && PoliceWarningSystem.shouldWarnInsteadOfPursue(highestWantedLevel)
            && npc.distanceTo(targetCriminal) <= PoliceStateMachine.WARN_DISTANCE
            // Laeuft schon eine Festnahme, verwarnt niemand mehr (das braeche sie ab)
            && !arrestTimers.containsKey(targetCriminal.getUUID());
        // Der Status der Verwarnung wird genau einmal je Durchlauf geprueft (er hat Folgen: Flucht, Strafe)
        PoliceWarningSystem.WarningStatus warnStatus = hasTarget && PoliceWarningSystem.isWarned(targetCriminal.getUUID())
            ? PoliceWarningSystem.checkWarningStatus(targetCriminal, currentTick)
            : PoliceWarningSystem.WarningStatus.NONE;
        boolean fled = warnStatus == PoliceWarningSystem.WarningStatus.FLED;
        PoliceStateMachine.State state = PoliceStateMachine.next(new PoliceStateMachine.Input(
            hasTarget, hidden, arrestRange,
            warnEligible, fled, searching, !hasTarget && !searching && lastTarget != null,
            engage, retreat && hasTarget));

        PoliceDebug.record(npc.getUUID(), new PoliceDebug.Snapshot(currentTick, highestWantedLevel, hasTarget,
            resisting, armed, surrendered, fireMode.name(), state.name()));

        // Befehle werden jede Sekunde neu gesetzt; der jeweilige Zweig unten gibt sie wieder aus
        PoliceOrders.clear(npc.getUUID());

        if (state != PoliceStateMachine.State.COMBAT && state != PoliceStateMachine.State.RETREAT) {
            PoliceCombat.holster(npc);
        }

        // everything but the chase itself happens on foot
        if (state != PoliceStateMachine.State.PURSUE && hasTarget) {
            PoliceCarPursuit.stop(npc);
        }

        switch (state) {
            case ARREST -> {
                // Spieler gefunden! Stoppe Suchverhalten falls aktiv
                if (searching) {
                    PoliceSearchBehavior.stopSearch(npc, targetCriminal.getUUID());
                }
                lastPursuitTarget.put(npc.getUUID(), targetCriminal.getUUID());
                UUID playerUUID = targetCriminal.getUUID();

                // SICHERHEIT: Atomare Operation verhindert Race Condition
                // wenn mehrere Polizisten gleichzeitig versuchen zu arrestieren
                Long lastHeld = arrestHeld.put(playerUUID, currentTick);
                if (lastHeld == null || currentTick - lastHeld > ARREST_HOLD_TICKS) {
                    arrestTimers.remove(playerUUID);
                }
                Long previousStartTick = arrestTimers.putIfAbsent(playerUUID, currentTick);

                // Fesseln: wer stillsteht, verlangsamt ist oder sich ergeben hat, ist nach hoechstens 3 s dran
                boolean still = ArrestRules.isStill(PoliceSurrender.speedOf(playerUUID),
                    targetCriminal.hasEffect(MobEffects.MOVEMENT_SLOWDOWN));
                long cuffTicks = ArrestRules.cuffTicks(arrestCooldown, still, surrendered);

                if (previousStartTick == null) {
                    int cooldownSeconds = (int) Math.ceil(cuffTicks / 20.0);
                    targetCriminal.sendSystemMessage(Component.translatable("event.police.arrest_in_progress", cooldownSeconds));
                    de.rolandsw.schedulemc.npc.overhead.NPCOverhead.status(npc, de.rolandsw.schedulemc.npc.overhead.OverheadStatus.ARRESTING, cooldownSeconds);
                } else {
                    long elapsed = currentTick - previousStartTick;
                    if (elapsed >= cuffTicks) {
                        arrestPlayer(npc, targetCriminal, surrendered);
                        arrestTimers.remove(playerUUID);
                    } else if (elapsed % 20 == 0) {
                        int remainingSeconds = (int) Math.ceil((cuffTicks - elapsed) / 20.0);
                        if (!Integer.valueOf(remainingSeconds).equals(announcedArrestSecond.put(playerUUID, remainingSeconds))) {
                            targetCriminal.sendSystemMessage(Component.translatable("event.police.arrest_in", remainingSeconds));
                        }
                        de.rolandsw.schedulemc.npc.overhead.NPCOverhead.status(npc, de.rolandsw.schedulemc.npc.overhead.OverheadStatus.ARRESTING, remainingSeconds);
                    }
                }
            }
            case WARN -> {
                if (searching) {
                    PoliceSearchBehavior.stopSearch(npc, targetCriminal.getUUID());
                }
                lastPursuitTarget.put(npc.getUUID(), targetCriminal.getUUID());
                if (cancelArrest(targetCriminal.getUUID(), currentTick)) {
                    targetCriminal.sendSystemMessage(Component.translatable("event.police.escaped"));
                }
                // Verwarnung bei 1-2 Sternen: der Polizist bleibt stehen, bis der Spieler gehorcht oder flieht
                if (warnStatus == PoliceWarningSystem.WarningStatus.NONE
                        && !PoliceWarningSystem.isWarned(targetCriminal.getUUID())) {
                    PoliceWarningSystem.issueWarning(npc, targetCriminal, currentTick);
                }
            }
            case PURSUE -> {
                PoliceRadio.send(targetCriminal, "event.radio.pursuing");
                if (searching) {
                    PoliceSearchBehavior.stopSearch(npc, targetCriminal.getUUID());
                }
                lastPursuitTarget.put(npc.getUUID(), targetCriminal.getUUID());
                if (cancelArrest(targetCriminal.getUUID(), currentTick)) {
                    targetCriminal.sendSystemMessage(Component.translatable("event.police.escaped"));
                }
                // Fahrzeugverfolgung wenn Spieler in Fahrzeug, sonst zu Fuss ueber das Verfolgungs-Goal
                if (!PoliceCarPursuit.start(npc, targetCriminal) && !npc.isDriving()) {
                    PoliceOrders.chase(npc.getUUID(), targetCriminal.getUUID());
                }
                // Warnung alle 5 Sekunden
                if (npc.tickCount % 100 == 0) {
                    de.rolandsw.schedulemc.npc.overhead.NPCOverhead.say(npc, "overhead.police.stop", de.rolandsw.schedulemc.npc.overhead.OverheadStatus.Style.WARNING);
                }
            }
            case SEARCH -> {
                if (hasTarget) {
                    // Spieler ist versteckt - NICHT ins Gebaeude folgen: Gebiet durchsuchen
                    if (cancelArrest(targetCriminal.getUUID(), currentTick)) {
                        targetCriminal.sendSystemMessage(Component.translatable("event.police.escaped"));
                    }
                    if (!searching) {
                        PoliceSearchBehavior.startSearch(npc, targetCriminal, currentTick);
                        PoliceRadio.send(targetCriminal, "event.police.searching_area");
                    }
                    lastPursuitTarget.put(npc.getUUID(), targetCriminal.getUUID());
                } else if (!searching && lastTarget != null) {
                    // Ziel verloren: Suchverhalten fuer den letzten bekannten Ort
                    ServerPlayer lostPlayer = npc.level().getServer().getPlayerList().getPlayer(lastTarget);
                    if (lostPlayer != null && huntedLevel(lastTarget) > 0) {
                        PoliceSearchBehavior.startSearch(npc, lostPlayer, currentTick);
                        PoliceRadio.send(lostPlayer, "event.police.searching_area");
                    }
                    lastPursuitTarget.remove(npc.getUUID());
                    cancelArrest(lastTarget, currentTick);
                }
            }
            case COMBAT, RETREAT -> {
                PoliceRadio.send(targetCriminal, state == PoliceStateMachine.State.RETREAT
                    ? "event.radio.officer_down" : "event.radio.engaging");
                if (searching) {
                    PoliceSearchBehavior.stopSearch(npc, targetCriminal.getUUID());
                }
                lastPursuitTarget.put(npc.getUUID(), targetCriminal.getUUID());
                if (cancelArrest(targetCriminal.getUUID(), currentTick)) {
                    targetCriminal.sendSystemMessage(Component.translatable("event.police.escaped"));
                }
                int rank = PoliceCombat.rankOf(npc, targetCriminal);
                boolean swat = npc.getPersistentData().getBoolean("Swat");
                PoliceCombatRules.Weapon weapon = PoliceCombatRules.weaponFor(fireMode, highestWantedLevel, rank, swat);
                PoliceCombatRules.Role role = PoliceCombatRules.roleFor(rank,
                    ModConfigHandler.COMMON.POLICE_FLANKING_ENABLED.get());
                if (weapon != null) {
                    PoliceCombat.equip(npc, weapon);
                }
                PoliceOrders.combat(npc.getUUID(), new PoliceOrders.Combat(
                    targetCriminal.getUUID(), weapon, role, rank, state == PoliceStateMachine.State.RETREAT));
                // Ansage alle 10 Sekunden
                if (state == PoliceStateMachine.State.COMBAT && npc.tickCount % 200 == 0) {
                    String shout = highestWantedLevel >= 5 ? "open_fire" : armed ? "drop_weapon" : "stop_attacking";
                    de.rolandsw.schedulemc.npc.overhead.NPCOverhead.say(npc, "overhead.police." + shout,
                        de.rolandsw.schedulemc.npc.overhead.OverheadStatus.Style.ALERT);
                }
            }
            case PATROL -> {
                // nichts zu tun: Patrouille und Wache laufen ueber ihre Goals
            }
        }
        });
    }

    /** Drops the running arrest unless an officer has been holding the player within the last second. */
    private static boolean cancelArrest(UUID player, long currentTick) {
        Long held = arrestHeld.get(player);
        if (held != null && currentTick - held <= ARREST_HOLD_TICKS) return false;
        arrestHeld.remove(player);
        return arrestTimers.remove(player) != null;
    }

    /**
     * Festnahme eines Spielers
     */
    private void arrestPlayer(CustomNPCEntity police, ServerPlayer player, boolean surrendered) {
        de.rolandsw.schedulemc.mission.scenario.engine.ScenarioEngine.onEvent(player, "arrested", 1, "");
        int wantedLevel = CrimeManager.getWantedLevel(player.getUUID());
        if (wantedLevel <= 0) return; // Kein Wanted-Level mehr

        // Verhindere mehrfache Festnahmen
        if (player.getPersistentData().getLong("JailReleaseTime") > 0) {
            return; // Schon im Gefängnis
        }

        // Feature 1: Stoppe Fahrzeugverfolgung falls aktiv
        PoliceCarPursuit.stop(police);
        // Feature 8: Verwarnung aufloesen
        PoliceWarningSystem.clearWarning(player.getUUID());

        // Feature 3: Strassensperren fuer diesen Spieler entfernen
        if (player.level() instanceof ServerLevel sLevel) {
            PoliceRoadblock.removeAllForPlayer(sLevel, player.getUUID());
        }

        // ═══════════════════════════════════════════════════════════
        // POLICE RAID - Scanne nach illegalen Items (raumbasiert):
        // Nur der Raum der Festnahme; bei Konterband werden weitere Räume durchsucht.
        // ═══════════════════════════════════════════════════════════
        double raidFinePaid = 0.0;
        IllegalActivityScanner.ScanResult scanResult = IllegalActivityScanner.scanRoomBased(
            player.level(),
            player.blockPosition(),
            player
        );

        if (scanResult.hasIllegalActivity()) {
            // Illegale Aktivitäten gefunden!
            if (LOGGER.isInfoEnabled()) {
                LOGGER.info("[RAID] Illegal activities detected at {}!", player.getName().getString());
                LOGGER.info("[RAID] Pflanzen: {}, Bargeld: {}, Items: {}",
                    scanResult.illegalPlantCount, scanResult.totalCashFound, scanResult.illegalItemCount);
            }

            // Wende Strafen an (Geldstrafe, Fahndungslevel-Erhöhung)
            raidFinePaid = PoliceRaidPenalty.applyPenalties(player, scanResult);

            // Upgrade zu Raid (max 4 Polizisten statt 2)
            PoliceBackupSystem.upgradeToRaid(player.getUUID());
            PoliceBackupSystem.registerPolice(player.getUUID(), police.getUUID(), true);

        } else {
            // Keine illegalen Items - normale Verfolgung (max 2 Polizisten)
            PoliceBackupSystem.registerPolice(player.getUUID(), police.getUUID(), false);
        }

        // Feature 2: FIX BountyManager claim bei Festnahme
        try {
            de.rolandsw.schedulemc.npc.crime.BountyManager bountyManager =
                de.rolandsw.schedulemc.npc.crime.BountyManager.getInstance();
            if (bountyManager != null) {
                bountyManager.settleByArrest(player.getUUID());
            }
        } catch (Exception e) {
            LOGGER.debug("BountyManager claim failed: {}", e.getMessage(), e);
        }

        // Strafe aus den Taten (CrimeRecords), nicht aus einer Sternformel
        PoliceBalance.Sentence sentence = PoliceSentencing.compute(player.getUUID(), wantedLevel);
        double fine = ArrestRules.fineAfterSurrender(Math.max(0.0, sentence.fine() - raidFinePaid), surrendered);
        int jailTimeSeconds = ArrestRules.jailAfterSurrender(sentence.jailSeconds(), surrendered);
        if (surrendered) {
            player.sendSystemMessage(Component.translatable("event.police.surrender_discount"));
        }
        var evidenceMgr = de.rolandsw.schedulemc.npc.crime.evidence.EvidenceManager.getInstance();
        if (evidenceMgr != null) {
            evidenceMgr.clearEvidence(player.getUUID());
        }

        double paidFine = PoliceCash.payFine(player.getUUID(), fine);
        player.sendSystemMessage(Component.translatable("event.police.arrested"));
        // Konfiszierung: Waffen, Munition und illegale Drogen wandern in die Asservatenkammer
        int confiscated = PoliceConfiscation.confiscateWeapons(player) + PoliceConfiscation.confiscateDrugs(player);
        if (confiscated > 0) {
            player.sendSystemMessage(Component.translatable("event.police.confiscated"));
        }
        PoliceSurrender.cancel(player.getUUID());
        if (paidFine > 0) {
            player.sendSystemMessage(Component.translatable("event.police.fine",
                de.rolandsw.schedulemc.util.MoneyText.number(paidFine, 2)));
            de.rolandsw.schedulemc.economy.StateAccount.deposit((int) Math.round(paidFine), "Police fine");
        }
        if (paidFine + 0.005 < fine) {
            player.sendSystemMessage(Component.translatable("event.police.cash_confiscated"));
            player.sendSystemMessage(Component.translatable("event.police.double_jail_time"));
        }
        de.rolandsw.schedulemc.economy.network.EconomyNetworkHandler.INSTANCE.send(
            net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
            new de.rolandsw.schedulemc.economy.network.SyncATMDataPacket(
                de.rolandsw.schedulemc.economy.EconomyManager.getBalance(player.getUUID()),
                de.rolandsw.schedulemc.economy.WalletManager.getBalance(player.getUUID()), true, ""));

        // Nutze PrisonManager für Inhaftierung
        de.rolandsw.schedulemc.npc.crime.prison.PrisonManager prisonManager =
            de.rolandsw.schedulemc.npc.crime.prison.PrisonManager.getInstance();

        // Versuche Spieler ins Gefängnis zu bringen
        boolean imprisoned = prisonManager.imprisonPlayer(player, wantedLevel, jailTimeSeconds, sentence.bail());

        if (!imprisoned) {
            // Fallback: Alte Logik wenn kein Gefängnis verfügbar
            // Ohne Gefaengnis und Bett an Ort und Stelle festhalten (0/0/0 waere im Untergrund)
            BlockPos jailPos = player.getRespawnPosition() != null ?
                player.getRespawnPosition() : player.blockPosition();

            player.stopRiding(); // sonst bleibt er im Fahrzeug sitzen
            player.teleportTo(jailPos.getX(), jailPos.getY(), jailPos.getZ());

            long releaseTime = player.level().getGameTime() + (jailTimeSeconds * 20L);
            player.getPersistentData().putLong("JailReleaseTime", releaseTime);
            player.getPersistentData().putInt("JailX", jailPos.getX());
            player.getPersistentData().putInt("JailY", jailPos.getY());
            player.getPersistentData().putInt("JailZ", jailPos.getZ());

            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, jailTimeSeconds * 20, 2));
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, jailTimeSeconds * 20, 250));

            CrimeManager.clearWantedLevel(player.getUUID());

            player.sendSystemMessage(Component.translatable("event.police.jail_time", jailTimeSeconds));
            player.sendSystemMessage(Component.translatable("event.police.wanted_level_reset"));
        }

        // Reset Arrest-Timer
        arrestTimers.remove(player.getUUID());

        // Cleanup Backup-System
        PoliceBackupSystem.cleanup(player.getUUID());

        // Marktwirkung neu berechnen (hoechste Stufe aller online Spieler)
        PoliceRaidPenalty.updateGlobalWantedLevel(player.getServer());

        LOGGER.info("[POLICE] {} arrested {} - Jail time: {}s",
            police.getNpcName(), player.getName().getString(), jailTimeSeconds);
    }

    /**
     * Gefängnis-System: Hält Spieler im Gefängnis
     */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EventHelper.handlePlayerTickEnd(event, p -> {
            if (!(p instanceof ServerPlayer)) return;
            ServerPlayer player = (ServerPlayer) p;

            long releaseTime = player.getPersistentData().getLong("JailReleaseTime");

        // Only the fallback without a prison sets JailX; inmates of a cell are looked after by PrisonManager
        if (releaseTime > 0 && player.getPersistentData().contains("JailX")) {
            long currentTime = player.level().getGameTime();

            if (currentTime >= releaseTime) {
                // ═══════════════════════════════════════════
                // FREILASSUNG
                // ═══════════════════════════════════════════
                player.getPersistentData().remove("JailReleaseTime");
                player.getPersistentData().remove("JailX");
                player.getPersistentData().remove("JailY");
                player.getPersistentData().remove("JailZ");

                player.sendSystemMessage(Component.translatable("event.police.freed"));
                player.sendSystemMessage(Component.translatable("event.police.obey_law"));

                // Entferne Effekte
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                player.removeEffect(MobEffects.JUMP);

                LOGGER.info("[JAIL] Player {} released", player.getName().getString());
            } else {
                // ═══════════════════════════════════════════
                // NOCH IM GEFÄNGNIS
                // ═══════════════════════════════════════════
                // Verhindere Flucht - teleportiere zurück
                int jailX = player.getPersistentData().getInt("JailX");
                int jailY = player.getPersistentData().getInt("JailY");
                int jailZ = player.getPersistentData().getInt("JailZ");

                if (player.distanceToSqr(jailX, jailY, jailZ) > 100) {
                    player.stopRiding(); // sonst bleibt er im Fahrzeug sitzen
                    player.teleportTo(jailX, jailY, jailZ);
                    player.sendSystemMessage(Component.translatable("event.police.escape_prevented"));
                }

                // Zeit anzeigen alle 10 Sekunden
                if (currentTime % 200 == 0) {
                    long remainingTicks = releaseTime - currentTime;
                    long remainingSeconds = remainingTicks / 20;

                    player.sendSystemMessage(Component.translatable("event.police.time_remaining", remainingSeconds));
                }
            }
        }

        // ═══════════════════════════════════════════
        // ESCAPE SYSTEM (Verstecken vor Polizei)
        // ═══════════════════════════════════════════
        if (player.tickCount % 20 == 0) {
            // Eine laufende Verwarnung endet auch dann, wenn gerade kein Beamter hinsieht
            if (PoliceWarningSystem.isWarned(player.getUUID())) {
                PoliceWarningSystem.checkWarningStatus(player, player.level().getGameTime());
            }
            // Verjaehrung: an jedem neuen Spieltag ohne neue Tat sinkt die Fahndung
            CrimeManager.decayWantedLevel(player.getUUID(), player.level().getDayTime() / 24000L);
        }

        int wantedLevel = huntedLevel(player.getUUID());
        if (wantedLevel <= 0 && player.tickCount % 20 == 0) {
            WantedVehicle.forget(player);
        }
        if (wantedLevel > 0) {
            long currentTick = player.level().getGameTime();

            CrimeManager.setSearchTuning(new SearchModel.Tuning(
                    ModConfigHandler.COMMON.POLICE_SEARCH_OUT_OF_SIGHT_FACTOR.get(),
                    ModConfigHandler.COMMON.POLICE_SEARCH_MAX_RADIUS_FACTOR.get(),
                    ModConfigHandler.COMMON.POLICE_SEARCH_MAX_DURATION_FACTOR.get(),
                    ModConfigHandler.COMMON.POLICE_SEARCH_RADIUS.get()));

            // Finde nächste Polizei (OPTIMIERT: Cache statt getEntitiesOfClass World-Scan)
            int backupSearchRadius = ModConfigHandler.COMMON.POLICE_BACKUP_SEARCH_RADIUS.get();
            List<CustomNPCEntity> nearbyPolice = new ArrayList<>();
            getPoliceInRadius(player.position(), backupSearchRadius, nearbyPolice);

            // OPTIMIERT: Kombinierte Schleife für minDistance + hiddenFromAll Check
            // Vorher: 2 separate Iterationen, jetzt: 1 einzige
            double minDistance = Double.MAX_VALUE;
            boolean hiddenFromAll = !nearbyPolice.isEmpty();
            for (CustomNPCEntity police : nearbyPolice) {
                double distSq = player.distanceToSqr(police);
                if (distSq < minDistance) {
                    minDistance = distSq;
                }
                if (hiddenFromAll && !PoliceSearchBehavior.isPlayerHidden(player, police)) {
                    hiddenFromAll = false;
                }
            }
            // Escape-Logic
            boolean canHide = false;

            if (nearbyPolice.isEmpty()) {
                // Keine Polizei in der Nähe – Spieler kann sich verstecken
                canHide = true;
            } else {
                // Konvertiere squared distance zurück für Vergleich
                minDistance = Math.sqrt(minDistance);
                if (hiddenFromAll) {
                    canHide = true;
                }
            }

            // Ab 4 Sternen sucht ein Hubschrauber aus der Luft mit
            if (wantedLevel >= 4) {
                de.rolandsw.schedulemc.npc.entity.PoliceHelicopterEntity.dispatch(player);
            }
            if (de.rolandsw.schedulemc.npc.entity.PoliceHelicopterEntity.watches(player)) {
                canHide = false;
            }

            if (!canHide) {
                // Polizei sieht den Spieler: Position merken (Mittelpunkt des Suchkreises)
                if (!nearbyPolice.isEmpty()) {
                    WantedVehicle.seen(player);
                }
                CrimeManager.setLastKnownPosition(player.getUUID(), player.getX(), player.getZ());
            }

            if (canHide) {
                // Spieler ist außer Sicht → Suche läuft (Sterne blinken)
                if (!CrimeManager.isHiding(player.getUUID())) {
                    CrimeManager.startEscapeTimer(player.getUUID(), currentTick);
                    if (CrimeManager.getLastKnownPosition(player.getUUID()) == null) {
                        CrimeManager.setLastKnownPosition(player.getUUID(), player.getX(), player.getZ());
                    }
                    player.sendSystemMessage(Component.translatable("event.police.hiding"));
                }

                // GTA-Entkommen: genug Zeit außer Sicht UND außerhalb des Suchradius (oder Suche aufgegeben)
                double[] known = CrimeManager.getLastKnownPosition(player.getUUID());
                double distToKnown = known == null ? 0.0
                        : Math.hypot(player.getX() - known[0], player.getZ() - known[1]);
                if (CrimeManager.checkEscapeSuccess(player.getUUID(), currentTick, distToKnown)) {
                    player.sendSystemMessage(Component.translatable("event.police.escaped_star"));
                }
            } else {
                // Spieler kann sich nicht verstecken → Stop Escape-Timer
                if (CrimeManager.isHiding(player.getUUID())) {
                    CrimeManager.stopEscapeTimer(player.getUUID());

                    boolean isIndoors = PoliceSearchBehavior.isPlayerHidingIndoors(player);
                    if (isIndoors) {
                        // Im Gebäude aber am Fenster sichtbar
                        player.sendSystemMessage(Component.translatable("event.police.discovered_window"));
                    } else if (minDistance <= CrimeManager.ESCAPE_DISTANCE) {
                        // Draußen und Polizei zu nah
                        player.sendSystemMessage(Component.translatable("event.police.too_close"));
                    } else {
                        // Draußen und sichtbar
                        player.sendSystemMessage(Component.translatable("event.police.spotted"));
                    }
                }
            }

            // Sync zu Client (HUD + Karte) - NUR wenn sich etwas geändert hat!
            long escapeTime = CrimeManager.getEscapeTimeRemaining(player.getUUID(), currentTick);
            boolean searching = CrimeManager.isHiding(player.getUUID());
            double[] center = CrimeManager.getLastKnownPosition(player.getUUID());
            int searchX = 0;
            int searchZ = 0;
            int searchRadius = 0;
            if (searching && center != null) {
                searchX = (int) center[0];
                searchZ = (int) center[1];
                searchRadius = (int) Math.round(SearchModel.radius(wantedLevel,
                        CrimeManager.secondsOutOfSight(player.getUUID(), currentTick), CrimeManager.getSearchTuning()));
            }
            int lastSyncedLevel = lastSyncedWantedLevel.getOrDefault(player.getUUID(), -1);
            long lastSyncedTime = lastSyncedEscapeTime.getOrDefault(player.getUUID(), -1L);
            long searchKey = searching ? (((long) searchRadius << 40) ^ ((long) searchX << 20) ^ (searchZ & 0xFFFFFL)) | 1L : 0L;
            long lastSearchKey = lastSyncedSearch.getOrDefault(player.getUUID(), -1L);
            long surrenderLeft = PoliceSurrender.remainingTicks(player.getUUID(), currentTick);
            if (surrenderLeft > 0) searchKey ^= (1L << 62); // Kapitulation beginnt/endet: neu senden

            if (wantedLevel != lastSyncedLevel || escapeTime != lastSyncedTime || searchKey != lastSearchKey) {
                NPCNetworkHandler.sendToPlayer(new WantedLevelSyncPacket(wantedLevel, escapeTime,
                        searching, searchX, searchZ, searchRadius,
                        (int) Math.round(SearchModel.outOfSightSeconds(wantedLevel, CrimeManager.getSearchTuning()) * 20.0),
                        (int) surrenderLeft), player);
                lastSyncedWantedLevel.put(player.getUUID(), wantedLevel);
                lastSyncedEscapeTime.put(player.getUUID(), escapeTime);
                lastSyncedSearch.put(player.getUUID(), searchKey);
            }
        } else {
            // Kein Wanted-Level → cleanup und sync 0 zum Client (nur einmal)
            if (lastSyncedWantedLevel.getOrDefault(player.getUUID(), -1) != 0) {
                arrestTimers.remove(player.getUUID());
                announcedArrestSecond.remove(player.getUUID());
                PoliceWarningSystem.clearWarning(player.getUUID());
                NPCNetworkHandler.sendToPlayer(new WantedLevelSyncPacket(0, 0, false, 0, 0, 0, 0, 0), player);
                lastSyncedWantedLevel.put(player.getUUID(), 0);
                lastSyncedEscapeTime.put(player.getUUID(), 0L);
                lastSyncedSearch.put(player.getUUID(), 0L);
            }
        }
        });
    }

    /**
     * Bereinigt alle Caches für einen Spieler (aufrufen bei Logout).
     * Verhindert Memory Leaks bei langen Server-Laufzeiten.
     *
     * @param playerUUID UUID des Spielers der den Server verlässt
     */
    public static void cleanupPlayer(UUID playerUUID) {
        // playerCache wird nicht manuell bereinigt - der atomare Swap alle 5 Ticks
        // entfernt abgemeldete Spieler automatisch beim nächsten Rebuild
        arrestTimers.remove(playerUUID);
        announcedArrestSecond.remove(playerUUID);
        PoliceWarningSystem.clearWarning(playerUUID);
        lastSyncedWantedLevel.remove(playerUUID);
        lastSyncedEscapeTime.remove(playerUUID);
        lastSyncedSearch.remove(playerUUID);
        PoliceCombat.cleanupPlayer(playerUUID);
        // lastPursuitTarget verwendet NPC-UUIDs als Key, nicht Spieler-UUIDs
        // Daher hier kein Cleanup nötig
        LOGGER.debug("[POLICE] Cleaned up caches for player {}", playerUUID);
    }

    /**
     * Bereinigt alle Caches für einen NPC (aufrufen bei NPC-Entfernung).
     *
     * @param npcUUID UUID des NPCs der entfernt wird
     */
    public static void cleanupNPC(UUID npcUUID) {
        lastPursuitTarget.remove(npcUUID);
        PoliceOrders.clear(npcUUID);
        PoliceDebug.forget(npcUUID);
        PoliceCombat.cleanupNpc(npcUUID);
        LOGGER.debug("[POLICE] Cleaned up pursuit target for NPC {}", npcUUID);
    }
}
