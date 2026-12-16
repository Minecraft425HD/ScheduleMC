package de.rolandsw.schedulemc.npc.events;

/**
 * Soll-Bestand und Planung des Polizei-Directors (rein, ohne Minecraft-Klassen).
 *
 * <p>Einheiten je Fahndungsstufe: 2 / 4 / 6 / 8 / 12 (mal Config-Faktor). Zuerst werden freie Wach-Polizisten
 * zugewiesen, den Rest spawnt der Director als temporaere Streifen, begrenzt durch die globale Obergrenze und
 * eine Spawn-Rate je Durchlauf.</p>
 */
public final class PoliceDirectorPlan {

    private static final int[] UNITS_PER_STAR = {0, 2, 4, 6, 8, 12};

    /** Unter dieser Distanz zum Spieler (Bloecke) darf eine Einheit ohne Sicht nicht despawnen. */
    public static final double DESPAWN_MIN_DISTANCE = 40.0;
    /** Nach so vielen Ticks ohne Fahndung werden uebrig gebliebene Streifen auf jeden Fall entfernt (3 Minuten). */
    public static final long FORCE_DESPAWN_TICKS = 3 * 60 * 20L;
    /** Eine Einheit, die weiter als das vom Ziel entfernt haengt, wird ersetzt. */
    public static final double STUCK_DISTANCE = 220.0;
    /** Pro Durchlauf und Spieler werden hoechstens so viele Streifen gespawnt. */
    public static final int MAX_SPAWNS_PER_CYCLE = 2;

    private PoliceDirectorPlan() {
    }

    /** Soll-Bestand an Einheiten bei {@code stars} Sternen (0 Sterne = 0 Einheiten). */
    public static int desiredUnits(int stars, double multiplier) {
        int s = Math.max(0, Math.min(5, stars));
        if (s == 0) return 0;
        return Math.max(1, (int) Math.round(UNITS_PER_STAR[s] * multiplier));
    }

    /**
     * @param assignExisting wie viele freie Wach-Polizisten zugewiesen werden
     * @param spawn          wie viele temporaere Streifen gespawnt werden
     */
    public record Plan(int assignExisting, int spawn) {
    }

    public static Plan plan(int desired, int alreadyAssigned, int freeStationUnits, int tempAlive, int globalCap) {
        int need = Math.max(0, desired - alreadyAssigned);
        int assign = Math.min(need, Math.max(0, freeStationUnits));
        int rest = need - assign;
        int room = Math.max(0, globalCap - tempAlive);
        int spawn = Math.min(rest, Math.min(MAX_SPAWNS_PER_CYCLE, room));
        return new Plan(assign, spawn);
    }

    /** Wie viele SWAT-Einheiten zusaetzlich gespawnt werden (Soll minus vorhandene, Obergrenze und Spawn-Rate beachtet). */
    public static int swatSpawn(int swatWanted, int swatAlive, int tempAlive, int globalCap) {
        int need = Math.max(0, swatWanted - swatAlive);
        int room = Math.max(0, globalCap - tempAlive);
        return Math.min(need, Math.min(MAX_SPAWNS_PER_CYCLE, room));
    }

    /**
     * Soll eine temporaere Streife verschwinden?
     *
     * @param targetWanted     ihr Ziel hat noch Sterne
     * @param ticksUnneeded    wie lange sie schon nicht mehr gebraucht wird
     * @param distanceToTarget Abstand zum naechsten Spieler
     * @param seenByPlayer     ein Spieler sieht sie gerade
     */
    public static boolean shouldDespawn(boolean targetWanted, long ticksUnneeded, double distanceToTarget, boolean seenByPlayer) {
        if (targetWanted) return distanceToTarget > STUCK_DISTANCE;
        if (ticksUnneeded >= FORCE_DESPAWN_TICKS) return true;
        return !seenByPlayer && distanceToTarget >= DESPAWN_MIN_DISTANCE;
    }
}
