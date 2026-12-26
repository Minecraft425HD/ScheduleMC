package de.rolandsw.schedulemc.world;

import de.rolandsw.schedulemc.npc.data.BankCategory;
import de.rolandsw.schedulemc.npc.data.MerchantCategory;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.data.ServiceCategory;

import java.util.List;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The static plan of the starting city: where the streets, houses and workplaces are and who lives and
 * works there. All coordinates are offsets from the origin (the block the player stands in).
 */
final class CityPlan {

    /** Offsets of the street centre lines; the first two carry the houses, the others the workplaces. */
    static final int[] STREET_Z = {1, 27, 53, 79};
    /** Offsets of the building centres along a street. */
    static final int[] SLOT_X = {-26, -13, 0, 13, 26};
    static final int HOUSE_STREETS = 2;

    /** Distance from a street centre to the front wall of a building. */
    static final int FRONT = 4;
    /** Extra distance of buildings that have a forecourt for pumps or vehicles. */
    static final int FORECOURT = 6;

    private static final int NORTH_SIDE = -1;
    private static final int SOUTH_SIDE = 1;

    enum Workplace {
        HARDWARE_STORE(2, NORTH_SIDE, -26, false, Blocks.BRICKS, "enum.merchant_category.hardware_store"),
        GROCERY(2, NORTH_SIDE, -13, false, Blocks.LIME_CONCRETE, "enum.merchant_category.grocery"),
        STAFF_MANAGEMENT(2, NORTH_SIDE, 0, false, Blocks.CYAN_TERRACOTTA, "enum.merchant_category.staff_management"),
        WEAPONS_DEALER(2, NORTH_SIDE, 13, false, Blocks.STONE_BRICKS, "enum.merchant_category.weapons_dealer"),
        BANK(2, NORTH_SIDE, 26, false, Blocks.QUARTZ_BLOCK, "enum.npc_type.bank"),
        POLICE_STATION(2, SOUTH_SIDE, -26, false, Blocks.BLUE_CONCRETE, "enum.npc_type.police"),
        PRISON(2, SOUTH_SIDE, -13, false, Blocks.POLISHED_ANDESITE, "enum.plot_type.prison"),
        ROADSIDE_ASSISTANCE(2, SOUTH_SIDE, 0, false, Blocks.ORANGE_CONCRETE, "enum.service_category.roadside_assistance"),
        TAXI(2, SOUTH_SIDE, 13, false, Blocks.YELLOW_CONCRETE, "enum.service_category.taxi"),
        EMERGENCY_SERVICE(2, SOUTH_SIDE, 26, false, Blocks.RED_CONCRETE, "enum.service_category.emergency_service"),
        ILLEGAL_DEALER(3, NORTH_SIDE, -26, false, Blocks.BLACK_CONCRETE, "enum.merchant_category.illegal_dealer"),
        GAS_STATION(3, SOUTH_SIDE, -13, true, Blocks.WHITE_CONCRETE, "enum.merchant_category.gas_station"),
        CAR_DEALER(3, SOUTH_SIDE, 0, true, Blocks.LIGHT_GRAY_CONCRETE, "enum.merchant_category.car_dealer"),
        ANIMAL_DEALER(3, SOUTH_SIDE, -26, false, Blocks.BROWN_TERRACOTTA, "enum.merchant_category.animal_dealer"),
        TOWING_SERVICE(3, SOUTH_SIDE, 13, true, Blocks.GRAY_TERRACOTTA, "enum.service_category.towing_service");

        private final int street;
        final int depth;
        final int x;
        final boolean forecourt;
        final Block wall;
        final String signKey;

        Workplace(int street, int depth, int x, boolean forecourt, Block wall, String signKey) {
            this.street = street;
            this.depth = depth;
            this.x = x;
            this.forecourt = forecourt;
            this.wall = wall;
            this.signKey = signKey;
        }

        /** Z offset of the front wall. */
        int front() {
            return STREET_Z[street] + depth * (FRONT + (forecourt ? FORECOURT : 0));
        }

        /** Z offset of the first block behind the sidewalk (start of the plot). */
        int lotStart() {
            return STREET_Z[street] + depth * FRONT;
        }
    }

    /** The drug dealer has no shop; this is their corner at the end of the last street. */
    static final int DEALER_CORNER_X = 26;
    static final int DEALER_CORNER_Z = STREET_Z[3] - FRONT - 2;

    /** The park between the second and third street (offsets). */
    static final int PARK_MIN_X = -17;
    static final int PARK_MAX_X = 17;
    static final int PARK_MIN_Z = 65;
    static final int PARK_MAX_Z = 74;

    /** A place on the ground (offsets). */
    record Spot(int x, int z) {
    }

    /** Meeting places: the park and the sidewalks in front of the busiest buildings. */
    static final List<Spot> PARK_SPOTS = List.of(new Spot(-12, 70), new Spot(0, 72), new Spot(12, 70));
    static final List<Spot> TOWN_SPOTS = List.of(
        new Spot(-13, 24), new Spot(26, 24), new Spot(-26, 24), new Spot(0, 29), new Spot(13, 50), new Spot(-13, 3));

