package de.rolandsw.schedulemc.npc.events;

import com.mojang.logging.LogUtils;
import javax.annotation.Nullable;
import org.slf4j.Logger;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Verwaltet Polizei-Verstärkungen
 *
 * Limits:
 * - Max. 2 Polizisten bei normaler Verfolgung
 * - Max. 4 Polizisten wenn illegale Items gefunden wurden
 * SICHERHEIT: Thread-safe Maps für concurrent access
 */
public class PoliceBackupSystem {

    private static final Logger LOGGER = LogUtils.getLogger();

    // SICHERHEIT: ConcurrentHashMap für Thread-safe Zugriff
    // Player UUID -> Set of Police UUIDs currently pursuing
    private static final Map<UUID, Set<UUID>> activePolice = new ConcurrentHashMap<>();

    // Player UUID -> Is Raid (true = 4 max, false = 2 max)
    private static final Map<UUID, Boolean> isRaidPursuit = new ConcurrentHashMap<>();

    /**
     * Registriert eine Polizei als aktiv verfolgend
     */
    public static void registerPolice(UUID playerUUID, UUID policeUUID, boolean isRaid) {
        // SICHERHEIT: ConcurrentHashMap.newKeySet() für Thread-safe Set
        activePolice.computeIfAbsent(playerUUID, k -> ConcurrentHashMap.newKeySet()).add(policeUUID);
        isRaidPursuit.put(playerUUID, isRaid);

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[BACKUP] Police {} pursues player {} (Raid: {}, Total: {})",
                policeUUID, playerUUID, isRaid, activePolice.get(playerUUID).size());
        }
    }

    /**
     * Entfernt eine Polizei von der Verfolgung
     */
    public static void unregisterPolice(UUID playerUUID, UUID policeUUID) {
        Set<UUID> police = activePolice.get(playerUUID);
        if (police != null) {
            police.remove(policeUUID);
            if (police.isEmpty()) {
                activePolice.remove(playerUUID);
                isRaidPursuit.remove(playerUUID);
            }
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[BACKUP] Police {} stops pursuit of player {}", policeUUID, playerUUID);
            }
        }
    }

    /**
     * Gibt die Anzahl der aktiven Polizisten für einen Spieler zurück
     */
    public static int getActivePoliceCount(UUID playerUUID) {
        Set<UUID> police = activePolice.get(playerUUID);
        return police != null ? police.size() : 0;
    }

    /** Alle Polizisten, die diesem Spieler zugewiesen sind (Kopie). */
    public static Set<UUID> assignedUnits(UUID playerUUID) {
        Set<UUID> police = activePolice.get(playerUUID);
        return police == null ? Set.of() : Set.copyOf(police);
    }

    /**
     * Prüft ob eine Polizei bereits einer Verfolgung zugewiesen ist
     */
    public static boolean isPoliceAssigned(UUID policeUUID) {
        for (Set<UUID> policeSet : activePolice.values()) {
            if (policeSet.contains(policeUUID)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Gibt die Spieler-UUID zurück, die eine Polizei verfolgt (falls vorhanden)
     */
    @Nullable
    public static UUID getAssignedTarget(UUID policeUUID) {
        for (Map.Entry<UUID, Set<UUID>> entry : activePolice.entrySet()) {
            if (entry.getValue().contains(policeUUID)) {
                return entry.getKey();
            }
        }
        return null;
    }

    /**
     * Cleanup wenn Spieler den Server verlässt
     */
    public static void cleanup(UUID playerUUID) {
        if (playerUUID == null) {
            return;
        }

        activePolice.remove(playerUUID);
        isRaidPursuit.remove(playerUUID);

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[BACKUP] Cleaned up backup data for player {}", playerUUID);
        }
    }

    /**
     * Cleanup wenn Polizei-NPC entfernt wird
     * Entfernt die Polizei aus allen aktiven Verfolgungen
     */
    public static void cleanupNPC(UUID policeUUID) {
        if (policeUUID == null) {
            return;
        }

        int removedFrom = 0;

        // Entferne NPC aus allen Verfolgungen
        for (Set<UUID> policeSet : activePolice.values()) {
            if (policeSet.remove(policeUUID)) {
                removedFrom++;
            }
        }

        // Entferne leere Sets
        activePolice.entrySet().removeIf(entry -> entry.getValue().isEmpty());

        if (removedFrom > 0 && LOGGER.isDebugEnabled()) {
            LOGGER.debug("[BACKUP] Cleaned up NPC {} from {} pursuits", policeUUID, removedFrom);
        }
    }

    /**
     * Setzt eine Verfolgung als Raid (erhöht Limit auf 4 Polizisten)
     */
    public static void upgradeToRaid(UUID playerUUID) {
        if (activePolice.containsKey(playerUUID)) {
            isRaidPursuit.put(playerUUID, true);
            LOGGER.info("[BACKUP] Pursuit upgraded to raid - Max 4 police allowed");
        }
    }

    // ═══════════════════════════════════════════════════════════
    // Feature 4: Strategische Koordination (Flanking)
    // ═══════════════════════════════════════════════════════════

    /**
     * Debug-Info
     */
    public static void printStatus() {
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[BACKUP] === Polizei-Status ===");
            for (Map.Entry<UUID, Set<UUID>> entry : activePolice.entrySet()) {
                boolean isRaid = isRaidPursuit.getOrDefault(entry.getKey(), false);
                LOGGER.debug("[BACKUP] Player {}: {} police (Raid: {})",
                    entry.getKey(), entry.getValue().size(), isRaid);
            }
        }
    }
}
