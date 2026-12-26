package de.rolandsw.schedulemc.vehicle;

import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Alle Fahrzeuge mit ihren Werten. Höchsttempo in km/h je Motorstufe, Rückwärtsgang, Beschleunigung und Bremse
 * in Blöcken pro Sekunde (²), Lenkwinkel in Grad (voller Einschlag im Stand), Stufe in Blöcken.
 */
public enum VehicleType {
    SMALL_CAR(Kind.LAND, VehicleDimensions.SMALL_CAR, speeds(36, 42, 49), new Handling(5, 5, 14, 32, 1.0F),
            4, TireFamily.ROAD, Category.LIMOUSINE, sale(5000, 0, 2, 6)),
    COMPACT_CAR(Kind.LAND, VehicleDimensions.COMPACT_CAR, speeds(36, 42, 49), new Handling(5, 5.5F, 14, 32, 1.0F),
            4, TireFamily.ROAD, Category.LIMOUSINE, sale(7000, 0, 2, 6)),
    STATION_WAGON(Kind.LAND, VehicleDimensions.STATION_WAGON, speeds(34, 40, 46), new Handling(5, 5, 14, 32, 1.0F),
            6, TireFamily.ROAD, Category.LIMOUSINE, sale(7500, 0, 2, 6)),
    CONVERTIBLE(Kind.LAND, VehicleDimensions.CONVERTIBLE, speeds(37, 44, 51), new Handling(5, 7, 16, 32, 1.0F),
            3, TireFamily.ROAD, Category.LUXURY, sale(11000, 25, 1, 3)),
    SPORTS_CAR(Kind.LAND, VehicleDimensions.SPORTS_CAR, speeds(40, 47, 54), new Handling(6, 10, 20, 32, 1.0F),
            3, TireFamily.ROAD, Category.LUXURY, sale(15000, 25, 1, 2)),
    SUV(Kind.LAND, VehicleDimensions.SUV, speeds(31, 36, 42), new Handling(5, 5, 14, 32, 1.0F),
            6, TireFamily.OFFROAD, Category.OFFROAD, sale(10000, 22, 1, 3)),
    OFF_ROAD_CAR(Kind.LAND, VehicleDimensions.OFF_ROAD_CAR, speeds(31, 36, 42), new Handling(5, 5, 13, 34, 1.0F),
            6, TireFamily.OFFROAD, Category.OFFROAD, sale(13000, 22, 1, 3)),
    OFFROADER(Kind.LAND, VehicleDimensions.OFFROADER, speeds(31, 36, 42), new Handling(6, 6, 14, 36, 1.0F),
            4, TireFamily.OFFROAD, Category.OFFROAD, sale(11000, 22, 1, 3)),
    DELIVERY_VAN(Kind.LAND, VehicleDimensions.DELIVERY_VAN, speeds(30, 36, 41), new Handling(4, 3.5F, 11, 34, 1.0F),
            12, TireFamily.ROAD, EnumSet.of(Category.VAN, Category.TRUCK), sale(12000, 22, 1, 3)),
    LARGE_PICKUP(Kind.LAND, VehicleDimensions.LARGE_PICKUP, speeds(31, 36, 42), new Handling(5, 5, 13, 34, 1.0F),
            6, TireFamily.OFFROAD, Category.TRUCK, sale(12500, 22, 1, 3)),
    SMALL_PICKUP(Kind.LAND, VehicleDimensions.SMALL_PICKUP, speeds(31, 36, 42), new Handling(5, 4.5F, 13, 34, 1.0F),
            6, TireFamily.OFFROAD, Category.TRUCK, sale(8000, 0, 2, 6)),
    POLICE_CAR(Kind.LAND, VehicleDimensions.POLICE_CAR, speeds(38, 45, 52), new Handling(6, 8, 18, 34, 1.0F),
            4, TireFamily.ROAD, EnumSet.noneOf(Category.class), null),
    AMBULANCE(Kind.LAND, VehicleDimensions.AMBULANCE, speeds(34, 40, 46), new Handling(5, 5, 14, 36, 1.0F),
            8, TireFamily.ROAD, EnumSet.noneOf(Category.class), null),
    MOTORCYCLE(Kind.LAND, VehicleDimensions.MOTORCYCLE, speeds(38, 45, 52), new Handling(2, 9, 18, 30, 1.0F),
            0, TireFamily.ROAD, EnumSet.noneOf(Category.class), sale(3000, 0, 2, 6)),
    QUAD(Kind.LAND, VehicleDimensions.QUAD, speeds(28, 33, 38), new Handling(5, 6, 14, 32, 1.0F),
            2, TireFamily.OFFROAD, EnumSet.noneOf(Category.class), sale(4000, 0, 2, 6)),
    MOTORBOAT(Kind.WATER, VehicleDimensions.MOTORBOAT, speeds(28, 33, 38), new Handling(4, 4, 5, 30, 0),
            6, TireFamily.NONE, EnumSet.noneOf(Category.class), sale(20000, 25, 1, 2)),
    AIRPLANE(Kind.AIR, VehicleDimensions.AIRPLANE, speeds(38, 45, 52), new Handling(3, 5, 8, 30, 1.0F),
            6, TireFamily.NONE, EnumSet.noneOf(Category.class), sale(75000, 30, 1, 1));

