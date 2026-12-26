package de.rolandsw.schedulemc.world;

import de.rolandsw.schedulemc.npc.pathfinding.WaypointNetwork;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CityWaypointsTest {

    private final WaypointNetwork network = CityWaypoints.create(BlockPos.ZERO);

    @Test
    @DisplayName("Every point of the city network should be reachable")
    void shouldBeConnected() {
        Set<Integer> seen = new HashSet<>();
        Deque<Integer> open = new ArrayDeque<>();
        open.add(0);
        while (!open.isEmpty()) {
            int node = open.poll();
            if (seen.add(node)) {
                open.addAll(network.linksOf(node));
            }
        }
        assertThat(seen).hasSize(network.nodes().size());
    }

    @Test
    @DisplayName("No point should lie on a lamp post or in the fountain")
    void shouldAvoidObstacles() {
        for (BlockPos node : network.nodes()) {
            for (int streetZ : CityPlan.STREET_Z) {
                if (Math.abs(node.getZ() - streetZ) == 3) {
                    assertThat(node.getX()).isNotIn(-19, -6, 6, 19);
                }
            }
            assertThat(Math.abs(node.getX()) <= 3 && node.getZ() >= 67 && node.getZ() <= 72).isFalse();
        }
    }
}
