package de.rolandsw.schedulemc.world;

import de.rolandsw.schedulemc.economy.blocks.ATMBlock;
import de.rolandsw.schedulemc.economy.blocks.EconomyBlocks;
import de.rolandsw.schedulemc.npc.pathfinding.WaypointData;
import de.rolandsw.schedulemc.warehouse.WarehouseBlockEntity;
import de.rolandsw.schedulemc.warehouse.WarehouseManager;
import de.rolandsw.schedulemc.vehicle.blocks.tileentity.TileEntityFuelStation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Builds the starting city of {@link CityPlan}: four streets along the X axis joined at both ends, 20 houses
 * on the first two, the workplaces on the other two. {@link CityPopulator} then creates the plots, shops and
 * residents. The origin lies on the first street, in front of the middle house.
 *
 * <p>Everything inside the city rectangle up to {@link #CLEAR_HEIGHT} blocks above the ground is replaced.</p>
 */
public final class CityBuilder {

    /** Outer end of the streets; the two cross streets occupy the last five blocks. */
    private static final int STREET_END_X = 37;
    private static final int CROSS_CENTER_X = 35;
    private static final int CLEAR_HEIGHT = 9;

    private static final Block[] WALLS = {
        Blocks.WHITE_CONCRETE, Blocks.BRICKS, Blocks.LIGHT_BLUE_CONCRETE, Blocks.YELLOW_TERRACOTTA, Blocks.SANDSTONE
    };
    private static final Block[][] ROOFS = {
        {Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB},
        {Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_SLAB},
        {Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_SLAB},
        {Blocks.MANGROVE_PLANKS, Blocks.MANGROVE_SLAB}
    };

    /** No neighbour or shape updates: nothing pops off as an item while the area is rebuilt. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** What was built. */
    public record Result(int houses, int residents) {
    }

    private final ServerLevel level;
    private final BlockPos origin;

    private CityBuilder(ServerLevel level, BlockPos origin) {
        this.level = level;
        this.origin = origin;
    }

    public static Result build(ServerLevel level, BlockPos origin) {
        CityBuilder builder = new CityBuilder(level, origin);
        builder.buildCity();
        WaypointData.get(level).replace(CityWaypoints.create(origin));
        int residents = new CityPopulator(level, origin).populate();
        return new Result(CityPlan.RESIDENTS.size(), residents);
    }

    private void buildCity() {
        prepareGround();
        buildStreets();
        for (int i = 0; i < CityPlan.RESIDENTS.size(); i++) {
            buildShell(CityPlan.houseX(i), CityPlan.houseFront(i), CityPlan.houseDepth(i),
                WALLS[i % WALLS.length], ROOFS[i % ROOFS.length]);
        }
        for (CityPlan.Workplace work : CityPlan.Workplace.values()) {
            buildWorkplace(work);
        }
        for (int streetZ : CityPlan.STREET_Z) {
            buildStreetLamps(streetZ);
        }
        buildPark();
    }

    /** Lawn with paths, a fountain, benches, trees and flowers: the meeting place of the city. */
    private void buildPark() {
        int x1 = CityPlan.PARK_MIN_X;
        int x2 = CityPlan.PARK_MAX_X;
        int z1 = CityPlan.PARK_MIN_Z;
        int z2 = CityPlan.PARK_MAX_Z;
        int midZ = (z1 + z2) / 2;
        fill(x1, -1, midZ, x2, -1, midZ + 1, Blocks.GRAVEL);
        fill(-1, -1, z1, 1, -1, z2 + 1, Blocks.GRAVEL);
        fill(-3, -1, midZ - 2, 3, -1, midZ + 3, Blocks.STONE_BRICKS);
        fill(-2, -2, midZ - 1, 2, -2, midZ + 2, Blocks.STONE_BRICKS);
        fill(-1, -1, midZ, 1, -1, midZ + 1, Blocks.WATER);
        for (int x : new int[] {-10, -7, 7, 10}) {
            bench(x, midZ - 2, Direction.NORTH);
            bench(x, midZ + 3, Direction.SOUTH);
        }
        for (int x : new int[] {x1 + 2, x2 - 2}) {
            for (int z : new int[] {z1 + 1, z2 - 1}) {
                tree(x, z);
            }
        }
        for (int x = x1 + 5; x <= x2 - 5; x += 3) {
            if (Math.abs(x) > 3) {
                set(x, 0, z1, Blocks.POPPY.defaultBlockState());
                set(x, 0, z2, Blocks.DANDELION.defaultBlockState());
            }
        }
    }

    /** A stair used as a seat; {@code back} is where the backrest points. */
    private void bench(int x, int z, Direction back) {
        set(x, 0, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, back));
    }

    private void tree(int x, int z) {
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(x - 1, 3, z - 1), origin.offset(x + 1, 4, z + 1))) {
            level.setBlock(pos, leaves, FLAGS);
        }
        set(x, 5, z, leaves);
        fill(x, 0, z, x, 3, z, Blocks.OAK_LOG);
    }

    private void prepareGround() {
        int minZ = CityPlan.STREET_Z[0] - CityPlan.FRONT - 8;
        int maxZ = CityPlan.STREET_Z[CityPlan.STREET_Z.length - 1] + CityPlan.FRONT + CityPlan.FORECOURT + 8;
        removeCityBlockEntities(-STREET_END_X - 2, minZ, STREET_END_X + 2, maxZ);
        fill(-STREET_END_X - 2, 0, minZ, STREET_END_X + 2, CLEAR_HEIGHT, maxZ, Blocks.AIR);
        fill(-STREET_END_X - 2, -1, minZ, STREET_END_X + 2, -1, maxZ, Blocks.GRASS_BLOCK);
    }

    /** Warehouses and pumps of an earlier run are removed first, so they do not drop their stock as items. */
    private void removeCityBlockEntities(int x1, int z1, int x2, int z2) {
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(x1, 0, z1), origin.offset(x2, CLEAR_HEIGHT, z2))) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof WarehouseBlockEntity) {
                WarehouseManager.unregisterWarehouse(level, pos.immutable());
                level.removeBlockEntity(pos);
            } else if (be instanceof TileEntityFuelStation) {
                level.removeBlockEntity(pos);
            }
        }
    }

    private void buildStreets() {
        int first = CityPlan.STREET_Z[0];
        int last = CityPlan.STREET_Z[CityPlan.STREET_Z.length - 1];
        // Sidewalks first, the road surfaces then cut through them at the junctions
        for (int z : CityPlan.STREET_Z) {
            fill(-STREET_END_X - 1, -1, z - 3, STREET_END_X + 1, -1, z + 3, Blocks.SMOOTH_STONE);
        }
        for (int side : new int[] {-1, 1}) {
            int x = side * CROSS_CENTER_X;
            fill(x - 3, -1, first - 3, x + 3, -1, last + 3, Blocks.SMOOTH_STONE);
        }
        for (int z : CityPlan.STREET_Z) {
            fill(-STREET_END_X, -1, z - 2, STREET_END_X, -1, z + 2, Blocks.GRAY_CONCRETE);
        }
        for (int side : new int[] {-1, 1}) {
            int x = side * CROSS_CENTER_X;
            fill(x - 2, -1, first - 2, x + 2, -1, last + 2, Blocks.GRAY_CONCRETE);
            fill(x, -1, first, x, -1, last, Blocks.YELLOW_CONCRETE);
        }
        for (int z : CityPlan.STREET_Z) {
            fill(-CROSS_CENTER_X, -1, z, CROSS_CENTER_X, -1, z, Blocks.YELLOW_CONCRETE);
        }
    }

    /**
     * A building of 9 x 7 blocks with door, windows, roof, torches and a lantern.
     *
     * @param cx    centre of the building along the street
     * @param front Z offset of the front wall
     * @param depth direction from the front wall to the back wall (-1 or +1)
     */
    private void buildShell(int cx, int front, int depth, Block wall, Block[] roof) {
        int back = front + 6 * depth;
        int inner = front + depth;
        int innerBack = back - depth;

        fill(cx - 4, -1, front, cx + 4, -1, back, Blocks.STONE_BRICKS);
        fill(cx - 3, -1, inner, cx + 3, -1, innerBack, Blocks.OAK_PLANKS);
        fill(cx - 4, 0, front, cx + 4, 3, back, wall);
        fill(cx - 3, 0, inner, cx + 3, 3, innerBack, Blocks.AIR);
        for (int x : new int[] {cx - 4, cx + 4}) {
            fill(x, 0, front, x, 3, front, Blocks.OAK_LOG);
            fill(x, 0, back, x, 3, back, Blocks.OAK_LOG);
            fill(x, 1, front + 2 * depth, x, 2, front + 4 * depth, Blocks.GLASS);
        }
        fill(cx - 3, 1, front, cx - 2, 2, front, Blocks.GLASS);
        fill(cx + 2, 1, front, cx + 3, 2, front, Blocks.GLASS);
        fill(cx - 5, 4, front - depth, cx + 5, 4, back + depth, roof[1]);
        fill(cx - 4, 4, front, cx + 4, 4, back, roof[0]);

        // A door faces the direction one walks when entering the building
        Direction inward = depth > 0 ? Direction.SOUTH : Direction.NORTH;
        BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, inward);
        set(cx, 0, front, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(cx, 1, front, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockState torch = Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, inward.getOpposite());
        set(cx - 1, 2, front - depth, torch);
        set(cx + 1, 2, front - depth, torch);
        set(cx, 3, front + 3 * depth, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private void buildWorkplace(CityPlan.Workplace work) {
        int cx = work.x;
        int front = work.front();
        int depth = work.depth;
        if (work.forecourt) {
            fill(cx - 4, -1, work.lotStart(), cx + 4, -1, front - depth, Blocks.LIGHT_GRAY_CONCRETE);
        }
        buildShell(cx, front, depth, work.wall, ROOFS[2]);

        Direction outward = depth > 0 ? Direction.NORTH : Direction.SOUTH;
        BlockPos signPos = origin.offset(cx, 2, front - depth);
        level.setBlock(signPos, Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, outward), FLAGS);
        if (level.getBlockEntity(signPos) instanceof SignBlockEntity sign) {
            sign.updateText(text -> text.setMessage(1, Component.translatable(work.signKey)), true);
        }

        if (work == CityPlan.Workplace.BANK) {
            BlockState atm = EconomyBlocks.ATM_BLOCK.get().defaultBlockState().setValue(ATMBlock.FACING, outward);
            set(cx + 3, 0, front + 5 * depth, atm.setValue(ATMBlock.HALF, ATMBlock.DoubleBlockHalf.LOWER));
            set(cx + 3, 1, front + 5 * depth, atm.setValue(ATMBlock.HALF, ATMBlock.DoubleBlockHalf.UPPER));
        } else if (work == CityPlan.Workplace.PRISON) {
            buildCells(cx, front, depth);
        }
    }

    /** Two cells behind iron bars in the back half of the prison. */
    private void buildCells(int cx, int front, int depth) {
        int barsZ = front + 2 * depth;
        fill(cx - 3, 0, barsZ, cx + 3, 3, barsZ, Blocks.IRON_BARS);
        fill(cx, 0, barsZ + depth, cx, 3, front + 5 * depth, Blocks.IRON_BARS);
        // Bars only join their neighbours through a shape update
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(cx - 3, 0, barsZ),
                origin.offset(cx + 3, 3, front + 5 * depth))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.IRON_BARS)) {
                level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), FLAGS);
            }
        }
    }

    /** Lamp posts on both sidewalks, in the gaps between the buildings. */
    private void buildStreetLamps(int streetZ) {
        for (int i = 0; i < CityPlan.SLOT_X.length - 1; i++) {
            int x = (CityPlan.SLOT_X[i] + CityPlan.SLOT_X[i + 1]) / 2;
            for (int z : new int[] {streetZ - 3, streetZ + 3}) {
                fill(x, 0, z, x, 2, z, Blocks.OAK_FENCE);
                set(x, 3, z, Blocks.LANTERN.defaultBlockState());
            }
        }
    }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        BlockState state = block.defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(x1, y1, z1), origin.offset(x2, y2, z2))) {
            level.setBlock(pos, state, FLAGS);
        }
    }

    private void set(int x, int y, int z, BlockState state) {
        level.setBlock(origin.offset(x, y, z), state, FLAGS);
    }
}
