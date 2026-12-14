package de.rolandsw.schedulemc.npc.crime;

/**
 * GTA-Suchmodell (rein, ohne Minecraft-Abhängigkeiten).
 *
 * Ein Spieler gilt als entkommen, wenn er lange genug außer Sicht ist UND außerhalb des
 * Suchradius um die letzte bekannte Position — oder wenn die Suche ihre Höchstdauer erreicht
 * hat (die Polizei gibt auf). Der angezeigte Suchkreis wächst mit der Zeit seit der letzten
 * Sichtung vom Startradius bis zum Maximalradius der Stufe.
 *
 * Die Tabellen gelten pro Stern; {@link Tuning} skaliert sie (aus der Config).
 */
public final class SearchModel {

    /** Konfigurierbare Skalierung der Tabellen. */
    public record Tuning(double sightFactor, double radiusFactor, double durationFactor, double startRadius) {
        public static final Tuning DEFAULT = new Tuning(1.0, 1.0, 1.0, 15.0);
    }

    private static final int[] OUT_OF_SIGHT_SECONDS = {20, 30, 45, 60, 90};
    private static final int[] SEARCH_RADIUS = {40, 60, 80, 100, 120};
    private static final int[] MAX_SEARCH_SECONDS = {60, 90, 120, 150, 180};

    private SearchModel() {}

    private static int idx(int level) {
        return Math.max(1, Math.min(5, level)) - 1;
    }

    /** Sekunden außer Sicht, die mindestens nötig sind. */
    public static double outOfSightSeconds(int level, Tuning t) {
        return OUT_OF_SIGHT_SECONDS[idx(level)] * t.sightFactor();
    }

    /** Maximaler Suchradius (Blöcke); wer weiter weg ist, gilt als außerhalb. */
    public static double maxRadius(int level, Tuning t) {
        return Math.max(t.startRadius(), SEARCH_RADIUS[idx(level)] * t.radiusFactor());
    }

    /** Höchstdauer der Suche in Sekunden. */
    public static double maxSearchSeconds(int level, Tuning t) {
        return MAX_SEARCH_SECONDS[idx(level)] * t.durationFactor();
    }

    /** Aktueller Suchradius nach {@code secondsSinceSighting} Sekunden (linear wachsend). */
    public static double radius(int level, double secondsSinceSighting, Tuning t) {
        double max = maxRadius(level, t);
        double frac = Math.max(0.0, Math.min(1.0, secondsSinceSighting / maxSearchSeconds(level, t)));
        return t.startRadius() + (max - t.startRadius()) * frac;
    }

    /**
     * Entkommen-Bedingung.
     *
     * @param secondsOutOfSight   Sekunden seit der letzten Sichtung
     * @param distanceToLastKnown Abstand zur letzten bekannten Position
     * @param timeMultiplier      zusätzlicher Faktor auf die Zeiten (Gang-Effekte; 1.0 = neutral)
     */
    public static boolean escaped(int level, double secondsOutOfSight, double distanceToLastKnown,
                                  double timeMultiplier, Tuning t) {
        if (level <= 0) return false;
        double m = Math.max(0.1, timeMultiplier);
        if (secondsOutOfSight >= maxSearchSeconds(level, t) * m) {
            return true;
        }
        return secondsOutOfSight >= outOfSightSeconds(level, t) * m
                && distanceToLastKnown >= maxRadius(level, t);
    }

    /** Verbleibende Sekunden bis die Mindestzeit außer Sicht erreicht ist. */
    public static double secondsUntilEligible(int level, double secondsOutOfSight, double timeMultiplier, Tuning t) {
        double m = Math.max(0.1, timeMultiplier);
        return Math.max(0.0, outOfSightSeconds(level, t) * m - secondsOutOfSight);
    }
}
