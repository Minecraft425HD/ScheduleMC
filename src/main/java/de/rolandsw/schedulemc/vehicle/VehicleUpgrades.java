package de.rolandsw.schedulemc.vehicle;

import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;

/** Reifenstufen (0 bis 2) je Reifenfamilie. */
public final class VehicleUpgrades {
    private static final TireType[] ROAD = {TireType.STANDARD, TireType.SPORT, TireType.PREMIUM};
    private static final TireType[] OFFROAD = {TireType.OFFROAD, TireType.ALLTERRAIN, TireType.HEAVYDUTY};

    private VehicleUpgrades() {}

    /** Stufe der montierten Reifen; Winterreifen zählen als Stufe 0. */
    public static int tireStage(VehicleEntity vehicle) {
        TireType[] family = family(vehicle.type);
        for (int i = 0; i < family.length; i++) if (family[i] == vehicle.getTire()) return i;
        return 0;
    }

    public static TireType tire(VehicleType type, int stage) {
        TireType[] family = family(type);
        return family[Math.max(0, Math.min(family.length - 1, stage))];
    }

    private static TireType[] family(VehicleType type) {
        return type.tires == VehicleType.TireFamily.OFFROAD ? OFFROAD : ROAD;
    }

    /** Sommer-/Winterwechsel gibt es nur für Straßenreifen. */
    public static boolean canSwitchSeason(VehicleEntity vehicle) {
        return vehicle.type.tires == VehicleType.TireFamily.ROAD;
    }
}
