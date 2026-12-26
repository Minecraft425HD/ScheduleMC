package de.rolandsw.schedulemc.npc.driving;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Route along roads")
class RoadPathfinderTest {

    /** An L: a 3 wide street along x from 0 to 30, then along z from 0 to 30. */
    private static final RoadPathfinder.Roads CORNER = (x, y, z) -> {
        boolean alongX = x >= 0 && x <= 30 && Math.abs(z) <= 1;
        boolean alongZ = z >= 0 && z <= 30 && Math.abs(x - 30) <= 1;
        return alongX || alongZ ? 64 : RoadPathfinder.NONE;
    };

    @Test
    void followsTheStreetAroundTheCorner() {
        List<BlockPos> path = RoadPathfinder.find(CORNER, new BlockPos(0, 64, 0), new BlockPos(30, 64, 30), 2000);
        assertTrue(path.get(path.size() - 1).closerThan(new BlockPos(30, 64, 30), 2.5));
        for (BlockPos pos : path) {
            assertTrue(CORNER.surface(pos.getX(), 64, pos.getZ()) != RoadPathfinder.NONE, "left the road at " + pos);
        }
    }

    @Test
    void stepsAreNeighbouringBlocks() {
        List<BlockPos> path = RoadPathfinder.find(CORNER, new BlockPos(0, 64, 0), new BlockPos(30, 64, 30), 2000);
        for (int i = 1; i < path.size(); i++) {
            assertTrue(Math.abs(path.get(i).getX() - path.get(i - 1).getX()) <= 1);
            assertTrue(Math.abs(path.get(i).getZ() - path.get(i - 1).getZ()) <= 1);
        }
    }

    @Test
    void endsAsCloseAsTheRoadComes() {
        List<BlockPos> path = RoadPathfinder.find(CORNER, new BlockPos(0, 64, 0), new BlockPos(15, 64, 20), 2000);
        BlockPos end = path.get(path.size() - 1);
        assertTrue(end.closerThan(new BlockPos(15, 64, 20), 20), "end " + end);
    }

    @Test
    void noRoadNearTheStartMeansNoRoute() {
        assertEquals(List.of(), RoadPathfinder.find(CORNER, new BlockPos(100, 64, 100), new BlockPos(0, 64, 0), 2000));
    }
}
