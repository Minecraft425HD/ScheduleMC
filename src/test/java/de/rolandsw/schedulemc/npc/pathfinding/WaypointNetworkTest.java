package de.rolandsw.schedulemc.npc.pathfinding;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WaypointNetworkTest {

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 0, z);
    }

    /** A U-shaped walk: east, south, west. */
    private static WaypointNetwork uShape() {
        WaypointNetwork network = new WaypointNetwork();
        network.link(at(0, 0), at(30, 0));
        network.link(at(30, 0), at(30, 30));
        network.link(at(30, 30), at(0, 30));
        return network;
    }

    @Test
    @DisplayName("Should follow the network and end at the target")
    void shouldFollowNetwork() {
        assertThat(uShape().route(at(1, 0), at(0, 32)))
            .containsExactly(at(30, 0), at(30, 30), at(0, 30), at(0, 32));
    }

    @Test
    @DisplayName("Should walk straight to a near target")
    void shouldWalkStraightWhenNear() {
        assertThat(uShape().route(at(0, 0), at(5, 5))).containsExactly(at(5, 5));
    }

    @Test
    @DisplayName("Should walk straight when the network is far away")
    void shouldIgnoreFarNetwork() {
        assertThat(uShape().route(at(200, 200), at(260, 200))).containsExactly(at(260, 200));
    }

    @Test
    @DisplayName("Should not walk back to a point behind the start")
    void shouldNotWalkBack() {
        List<BlockPos> route = uShape().route(at(10, 0), at(30, 32));
        assertThat(route).first().isEqualTo(at(30, 0));
    }
}
