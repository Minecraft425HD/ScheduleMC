package de.rolandsw.schedulemc.vehicle;

/**
 * Reifentyp mit Jahreszeit-Zuordnung und Rädergröße.
 * largeWheel = true → Geländereifen
 * largeWheel = false → Straßenreifen
 */
public enum TireType {
    STANDARD (TireSeasonType.SUMMER,    false),
    SPORT    (TireSeasonType.SUMMER,    false),
    PREMIUM  (TireSeasonType.SUMMER,    false),
    WINTER   (TireSeasonType.WINTER,    false),
    OFFROAD  (TireSeasonType.ALL_SEASON, true),
    ALLTERRAIN(TireSeasonType.ALL_SEASON, true),
    HEAVYDUTY(TireSeasonType.ALL_SEASON, true);

    private final TireSeasonType seasonType;
    private final boolean largeWheel;

    TireType(TireSeasonType seasonType, boolean largeWheel) {
        this.seasonType = seasonType;
        this.largeWheel = largeWheel;
    }

    public TireSeasonType getSeasonType() {
        return seasonType;
    }

    public boolean isLargeWheel() {
        return largeWheel;
    }
}
