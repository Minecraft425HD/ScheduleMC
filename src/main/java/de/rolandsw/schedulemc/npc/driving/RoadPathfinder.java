package de.rolandsw.schedulemc.npc.driving;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Server-side route along road blocks (A* over the road surface). Cars of NPCs and the police follow it.
 * Knows nothing about the world itself; {@link LevelRoads} answers which columns are road.
 */
public final class RoadPathfinder {

    /** Returned by {@link Roads#surface} when a column holds no road. */
    public static final int NONE = Integer.MIN_VALUE;

    /** Which columns a car can stand on. */
    public interface Roads {
        /** Height the wheels stand on in column (x, z), at most one block away from y, or {@link #NONE}. */
        int surface(int x, int y, int z);
    }

    private static final int SNAP_RADIUS = 6;
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final double DIAGONAL = Math.sqrt(2);
    /** Extra cost at the edge of the road, so cars keep to the middle. */
    private static final double EDGE_COST = 0.6;
    private static final double GOAL_RADIUS = 2.0;

    private RoadPathfinder() {
    }

    private record Node(int x, int y, int z, double cost, double estimate, Node parent) {
    }

    /**
     * Route from the road next to {@code from} to the road closest to {@code to}. If the goal cannot be reached
     * within {@code maxNodes}, the route ends as close to it as the search came.
     *
     * @return the blocks to stand on, in order; empty when there is no road near the start
     */
    public static List<BlockPos> find(Roads roads, BlockPos from, BlockPos to, int maxNodes) {
        Node start = snap(roads, from);
        if (start == null) {
            return Collections.emptyList();
        }
        Map<Long, Integer> surfaces = new HashMap<>();
        Map<Long, Double> best = new HashMap<>();
        PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Double.compare(a.cost + a.estimate, b.cost + b.estimate));
        open.add(start);
        best.put(key(start.x, start.z), 0.0);
        Node closest = start;
        double closestDistance = distance(start.x, start.z, to);
        int expanded = 0;
        while (!open.isEmpty() && expanded < maxNodes) {
            Node node = open.poll();
            if (node.cost > best.getOrDefault(key(node.x, node.z), Double.MAX_VALUE)) {
                continue;
            }
            expanded++;
            double remaining = distance(node.x, node.z, to);
            if (remaining < closestDistance) {
                closestDistance = remaining;
                closest = node;
            }
            if (remaining <= GOAL_RADIUS) {
                break;
            }
            for (int[] step : STEPS) {
                int x = node.x + step[0];
                int z = node.z + step[1];
                int y = surface(roads, surfaces, x, node.y, z);
                if (y == NONE) {
                    continue;
                }
                boolean diagonal = step[0] != 0 && step[1] != 0;
                // no cutting across a corner that is not road
                if (diagonal && (surface(roads, surfaces, node.x, node.y, z) == NONE
                        || surface(roads, surfaces, x, node.y, node.z) == NONE)) {
                    continue;
                }
                double cost = node.cost + (diagonal ? DIAGONAL : 1) + (atEdge(roads, surfaces, x, y, z) ? EDGE_COST : 0);
                long key = key(x, z);
                if (cost < best.getOrDefault(key, Double.MAX_VALUE)) {
                    best.put(key, cost);
                    open.add(new Node(x, y, z, cost, distance(x, z, to), node));
                }
            }
        }
        List<BlockPos> path = new ArrayList<>();
        for (Node node = closest; node != null; node = node.parent) {
            path.add(new BlockPos(node.x, node.y, node.z));
        }
        Collections.reverse(path);
        return path;
    }

    private static Node snap(Roads roads, BlockPos from) {
        for (int r = 0; r <= SNAP_RADIUS; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    int y = roads.surface(from.getX() + dx, from.getY(), from.getZ() + dz);
                    if (y != NONE) {
                        return new Node(from.getX() + dx, y, from.getZ() + dz, 0, 0, null);
                    }
                }
            }
        }
        return null;
    }

    private static int surface(Roads roads, Map<Long, Integer> cache, int x, int y, int z) {
        Integer known = cache.get(key(x, z));
        if (known != null && (known == NONE || Math.abs(known - y) <= 1)) {
            return known;
        }
        int found = roads.surface(x, y, z);
        cache.put(key(x, z), found);
        return found;
    }

    private static boolean atEdge(Roads roads, Map<Long, Integer> cache, int x, int y, int z) {
        return surface(roads, cache, x + 1, y, z) == NONE || surface(roads, cache, x - 1, y, z) == NONE
                || surface(roads, cache, x, y, z + 1) == NONE || surface(roads, cache, x, y, z - 1) == NONE;
    }

    private static double distance(int x, int z, BlockPos to) {
        return Math.hypot(x - to.getX(), z - to.getZ());
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }
}
