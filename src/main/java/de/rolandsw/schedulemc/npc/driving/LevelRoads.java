package de.rolandsw.schedulemc.npc.driving;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Roads of a world: a configured road block with two free blocks above it, in loaded chunks only. */
public final class LevelRoads implements RoadPathfinder.Roads {

    private static final int[] HEIGHTS = {0, 1, -1};

    private final Level level;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    public LevelRoads(Level level) {
        this.level = level;
    }

    @Override
    public int surface(int x, int y, int z) {
        if (!level.hasChunkAt(pos.set(x, y, z))) {
            return RoadPathfinder.NONE;
        }
        for (int dy : HEIGHTS) {
            int height = y + dy;
            if (ModConfigHandler.VEHICLE_SERVER.isRoad(level.getBlockState(pos.set(x, height - 1, z)).getBlock())
                    && isFree(x, height, z) && isFree(x, height + 1, z)) {
                return height;
            }
        }
        return RoadPathfinder.NONE;
    }

    private boolean isFree(int x, int y, int z) {
        pos.set(x, y, z);
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
