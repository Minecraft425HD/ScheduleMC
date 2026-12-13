package de.rolandsw.schedulemc.npc.life.witness;

/**
 * Wahrnehmung nach GTA-Vorbild (rein, ohne Minecraft-Klassen): Sichtkegel statt Radius, Gehoer nach Lautstaerke.
 *
 * <ul>
 *   <li>Sicht: 120 Grad Blickfeld, Tag 40 / Nacht 25 Bloecke, Regen -20 %, Nahbereich 8 Bloecke rundum;
 *       immer mit freier Sichtlinie.</li>
 *   <li>Gehoer: Schuesse 60 Bloecke, mit Schalldaempfer 15, Explosionen 100, Handgemenge 20.</li>
 * </ul>
 */
public final class PerceptionRules {

    public static final double NEAR_RANGE = 8.0;
    public static final double FIELD_OF_VIEW_DEGREES = 120.0;
    public static final double DAY_RANGE = 40.0;
    public static final double NIGHT_RANGE = 25.0;
    public static final double RAIN_FACTOR = 0.8;

    /** Lautstaerken in Bloecken Hoerweite. */
    public enum Noise {
        GUNSHOT(60.0), SILENCED_SHOT(15.0), EXPLOSION(100.0), BRAWL(20.0);

        private final double hearingRange;

        Noise(double hearingRange) {
            this.hearingRange = hearingRange;
        }

        public double hearingRange() {
            return hearingRange;
        }
    }

    private PerceptionRules() {
    }

    /** Nacht ist von Tick 13000 bis 23000 eines Tages. */
    public static boolean isNight(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t >= 13000L && t < 23000L;
    }

    /** Maximale Sichtweite im Blickfeld. */
    public static double sightRange(boolean night, boolean raining) {
        double range = night ? NIGHT_RANGE : DAY_RANGE;
        return raining ? range * RAIN_FACTOR : range;
    }

    /**
     * @param distance Abstand in Bloecken
     * @param angleDegrees Winkel zwischen Blickrichtung und Ziel (0 = direkt davor)
     * @param lineOfSight freie Sichtlinie
     */
    public static boolean canSee(double distance, double angleDegrees, boolean lineOfSight, boolean night, boolean raining) {
        if (!lineOfSight) return false;
        if (distance <= NEAR_RANGE) return true;
        return angleDegrees <= FIELD_OF_VIEW_DEGREES / 2.0 && distance <= sightRange(night, raining);
    }

    public static boolean canHear(Noise noise, double distance) {
        return distance <= noise.hearingRange();
    }
}
