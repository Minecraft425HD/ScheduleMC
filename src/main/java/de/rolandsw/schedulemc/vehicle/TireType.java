package de.rolandsw.schedulemc.vehicle;

import java.util.Locale;

/**
 * Reifentypen mit Jahreszeit, Ausbaustufe und Halt abseits der Straße.
 * Höhere Stufen bremsen und lenken besser.
 */
public enum TireType {
    STANDARD(TireSeasonType.SUMMER, 0, 0.80F),
    SPORT(TireSeasonType.SUMMER, 1, 0.80F),
    PREMIUM(TireSeasonType.SUMMER, 2, 0.80F),
    WINTER(TireSeasonType.WINTER, 0, 0.80F),
    ALLSEASON(TireSeasonType.ALL_SEASON, 0, 0.85F),
    OFFROAD(TireSeasonType.ALL_SEASON, 0, 0.90F),
    ALLTERRAIN(TireSeasonType.ALL_SEASON, 1, 0.95F),
    HEAVYDUTY(TireSeasonType.ALL_SEASON, 2, 1.00F),
    OFFROAD_WINTER(TireSeasonType.WINTER, 0, 0.90F);

    private static final float[] BRAKE_BY_STAGE = {1.0F, 1.10F, 1.20F};
    private static final float[] STEERING_BY_STAGE = {1.0F, 1.08F, 1.15F};

    /** Kleingeschrieben, für Texturen und Sprachschlüssel. */
    public final String id = name().toLowerCase(Locale.ROOT);
    private final TireSeasonType seasonType;
    private final int stage;
    private final float offroadSpeed;

    TireType(TireSeasonType seasonType, int stage, float offroadSpeed) {
        this.seasonType = seasonType;
        this.stage = stage;
        this.offroadSpeed = offroadSpeed;
    }

    public TireSeasonType getSeasonType() {
        return seasonType;
    }

    /** Ausbaustufe 0 bis 2; Winter- und Ganzjahresreifen für die Straße haben die Grundstufe. */
    public int stage() {
        return stage;
    }

    /** Faktor auf die Bremsverzögerung. */
    public float brakeFactor() {
        return BRAKE_BY_STAGE[stage];
    }

    /** Faktor auf den Lenkeinschlag. */
    public float steeringFactor() {
        return STEERING_BY_STAGE[stage];
    }

    /** Faktor auf das Höchsttempo abseits der Straße. */
    public float offroadSpeed() {
        return offroadSpeed;
    }
}
