package de.rolandsw.schedulemc.npc.pathfinding;

import de.rolandsw.schedulemc.ScheduleMC;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Die Wegarten der Blöcke, gemeinsam für alle Wegsuchen der NPCs. Eine Wegart zu bestimmen liest den Block,
 * seine Flüssigkeit und alle Nachbarn; das ist der größte Teil einer Wegsuche, und NPCs laufen immer wieder
 * dieselben Straßen. Geänderte Blöcke werden sofort verworfen, alles andere spätestens nach kurzer Zeit.
 * Nur im Server-Thread benutzt.
 */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID)
public final class PathTypeCache {

    /** Changes that nobody reports are seen after this time at the latest. */
    private static final int LIFETIME_TICKS = 200;
    /** The room an NPC needs in the middle of the block it walks into, above what it gets over with a step. */
    private static final VoxelShape BODY_SPACE = Shapes.box(0.2, 0.6, 0.2, 0.8, 1.0, 0.8);
    /** The room its head needs in the block above: the rack of a machine can hang there without a post below. */
    private static final VoxelShape HEAD_SPACE = Shapes.box(0.2, 0.0, 0.2, 0.8, 0.95, 0.8);

    private static final Long2ObjectOpenHashMap<BlockPathTypes> TYPES = new Long2ObjectOpenHashMap<>();
    private static Level owner;
    private static long clearedAt;

    private PathTypeCache() {
    }

    static BlockPathTypes get(Level level, BlockGetter region, int x, int y, int z) {
        long now = level.getGameTime();
        if (level != owner || now - clearedAt >= LIFETIME_TICKS) {
            TYPES.clear();
            owner = level;
            clearedAt = now;
        }
        long key = BlockPos.asLong(x, y, z);
        BlockPathTypes type = TYPES.get(key);
        if (type == null) {
            type = WalkNodeEvaluator.getBlockPathTypeStatic(region, new BlockPos.MutableBlockPos(x, y, z));
            BlockPos pos = new BlockPos(x, y, z);
            boolean stands = type == BlockPathTypes.WALKABLE;
            if ((stands || type == BlockPathTypes.OPEN) && obstructs(region, pos, BODY_SPACE)
                || stands && obstructs(region, pos.above(), HEAD_SPACE)) {
                type = BlockPathTypes.BLOCKED;
            }
            // a search sees missing chunks as empty space; that must not be remembered
            if (isLoadedAround(level, x, z)) {
                TYPES.put(key, type);
            }
        }
        return type;
    }

    /**
     * Vanilla hält jeden Block ohne volle Form für begehbar, solange er nichts anderes meldet. Bei Maschinen plante
     * ein NPC den Weg deshalb mitten hindurch und blieb daran hängen.
     */
    private static boolean obstructs(BlockGetter region, BlockPos pos, VoxelShape space) {
        BlockState state = region.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        VoxelShape shape = state.getCollisionShape(region, pos);
        return !shape.isEmpty() && Shapes.joinIsNotEmpty(shape, space, BooleanOp.AND);
    }

    private static boolean isLoadedAround(Level level, int x, int z) {
        return level.hasChunk((x - 1) >> 4, (z - 1) >> 4) && level.hasChunk((x + 1) >> 4, (z + 1) >> 4)
            && level.hasChunk((x - 1) >> 4, (z + 1) >> 4) && level.hasChunk((x + 1) >> 4, (z - 1) >> 4);
    }

    /** Forgets every type that depends on the block at {@code pos}: its own and those of its neighbours. */
    static void invalidate(BlockPos pos) {
        if (TYPES.isEmpty()) {
            return;
        }
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    TYPES.remove(BlockPos.asLong(pos.getX() + x, pos.getY() + y, pos.getZ() + z));
                }
            }
        }
    }

    public static void clear() {
        TYPES.clear();
        owner = null;
    }

    @SubscribeEvent
    public static void onBlockChanged(BlockEvent.NeighborNotifyEvent event) {
        if (event.getLevel() == owner) {
            invalidate(event.getPos());
        }
    }
}
