package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.crime.SearchGrid;
import de.rolandsw.schedulemc.npc.crime.SearchModel;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Polizei-Such- und Versteck-System
 * SICHERHEIT: Thread-safe Collections für parallele Event-Handler Zugriffe
 *
 * Features:
 * - Indoor-Versteck-Erkennung (Spieler kann sich in Gebäuden verstecken)
 * - Sichtlinien-Checks für Fenster und durchsichtige Türen
 * - Polizei sucht in der Gegend, wo Spieler zuletzt gesehen wurde
 */
public class PoliceSearchBehavior {

    private static final Logger LOGGER = LogUtils.getLogger();

    // SICHERHEIT: ConcurrentHashMap für Thread-Safety (EventBus + ServerTick)
    // UUID -> Last Known Position
    private static final Map<UUID, BlockPos> lastKnownPositions = new ConcurrentHashMap<>();

    // UUID -> Movement Direction (Vec3 als String gespeichert: "x,y,z")

    // UUID -> Search Start Time (in Ticks)
    private static final Map<UUID, Long> searchTimers = new ConcurrentHashMap<>();

    // NPC UUID -> Target Player UUID
    private static final Map<UUID, UUID> activeSearches = new ConcurrentHashMap<>();

    // NPC UUID -> Last Search Target Update Time
    private static final Map<UUID, Long> lastTargetUpdate = new ConcurrentHashMap<>();

    // ═══════════════════════════════════════════════════════════════════════════
    // PERFORMANCE: Positions-basierter Cache für Block-Scanning Ergebnisse
    // Vermeidet 100+ Block-Lookups pro Tick wenn Spieler sich nicht bewegt hat
    // ═══════════════════════════════════════════════════════════════════════════
    private static final Map<UUID, CachedIndoorResult> indoorCache = new ConcurrentHashMap<>();
    private static final Map<UUID, CachedWindowResult> windowCache = new ConcurrentHashMap<>();

    private static class CachedIndoorResult {
        final BlockPos position;
        final boolean isIndoors;
        CachedIndoorResult(BlockPos position, boolean isIndoors) {
            this.position = position;
            this.isIndoors = isIndoors;
        }
    }

    private static class CachedWindowResult {
        final BlockPos position;
        final boolean nearWindow;
        CachedWindowResult(BlockPos position, boolean nearWindow) {
            this.position = position;
            this.nearWindow = nearWindow;
        }
    }

    /**
     * Prüft, ob ein Spieler sich erfolgreich vor der Polizei versteckt
     *
     * @param player Der Spieler
     * @param police Die Polizei-NPC
     * @return true, wenn der Spieler versteckt ist und nicht gesehen werden kann
     */
    public static boolean isPlayerHidden(ServerPlayer player, CustomNPCEntity police) {
        // a new plate and new paint: the police only recognise the driver up close
        if (WantedVehicle.unrecognised(player, police.distanceTo(player))) {
            return true;
        }

        if (!ModConfigHandler.COMMON.POLICE_INDOOR_HIDING_ENABLED.get()) {
            return false; // Feature deaktiviert
        }

        // Prüfe ob Spieler in einem Gebäude ist
        if (!isPlayerIndoors(player)) {  // NOPMD
            return false; // Spieler ist draußen
        }

        // Prüfe Sichtlinie (Line of Sight)
        return !hasLineOfSight(police, player);
    }

    /**
     * Prüft ob Spieler sich in einem Gebäude versteckt (für Escape-Timer)
     * Gibt true zurück wenn Spieler indoor ist UND nicht am Fenster steht
     */
    public static boolean isPlayerHidingIndoors(ServerPlayer player) {
        if (!ModConfigHandler.COMMON.POLICE_INDOOR_HIDING_ENABLED.get()) {
            return false;
        }

        // Prüfe ob Spieler in einem Gebäude ist
        if (!isPlayerIndoors(player)) {  // NOPMD
            return false;
        }

        // Prüfe ob Spieler am Fenster steht
        return !isPlayerNearWindow(player);
    }

