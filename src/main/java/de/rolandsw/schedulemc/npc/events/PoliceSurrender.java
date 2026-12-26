package de.rolandsw.schedulemc.npc.events;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Zustand der Kapitulationen (Spieler-UUID -> Tick, bis zu dem sie gilt). Regeln: {@link ArrestRules}. */
public final class PoliceSurrender {

    private static final Map<UUID, Long> until = new ConcurrentHashMap<>();
    private static final Map<UUID, double[]> lastPos = new ConcurrentHashMap<>();
    private static final Map<UUID, Double> speed = new ConcurrentHashMap<>();

    private PoliceSurrender() {
    }

    public static void surrender(UUID playerUUID, long now) {
        until.put(playerUUID, now + ArrestRules.SURRENDER_TICKS);
    }

    public static boolean isSurrendered(UUID playerUUID, long now) {
        Long t = until.get(playerUUID);
        if (t == null) return false;
        if (now >= t) {
            until.remove(playerUUID);
            return false;
        }
        return true;
    }

    /** Verbleibende Ticks der Kapitulation (0 = keine). */
    public static long remainingTicks(UUID playerUUID, long now) {
        return isSurrendered(playerUUID, now) ? until.get(playerUUID) - now : 0L;
    }

    /** Beendet die Kapitulation (Bewegung, Angriff, Festnahme, Tod). @return war sie aktiv */
    public static boolean cancel(UUID playerUUID) {
        return until.remove(playerUUID) != null;
    }

    /**
     * Misst das Tempo (Bloecke/Tick, horizontal) aus der Positionsaenderung seit dem letzten Tick.
     * Nur eigene Bewegung zaehlt: ohne Bewegungseingabe (z. B. von Polizisten geschoben, Rueckstoss) bleibt das Tempo 0.
     *
     * @param moveInput der Spieler drueckt gerade eine Bewegungstaste
     */
    public static void trackMovement(UUID playerUUID, double x, double z, boolean moveInput) {
        double[] prev = lastPos.put(playerUUID, new double[] {x, z});
        double v = prev == null || !moveInput ? 0.0 : Math.hypot(x - prev[0], z - prev[1]);
        speed.put(playerUUID, v);
    }

    public static double speedOf(UUID playerUUID) {
        return speed.getOrDefault(playerUUID, 0.0);
    }

    public static void forget(UUID playerUUID) {
        until.remove(playerUUID);
        lastPos.remove(playerUUID);
        speed.remove(playerUUID);
    }
}