    /**
     * Patrol routes of the two officers after their station (which is always the first point). The points lie
     * close enough together for path finding and together cover every street.
     */
    static final List<List<Spot>> PATROL_ROUTES = List.of(
        List.of(new Spot(-20, 53), new Spot(-35, 40), new Spot(-35, 14), new Spot(-20, 1), new Spot(0, 1),
            new Spot(20, 1), new Spot(35, 14), new Spot(20, 27), new Spot(0, 27), new Spot(0, 53)),
        List.of(new Spot(0, 53), new Spot(20, 53), new Spot(35, 66), new Spot(20, 79), new Spot(0, 79),
            new Spot(-20, 79), new Spot(-35, 66), new Spot(-35, 53)));

    /** Daily routine in day-time ticks (0 = 06:00): work, then free time until {@code home}, then at home. */
    enum Hours {
        DAY(0, 11500, 14500),
        LONG(0, 15500, 17000),
        NIGHT(12000, 23000, 1000),
        FREE(0, 0, 14500);

        final long workStart;
        final long workEnd;
        final long home;

        Hours(long workStart, long workEnd, long home) {
            this.workStart = workStart;
            this.workEnd = workEnd;
            this.home = home;
        }
    }

    /** One NPC; the position in {@link #RESIDENTS} is the number of their house. */
    record Resident(String name, NPCType type, MerchantCategory merchant, BankCategory bank,
                    ServiceCategory service, Workplace workplace, Hours hours) {
    }

    static final List<Resident> RESIDENTS = List.of(
        merchant("Harry Stone", MerchantCategory.HARDWARE_STORE, Workplace.HARDWARE_STORE, Hours.DAY),
        merchant("Greta Miller", MerchantCategory.GROCERY, Workplace.GROCERY, Hours.DAY),
        merchant("Simon Porter", MerchantCategory.STAFF_MANAGEMENT, Workplace.STAFF_MANAGEMENT, Hours.DAY),
        merchant("Victor Kane", MerchantCategory.WEAPONS_DEALER, Workplace.WEAPONS_DEALER, Hours.DAY),
        merchant("Frank Diesel", MerchantCategory.GAS_STATION, Workplace.GAS_STATION, Hours.LONG),
        merchant("Carla Motors", MerchantCategory.CAR_DEALER, Workplace.CAR_DEALER, Hours.DAY),
        merchant("Silas Crow", MerchantCategory.ILLEGAL_DEALER, Workplace.ILLEGAL_DEALER, Hours.NIGHT),
        service("Toni Hook", ServiceCategory.TOWING_SERVICE, Workplace.TOWING_SERVICE),
        service("Rita Wrench", ServiceCategory.ROADSIDE_ASSISTANCE, Workplace.ROADSIDE_ASSISTANCE),
        service("Tom Cabman", ServiceCategory.TAXI, Workplace.TAXI),
        service("Eva Siren", ServiceCategory.EMERGENCY_SERVICE, Workplace.EMERGENCY_SERVICE),
        bank("Paul Ledger", BankCategory.BANKER),
        bank("Nina Bull", BankCategory.STOCK_MARKET),
        bank("Otto Credit", BankCategory.CREDIT_ADVISOR),
        other("Max Vault", NPCType.BANKER, Workplace.BANK, Hours.DAY),
        other("Officer Brandt", NPCType.POLICE, Workplace.POLICE_STATION, Hours.LONG),
        other("Officer Novak", NPCType.POLICE, Workplace.POLICE_STATION, Hours.LONG),
        other("Ricky Shade", NPCType.DRUG_DEALER, null, Hours.NIGHT),
        other("Lena Fischer", NPCType.CITIZEN, null, Hours.FREE),
        merchant("Ben Hoffman", MerchantCategory.ANIMAL_DEALER, Workplace.ANIMAL_DEALER, Hours.DAY)
    );

    private static Resident merchant(String name, MerchantCategory category, Workplace work, Hours hours) {
        return new Resident(name, NPCType.MERCHANT, category, BankCategory.BANKER,
            ServiceCategory.TOWING_SERVICE, work, hours);
    }

    private static Resident service(String name, ServiceCategory category, Workplace work) {
        return new Resident(name, NPCType.TOW_TRUCK_DRIVER, MerchantCategory.HARDWARE_STORE, BankCategory.BANKER,
            category, work, Hours.LONG);
    }

    private static Resident bank(String name, BankCategory category) {
        return new Resident(name, NPCType.BANK, MerchantCategory.HARDWARE_STORE, category,
            ServiceCategory.TOWING_SERVICE, Workplace.BANK, Hours.DAY);
    }

    private static Resident other(String name, NPCType type, Workplace work, Hours hours) {
        return new Resident(name, type, MerchantCategory.HARDWARE_STORE, BankCategory.BANKER,
            ServiceCategory.TOWING_SERVICE, work, hours);
    }

    /** Centre of house number {@code index} (0..19) along its street. */
    static int houseX(int index) {
        return SLOT_X[(index / 2) % SLOT_X.length];
    }

    /** -1 = north side of the street, +1 = south side. */
    static int houseDepth(int index) {
        return index % 2 == 0 ? NORTH_SIDE : SOUTH_SIDE;
    }

    /** Z offset of the front wall of house number {@code index}. */
    static int houseFront(int index) {
        return STREET_Z[index / (2 * SLOT_X.length)] + houseDepth(index) * FRONT;
    }

    private CityPlan() {
    }
}
