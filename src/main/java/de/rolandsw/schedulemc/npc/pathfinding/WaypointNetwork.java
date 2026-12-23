package de.rolandsw.schedulemc.npc.pathfinding;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Wegpunktnetz für lange Strecken: Ein NPC plant die Route von Punkt zu Punkt und sucht dann jeweils nur
 * das kurze Stück bis zum nächsten.
 */
public final class WaypointNetwork {

    /** Below this distance the local path finding is enough. */
    static final double DIRECT_DISTANCE = 20.0;
    /** A network further away than this is of no use. */
    static final double MAX_ENTRY_DISTANCE = 24.0;

    private final List<BlockPos> nodes = new ArrayList<>();
    private final List<List<Integer>> links = new ArrayList<>();
    private final Map<BlockPos, Integer> index = new HashMap<>();

    /** @return the number of the node at {@code pos}, which is added if missing */
    public int addNode(BlockPos pos) {
        return index.computeIfAbsent(pos.immutable(), p -> {
            nodes.add(p);
            links.add(new ArrayList<>());
            return nodes.size() - 1;
        });
    }

    /** Connects two points in both directions. */
    public void link(BlockPos a, BlockPos b) {
        int from = addNode(a);
        int to = addNode(b);
        if (from != to && !links.get(from).contains(to)) {
            links.get(from).add(to);
            links.get(to).add(from);
        }
    }

    public List<BlockPos> nodes() {
        return Collections.unmodifiableList(nodes);
    }

    public List<Integer> linksOf(int node) {
        return Collections.unmodifiableList(links.get(node));
    }

    /** @return the points to walk to one after another; the last one is always {@code to} */
    public List<BlockPos> route(BlockPos from, BlockPos to) {
        if (nodes.isEmpty() || distance(from, to) < DIRECT_DISTANCE) {
            return List.of(to);
        }
        int start = nearest(from);
        int end = nearest(to);
        if (start == end || distance(from, nodes.get(start)) > MAX_ENTRY_DISTANCE
            || distance(to, nodes.get(end)) > MAX_ENTRY_DISTANCE) {
            return List.of(to);
        }
        List<BlockPos> route = shortest(start, end);
        if (route.isEmpty()) {
            return List.of(to);
        }
        // Do not walk back to the first point, and do not overshoot with the last one
        if (route.size() > 1 && distance(from, route.get(1)) <= distance(route.get(0), route.get(1))) {
            route.remove(0);
        }
        int last = route.size() - 1;
        if (route.size() > 1 && distance(to, route.get(last - 1)) <= distance(route.get(last), route.get(last - 1))) {
            route.remove(last);
        }
        route.add(to);
        return route;
    }

    private int nearest(BlockPos pos) {
        int best = 0;
        for (int i = 1; i < nodes.size(); i++) {
            if (nodes.get(i).distSqr(pos) < nodes.get(best).distSqr(pos)) {
                best = i;
            }
        }
        return best;
    }

    /** Dijkstra; empty if the two points are not connected. */
    private List<BlockPos> shortest(int start, int end) {
        double[] cost = new double[nodes.size()];
        int[] previous = new int[nodes.size()];
        Arrays.fill(cost, Double.MAX_VALUE);
        Arrays.fill(previous, -1);
        cost[start] = 0;
        PriorityQueue<double[]> open = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        open.add(new double[] {0, start});
        while (!open.isEmpty()) {
            double[] entry = open.poll();
            int node = (int) entry[1];
            if (node == end) {
                break;
            }
            if (entry[0] > cost[node]) {
                continue;
            }
            for (int next : links.get(node)) {
                double candidate = cost[node] + distance(nodes.get(node), nodes.get(next));
                if (candidate < cost[next]) {
                    cost[next] = candidate;
                    previous[next] = node;
                    open.add(new double[] {candidate, next});
                }
            }
        }
        List<BlockPos> route = new ArrayList<>();
        if (cost[end] == Double.MAX_VALUE) {
            return route;
        }
        for (int node = end; node >= 0; node = previous[node]) {
            route.add(nodes.get(node));
        }
        Collections.reverse(route);
        return route;
    }

    private static double distance(BlockPos a, BlockPos b) {
        return Math.sqrt(a.distSqr(b));
    }
}