    /**
     * Prüft ob Spieler nah an einem Fenster/transparenten Block steht.
     * PERFORMANCE: Ergebnis wird pro BlockPos gecacht - nur bei Positionsänderung neu berechnet.
     * Reduziert Block-Lookups von 100/Tick auf 100/Positionsänderung.
     */
    private static boolean isPlayerNearWindow(ServerPlayer player) {
        BlockPos playerPos = player.blockPosition();
        UUID playerUUID = player.getUUID();

        // Cache-Check: Nur neu berechnen wenn Spieler sich bewegt hat
        CachedWindowResult cached = windowCache.get(playerUUID);
        if (cached != null && cached.position.equals(playerPos)) {
            return cached.nearWindow;
        }

        boolean result = computeNearWindow(player.level(), playerPos);
        windowCache.put(playerUUID, new CachedWindowResult(playerPos, result));
        return result;
    }

    /**
     * Berechnet ob Fenster in der Nähe sind. Optimiert: Early-Return bei erstem Fund.
     */
    private static boolean computeNearWindow(Level level, BlockPos playerPos) {
        // Prüfe Blöcke im 2-Block-Radius um den Spieler
        for (int x = -2; x <= 2; x++) {
            for (int y = -1; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    BlockPos checkPos = playerPos.offset(x, y, z);
                    BlockState state = level.getBlockState(checkPos);
                    Block block = state.getBlock();

                    if (isTransparentBlock(block)) {
                        return true; // Fenster in der Nähe
                    }
                }
            }
        }
        return false;
    }

    /**
     * Prüft, ob ein Spieler sich in einem Gebäude befindet.
     * PERFORMANCE: Ergebnis wird pro BlockPos gecacht - nur bei Positionsänderung neu berechnet.
     * Reduziert Block-Lookups von 14/Tick auf 14/Positionsänderung.
     */
    private static boolean isPlayerIndoors(ServerPlayer player) {
        BlockPos playerPos = player.blockPosition();
        UUID playerUUID = player.getUUID();

        // Cache-Check: Nur neu berechnen wenn Spieler sich bewegt hat
        CachedIndoorResult cached = indoorCache.get(playerUUID);
        if (cached != null && cached.position.equals(playerPos)) {
            return cached.isIndoors;
        }

        boolean result = computeIndoors(player.level(), playerPos);
        indoorCache.put(playerUUID, new CachedIndoorResult(playerPos, result));
        return result;
    }

    /**
     * Berechnet ob Spieler indoor ist (Dach + mindestens 2 Wände).
     */
    private static boolean computeIndoors(Level level, BlockPos playerPos) {
        // Prüfe ob über dem Spieler ein Dach ist (innerhalb von 10 Blöcken)
        boolean hasRoof = false;
        for (int y = 1; y <= 10; y++) {
            BlockPos checkPos = playerPos.above(y);
            BlockState state = level.getBlockState(checkPos);

            if (!state.isAir() && state.isRedstoneConductor(level, checkPos)) {
                hasRoof = true;
                break;
            }
        }

        if (!hasRoof) {
            return false; // Kein Dach gefunden
        }

        // Prüfe ob Spieler von Wänden umgeben ist (mindestens 2 Seiten)
        int wallCount = 0;
        BlockPos[] checkPositions = {
            playerPos.north(),
            playerPos.south(),
            playerPos.east(),
            playerPos.west()
        };

        for (BlockPos wallPos : checkPositions) {
            BlockState state = level.getBlockState(wallPos);
            if (!state.isAir() && state.isRedstoneConductor(level, wallPos)) {
                wallCount = Math.min(wallCount + 1, 2);
                if (wallCount >= 2) return true; // Early-exit: Genug Wände gefunden
            }
        }

        return false;
    }

    /**
     * Prüft, ob die Polizei direkte Sichtlinie zum Spieler hat
     * Berücksichtigt Fenster (Glas) und durchsichtige Türen
     */
    private static boolean hasLineOfSight(CustomNPCEntity police, ServerPlayer player) {
        Vec3 policeEye = police.getEyePosition(1.0f);
        Vec3 playerEye = player.getEyePosition(1.0f);

        // Raycast von Polizei zu Spieler
        ClipContext context = new ClipContext(
            policeEye,
            playerEye,
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,
            police
        );

        BlockHitResult hitResult = police.level().clip(context);

        // Wenn kein Block getroffen wurde, freie Sichtlinie
        if (hitResult.getType() == HitResult.Type.MISS) {
            return true;
        }

        // Prüfe ob der getroffene Block transparent ist (Glas, Türen, etc.)
        BlockPos hitPos = hitResult.getBlockPos();
        BlockState hitState = police.level().getBlockState(hitPos);
        Block hitBlock = hitState.getBlock();

        // Fenster und durchsichtige Blöcke erlauben Sicht
        if (isTransparentBlock(hitBlock)) {
            // Prüfe ob Spieler direkt am Fenster/Tür steht (innerhalb 2 Blöcke)
            double distanceToWindow = player.position().distanceTo(
                new Vec3(hitPos.getX() + 0.5, hitPos.getY() + 0.5, hitPos.getZ() + 0.5)
            );

            return distanceToWindow <= 2.0; // Nur sichtbar wenn nah am Fenster
        }

        // Fester Block blockiert Sicht
        return false;
    }

    /**
     * Prüft, ob ein Block transparent ist (Fenster, Glas-Türen, etc.)
     */
    private static boolean isTransparentBlock(Block block) {
        // Prüfe bekannte transparente Block-Typen
        if (block instanceof GlassBlock ||
            block instanceof StainedGlassBlock ||
            block instanceof TintedGlassBlock ||
            block instanceof IronBarsBlock) {
            return true;
        }

        // Prüfe ob Block-Name "glass" or "pane" enthält (für Glasscheiben)
        String blockName = block.getDescriptionId().toLowerCase();
        if (blockName.contains("glass") || blockName.contains("pane")) {
            return true;
        }

        // Prüfe Türen
        return block instanceof DoorBlock && isTransparentDoor(block) || false;
    }

    /**
     * Prüft, ob eine Tür durchsichtig ist (Glas-Türen)
     */
    private static boolean isTransparentDoor(Block block) {
        // In Vanilla Minecraft gibt es keine Glas-Türen, aber Mods könnten welche haben
        // Prüfe ob der Block-Name "glass" enthält
        String blockName = block.getDescriptionId().toLowerCase();
        return blockName.contains("glass") || blockName.contains("window");
    }

    /**
     * Startet Suchverhalten für eine Polizei-NPC
     * Polizei sucht in der Gegend, wo der Spieler zuletzt gesehen wurde
     */
    public static void startSearch(CustomNPCEntity police, ServerPlayer player, long currentTick) {
        UUID playerUUID = player.getUUID();
        UUID policeUUID = police.getUUID();

        // Speichere letzte bekannte Position
        lastKnownPositions.put(playerUUID, player.blockPosition());
        // Counts from the last sighting, so a restart does not give the police a fresh search
        searchTimers.put(playerUUID, currentTick - (long) (CrimeManager.secondsOutOfSight(playerUUID, currentTick) * 20));
        activeSearches.put(policeUUID, playerUUID);

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[POLICE] {} starts search for player {} at {}",
                police.getNpcName(), player.getName().getString(), player.blockPosition());
        }
    }

    /**
     * Stoppt Suchverhalten
     */
    public static void stopSearch(CustomNPCEntity police, UUID playerUUID) {
        searchTimers.remove(playerUUID);
        activeSearches.remove(police.getUUID());
        lastTargetUpdate.remove(police.getUUID());
        // lastKnownPositions bleibt für spätere Referenz
    }

    /**
     * Prüft, ob eine Polizei gerade sucht
     */
    public static boolean isSearching(CustomNPCEntity police) {
        return activeSearches.containsKey(police.getUUID());
    }

    /**
     * Gibt das Such-Ziel einer Polizei zurück
     */
    public static UUID getSearchTarget(CustomNPCEntity police) {
        return activeSearches.get(police.getUUID());
    }

    /**
     * Prüft, ob die Suchzeit abgelaufen ist
     * SICHERHEIT: Single get() statt containsKey/get für TOCTOU-Vermeidung
     */
    public static boolean isSearchExpired(UUID playerUUID, long currentTick) {
        Long startTick = searchTimers.get(playerUUID);
        if (startTick == null) {
            return true;
        }

        long elapsed = currentTick - startTick;
        // Einheiten suchen so lange wie das Suchmodell die Suche für diese Stufe erlaubt
        long maxDuration = (long) (SearchModel.maxSearchSeconds(CrimeManager.getWantedLevel(playerUUID),
                CrimeManager.getSearchTuning()) * 20L);

        return elapsed >= maxDuration;
    }

    /**
     * Gibt letzte bekannte Position eines Spielers zurück
     */
    public static BlockPos getLastKnownPosition(UUID playerUUID) {
        return lastKnownPositions.get(playerUUID);
    }

    /** Hoehe, auf der nach einer Stelle zum Stehen gesucht wird. */
    private static final int GROUND_SEARCH = 8;

    /**
     * Die Sichtung kann in der Luft liegen (Sprung, Sturz, Flug) oder ein Suchsektor in einem Huegel: das Ziel
     * ist dann die naechste Stelle zum Stehen ueber oder unter der Sichtung, sonst die Oberflaeche.
     */
    private static BlockPos onGround(Level level, BlockPos target) {
        if (!level.hasChunkAt(target)) {
            return target;
        }
        for (int offset = 0; offset <= GROUND_SEARCH; offset++) {
            if (canStand(level, target.below(offset))) {
                return target.below(offset);
            }
            if (canStand(level, target.above(offset))) {
                return target.above(offset);
            }
        }
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target);
    }

    private static boolean canStand(Level level, BlockPos pos) {
        return !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()
            && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
            && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    /**
     * Bewegt Polizei zur letzten bekannten Position des Spielers
     * Setzt nur alle 10 Sekunden ein neues Ziel, damit die Polizei aktiv patrouilliert
     * SICHERHEIT: Single get() statt containsKey/get für TOCTOU-Vermeidung
     */
    public static void searchArea(CustomNPCEntity police, UUID playerUUID, long currentTick) {
        BlockPos lastPos = getLastKnownPosition(playerUUID);
        double[] seen = CrimeManager.getLastKnownPosition(playerUUID);
        if (lastPos != null && seen != null) {
            lastPos = BlockPos.containing(seen[0], lastPos.getY(), seen[1]);
        }
        if (lastPos == null) {
            LOGGER.error("[POLICE] ERROR: No last position for player {}", playerUUID);
            return;
        }

        UUID policeUUID = police.getUUID();

        // SICHERHEIT: Single get() für atomaren Zugriff
        Long lastUpdate = lastTargetUpdate.get(policeUUID);

        // Prüfe ob wir ein neues Ziel setzen müssen
        boolean needsNewTarget = false;

        if (lastUpdate == null) {
            needsNewTarget = true; // Erstes Mal
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[POLICE] {} sets first search target", police.getNpcName());
            }
        } else {
            long timeSinceUpdate = currentTick - lastUpdate;
            long updateInterval = ModConfigHandler.COMMON.POLICE_SEARCH_TARGET_UPDATE_SECONDS.get() * 20L;

            // Neues Ziel nach konfigurierbarem Intervall ODER wenn Polizei angekommen ist
            if (timeSinceUpdate >= updateInterval) {
                needsNewTarget = true;
                if (LOGGER.isDebugEnabled()) {
                    LOGGER.debug("[POLICE] {} update interval reached ({}s)", police.getNpcName(), timeSinceUpdate / 20);
                }
            } else if (police.getNavigation().isDone()) {
                needsNewTarget = true;
                if (LOGGER.isDebugEnabled()) {
                    LOGGER.debug("[POLICE] {} has reached target, setting new target", police.getNpcName());
                }
            }
        }

        if (needsNewTarget) {
            // Aktueller Suchradius aus dem Suchmodell (wächst mit der Zeit seit der Sichtung);
            // ohne aktiven Suchkreis gilt der Startradius.
            double radius = CrimeManager.getSearchTuning().startRadius();
            int level = CrimeManager.getWantedLevel(playerUUID);
            if (level > 0 && CrimeManager.isHiding(playerUUID)) {
                radius = SearchModel.radius(level, CrimeManager.secondsOutOfSight(playerUUID, currentTick),
                        CrimeManager.getSearchTuning());
            }

            // Raster-Suche: jede Einheit bekommt einen eigenen Sektor
            List<UUID> searchers = new ArrayList<>();
            for (Map.Entry<UUID, UUID> e : activeSearches.entrySet()) {
                if (playerUUID.equals(e.getValue())) searchers.add(e.getKey());
            }
            Collections.sort(searchers);
            int slot = Math.max(0, searchers.indexOf(policeUUID));
            double[] off = SearchGrid.offset(slot, Math.max(1, searchers.size()), radius,
                    police.getRandom().nextDouble(), police.getRandom().nextDouble());
            BlockPos searchTarget = onGround(police.level(), new BlockPos(
                    lastPos.getX() + (int) off[0], lastPos.getY(), lastPos.getZ() + (int) off[1]));

            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[POLICE] {} searches sector {}/{} at {} (radius {})",
                    police.getNpcName(), slot, searchers.size(), searchTarget, radius);
            }

            // Stoppe aktuelle Navigation
            police.getNavigation().stop();

            // Navigiere zur Suchposition mit höherer Geschwindigkeit
            boolean navigationStarted = police.getNavigation().moveTo(searchTarget.getX(), searchTarget.getY(), searchTarget.getZ(), 1.2);

            if (navigationStarted) {
                if (LOGGER.isDebugEnabled()) {
                    LOGGER.debug("[POLICE] {} navigation started to {}", police.getNpcName(), searchTarget);
                }
            } else {
                // kommt vor, etwa waehrend der Beamte faellt; das naechste Ziel folgt kurz darauf
                LOGGER.debug("[POLICE] {} could not navigate to {}", police.getNpcName(), searchTarget);
            }

            // Speichere Update-Zeit
            lastTargetUpdate.put(policeUUID, currentTick);
        } else {
            // Kein neues Ziel - prüfe ob Navigation noch läuft
            if (police.getNavigation().isDone()) {
                LOGGER.warn("[POLICE] WARNING: {} navigation complete but no new target was set!", police.getNpcName());
            }
        }
    }

    /**
     * Cleanup-Methode für entfernte Spieler
     * Entfernt alle Such-Einträge für diesen Spieler
     */
    public static void cleanup(UUID playerUUID) {
        if (playerUUID == null) {
            return;
        }

        lastKnownPositions.remove(playerUUID);
        searchTimers.remove(playerUUID);
        indoorCache.remove(playerUUID);
        windowCache.remove(playerUUID);

        // Entferne alle NPCs, die diesen Spieler suchen
        activeSearches.entrySet().removeIf(entry -> playerUUID.equals(entry.getValue()));

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[POLICE] Cleaned up search data for player {}", playerUUID);
        }
    }

    /**
     * Cleanup-Methode für entfernte NPCs
     * Entfernt alle Such-Einträge für diese NPC
     */
    public static void cleanupNPC(UUID npcUUID) {
        if (npcUUID == null) {
            return;
        }

        activeSearches.remove(npcUUID);
        lastTargetUpdate.remove(npcUUID);

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[POLICE] Cleaned up search data for NPC {}", npcUUID);
        }
    }

    /**
     * Timeout-based Cleanup - Entfernt alte Such-Einträge
     * Sollte periodisch aufgerufen werden (z.B. alle 5 Minuten)
     */
    public static void cleanupExpiredSearches(long currentTick) {
        int removed = 0;

        // Entferne abgelaufene Search Timer
        // Sammle zuerst alle abgelaufenen UUIDs, um Modifikation während der Iteration zu vermeiden
        List<UUID> expiredPlayers = new ArrayList<>();
        for (UUID playerUUID : searchTimers.keySet()) {
            if (isSearchExpired(playerUUID, currentTick)) {
                expiredPlayers.add(playerUUID);
            }
        }
        for (UUID playerUUID : expiredPlayers) {
            // Entferne alle Daten für diesen Spieler
            lastKnownPositions.remove(playerUUID);
            searchTimers.remove(playerUUID);

            // Entferne alle NPCs, die diesen Spieler suchen
            activeSearches.entrySet().removeIf(entry -> playerUUID.equals(entry.getValue()));

            removed++;
        }

        if (removed > 0 && LOGGER.isDebugEnabled()) {
            LOGGER.debug("[POLICE] Cleaned up {} expired search entries", removed);
        }
    }
}
