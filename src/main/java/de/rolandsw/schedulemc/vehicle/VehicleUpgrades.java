package de.rolandsw.schedulemc.vehicle;

import java.util.List;

/** Welche Reifen auf welches Fahrzeug passen und wie viel der Wechsel in der Werkstatt kostet. */
public final class VehicleUpgrades {
    private static final List<TireType> ROAD = List.of(
            TireType.STANDARD, TireType.SPORT, TireType.PREMIUM, TireType.WINTER, TireType.ALLSEASON);
    private static final List<TireType> OFFROAD = List.of(
            TireType.OFFROAD, TireType.ALLTERRAIN, TireType.HEAVYDUTY, TireType.OFFROAD_WINTER);

    private VehicleUpgrades() {}

    /** Die passenden Reifen in der Reihenfolge der Werkstatt, leer bei Boot und Flugzeug. */
    public static List<TireType> tires(VehicleType type) {
        return switch (type.tires) {
            case ROAD -> ROAD;
            case OFFROAD -> OFFROAD;
            case NONE -> List.of();
        };
    }

    public static boolean fits(VehicleType type, TireType tire) {
        return tires(type).contains(tire);
    }

    /**
     * Vielfaches des Werkstattpreises: die Montage kostet ihn einmal, jede noch nicht bezahlte Stufe noch einmal.
     *
     * @param paidStage höchste Stufe, die für dieses Fahrzeug schon bezahlt ist
     */
    public static int priceFactor(int paidStage, TireType tire) {
        return Math.max(1, tire.stage() - paidStage);
    }
}
