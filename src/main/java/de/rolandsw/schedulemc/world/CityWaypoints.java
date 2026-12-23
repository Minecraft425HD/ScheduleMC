package de.rolandsw.schedulemc.world;

import de.rolandsw.schedulemc.npc.pathfinding.WaypointNetwork;
import net.minecraft.core.BlockPos;

/**
 * The waypoint network of the city: both sidewalks of every street with a crossing at every building, the
 * sidewalks of the cross streets and the ways into the park.
 */
final class CityWaypoints {

    /** Distance from a street centre to the middle of its sidewalk. */
    private static final int SIDEWALK = 3;
    /** The inner sidewalks of the two cross streets. */
    private static final int CROSS_SIDEWALK_X = 32;

    static WaypointNetwork create(BlockPos origin) {
        WaypointNetwork network = new WaypointNetwork();
        int[] xs = new int[CityPlan.SLOT_X.length + 2];
        System.arraycopy(CityPlan.SLOT_X, 0, xs, 1, CityPlan.SLOT_X.length);
        xs[0] = -CROSS_SIDEWALK_X;
        xs[xs.length - 1] = CROSS_SIDEWALK_X;
        // The third street also has the two ways into the park
        int[] third = {-32, -26, -13, -7, 0, 7, 13, 26, 32};

        for (int street = 0; street < CityPlan.STREET_Z.length; street++) {
            int north = CityPlan.STREET_Z[street] - SIDEWALK;
            int south = CityPlan.STREET_Z[street] + SIDEWALK;
            chain(network, origin, street == 2 ? third : xs, south);
            chain(network, origin, xs, north);
            for (int x : xs) {
                link(network, origin, x, north, x, south);
            }
            if (street + 1 < CityPlan.STREET_Z.length) {
                int nextNorth = CityPlan.STREET_Z[street + 1] - SIDEWALK;
                link(network, origin, -CROSS_SIDEWALK_X, south, -CROSS_SIDEWALK_X, nextNorth);
                link(network, origin, CROSS_SIDEWALK_X, south, CROSS_SIDEWALK_X, nextNorth);
            }
        }

        // Into the park from both streets, around the fountain in its middle
        int parkZ = 70;
        int thirdSouth = CityPlan.STREET_Z[2] + SIDEWALK;
        int fourthNorth = CityPlan.STREET_Z[3] - SIDEWALK;
        for (int side : new int[] {-1, 1}) {
            link(network, origin, side * 7, thirdSouth, side * 7, parkZ);
            link(network, origin, side * 12, parkZ, side * 7, parkZ);
            link(network, origin, side * 7, parkZ, side * 5, parkZ);
            link(network, origin, side * 5, parkZ, 0, 66);
            link(network, origin, side * 5, parkZ, 0, 74);
        }
        link(network, origin, 0, 74, 0, fourthNorth);
        return network;
    }

    private static void chain(WaypointNetwork network, BlockPos origin, int[] xs, int z) {
        for (int i = 0; i + 1 < xs.length; i++) {
            link(network, origin, xs[i], z, xs[i + 1], z);
        }
    }

    private static void link(WaypointNetwork network, BlockPos origin, int x1, int z1, int x2, int z2) {
        network.link(origin.offset(x1, 0, z1), origin.offset(x2, 0, z2));
    }

    private CityWaypoints() {
    }
}
