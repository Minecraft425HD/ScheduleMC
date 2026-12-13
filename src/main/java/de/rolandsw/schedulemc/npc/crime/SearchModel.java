package de.rolandsw.schedulemc.npc.crime;

/**
 * GTA-Suchmodell (rein, ohne Minecraft-Abhängigkeiten).
 *
 * Ein Spieler gilt als entkommen, wenn er lange genug außer Sicht ist UND außerhalb des
 * Suchradius um die letzte bekannte Position — oder wenn die Suche ihre Höchstdauer erreicht
 * hat (die Polizei gibt auf). Der angezeigte Suchkreis wächst mit der Zeit seit der letzten
 * Sichtung von {@link #START_RADIUS} bis zum Maximalradius der Stufe.
 */
public final class SearchModel {

    /** Radius direkt nach dem Verlust der Sichtung (Blöcke). */
    public static final double START_RADIUS = 15.0;

    private static final int[] OUT_OF_SIGHT_SECONDS = {20, 30, 45, 60, 90};
    private static final int[] SEARCH_RADIUS = {40, 60, 80, 100, 120};
    private static final int[] MAX_SEARCH_SECONDS = {60, 90, 120, 150, 180};

    private SearchModel() {}

    private static int idx(int level) {
        return Math.max(1, Math.min(5, level)) - 1;
    }

    /** Sekunden außer Sicht, die mindestens nötig sind. */
    public static int outOfSightSeconds(int level) {
        return OUT_OF_SIGHT_SECONDS[idx(level)];
    }

    /** Maximaler Suchradius (Blöcke); wer weiter weg ist, gilt als außerhalb. */
    public static double maxRadius(int level) {
        return SEARCH_RADIUS[idx(level)];
    }

    /** Höchstdauer der Suche in Sekunden. */
    public static int maxSearchSeconds(int level) {
        return MAX_SEARCH_SECONDS[idx(level)];
    }

    /** Aktueller Suchradius nach {@code secondsSinceSighting} Sekunden (linear wachsend). */
    public static double radius(int level, double secondsSinceSighting) {
        double max = maxRadius(level);
        double t = Math.max(0.0, Math.min(1.0, secondsSinceSighting / maxSearchSeconds(level)));
        return START_RADIUS + (max - START_RADIUS) * t;
    }

    /**
     * Entkommen-Bedingung.
     *
     * @param level                  Wanted-Level
     * @param secondsOutOfSight      Sekunden seit der letzten Sichtung
     * @param distanceToLastKnown    Abstand zur letzten bekannten Position
     * @param timeMultiplier         Multiplikator auf die Zeiten (Gang-Effekte; 1.0 = neutral)
     */
    public static boolean escaped(int level, double secondsOutOfSight, double distanceToLastKnown,
                                  double timeMultiplier) {
        if (level <= 0) return false;
        double m = Math.max(0.1, timeMultiplier);
        if (secondsOutOfSight >= maxSearchSeconds(level) * m) {
            return true;
        }
        return secondsOutOfSight >= outOfSightSeconds(level) * m
                && distanceToLastKnown >= maxRadius(level);
    }

    /** Verbleibende Sekunden bis frühestens zum Entkommen durch Zeit (Mindestzeit außer Sicht). */
    public static double secondsUntilEligible(int level, double secondsOutOfSight, double timeMultiplier) {
        double m = Math.max(0.1, timeMultiplier);
        return Math.max(0.0, outOfSightSeconds(level) * m - secondsOutOfSight);
    }
}