    /** Tiefgang des Boots in Blöcken. */
    public static final double BOAT_DRAUGHT = 0.4;
    /** Ab diesem Tempo hebt das Flugzeug ab und hält die Höhe (Blöcke pro Sekunde, 26 km/h). */
    public static final float TAKEOFF_SPEED = 7.2F;
    /** Steigen und Sinken des Flugzeugs (Blöcke pro Sekunde). */
    public static final float CLIMB_SPEED = 3.5F, SINK_SPEED = 4;
    /** Ab diesem Tempo geht ein Wheelie (Blöcke pro Sekunde). */
    public static final float WHEELIE_MIN_SPEED = 3;
    /** Beim Wheelie schneller, dafür kaum lenkbar (Faktoren auf Tempo und Lenkeinschlag). */
    public static final float WHEELIE_SPEED_FACTOR = 1.2F, WHEELIE_STEERING_FACTOR = 0.35F;
    /** Beschleunigung je Motorstufe, bezogen auf den Wert der besten Stufe. */
    private static final float[] ACCELERATION_BY_MOTOR = {0.75F, 0.875F, 1.0F};

    public final String id;
    public final Kind kind;
    public final VehicleDimensions dimensions;
    private final float[] topSpeedKmh;
    public final Handling handling;
    public final int trunkSlots;
    public final TireFamily tires;
    private final Set<Category> categories;
    /** Verkaufsdaten, null = nicht käuflich. */
    @Nullable
    public final Sale sale;

    VehicleType(Kind kind, VehicleDimensions dimensions, float[] topSpeedKmh, Handling handling, int trunkSlots,
                TireFamily tires, Category category, @Nullable Sale sale) {
        this(kind, dimensions, topSpeedKmh, handling, trunkSlots, tires, EnumSet.of(category), sale);
    }

    VehicleType(Kind kind, VehicleDimensions dimensions, float[] topSpeedKmh, Handling handling, int trunkSlots,
                TireFamily tires, Set<Category> categories, @Nullable Sale sale) {
        this.id = name().toLowerCase(Locale.ROOT);
        this.kind = kind;
        this.dimensions = dimensions;
        this.topSpeedKmh = topSpeedKmh;
        this.handling = handling;
        this.trunkSlots = trunkSlots;
        this.tires = tires;
        this.categories = categories;
        this.sale = sale;
    }

    private static float[] speeds(float motor1, float motor2, float motor3) {
        return new float[]{motor1, motor2, motor3};
    }

    private static Sale sale(int price, int level, int perDay, int perWeek) {
        return new Sale(price, level, perDay, perWeek);
    }

    /** Höchsttempo in km/h, motor 1 bis 3. */
    public float topSpeedKmh(int motor) {
        return topSpeedKmh[Math.max(1, Math.min(3, motor)) - 1];
    }

    /** Höchsttempo in Blöcken pro Tick, motor 1 bis 3. */
    public float topSpeedPerTick(int motor) {
        return topSpeedKmh(motor) / 3.6F / 20;
    }

    public float accelerationFactor(int motor) {
        return ACCELERATION_BY_MOTOR[Math.max(1, Math.min(3, motor)) - 1];
    }

    public boolean is(Category category) {
        return categories.contains(category);
    }

    /** Winkel des Wheelies in Grad, 0 = kann keinen. */
    public float wheelie() {
        return this == MOTORCYCLE ? 42 : this == QUAD ? 32 : 0;
    }

    /** Tonhöhe der Hupe, 1 = normales Auto, kleiner = tiefer. */
    public float hornPitch() {
        return switch (this) {
            case MOTORCYCLE, QUAD -> 1.35F;
            case SMALL_CAR, COMPACT_CAR -> 1.12F;
            case DELIVERY_VAN, AMBULANCE, LARGE_PICKUP, OFF_ROAD_CAR -> 0.84F;
            case MOTORBOAT -> 0.6F;
            default -> 1;
        };
    }

    /** Polizei- und Krankenwagen behalten ihre Lackierung. */
    public boolean isPaintable() {
        return this != POLICE_CAR && this != AMBULANCE;
    }

    /** Polizei- und Krankenwagen bekommen Staatskennzeichen. */
    public boolean isStateVehicle() {
        return this == POLICE_CAR || this == AMBULANCE;
    }

    public String translationKey() {
        return "entity.schedulemc." + id;
    }

    @Nullable
    public static VehicleType byId(String id) {
        for (VehicleType t : values()) if (t.id.equals(id)) return t;
        return null;
    }

    public enum Kind { LAND, WATER, AIR }

    /** Reifen, die das Fahrzeug nutzen kann. */
    public enum TireFamily { ROAD, OFFROAD, NONE }

    /** Fahrzeugarten, nach denen Missionen fragen. */
    public enum Category { LIMOUSINE, VAN, TRUCK, OFFROAD, LUXURY }

    public record Handling(float reverse, float acceleration, float brake, float steeringAngle, float stepHeight) {}

    public record Sale(int price, int requiredLevel, int perDay, int perWeek) {}
}
