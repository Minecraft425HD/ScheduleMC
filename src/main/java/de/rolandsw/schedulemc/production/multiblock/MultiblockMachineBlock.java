package de.rolandsw.schedulemc.production.multiblock;

import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Maschine, die mehrere Bloecke belegt. Teil 0 (vorne unten) traegt BlockEntity und Modell,
 * alle anderen Teile sind unsichtbar, haben aber Hitbox und leiten Bedienung und Abbau weiter.
 *
 * Modellkoordinaten: Vorderseite nach Norden, Breite nach +x, Hoehe nach +y, Tiefe nach +z
 * (16 Einheiten = 1 Block).
 */
public abstract class MultiblockMachineBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 26);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final int width;
    private final int height;
    private final int depth;
    private final VoxelShape[][] shapes;

    protected MultiblockMachineBlock(Properties properties, int width, int height, int depth, double[][] boxes) {
        super(properties);
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.shapes = buildShapes(boxes);
        registerDefaultState(stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(PART, 0)
            .setValue(LIT, false));
    }

    /** BlockEntity des Hauptteils. */
    protected abstract BlockEntity createMachine(BlockPos pos, BlockState state);

    /** Server-Tick der Maschine; liefert true, wenn sie gerade arbeitet. */
    protected abstract boolean tickMachine(BlockEntity machine);

    // ─── Geometrie ──────────────────────────────────────────────

    /** false: der Ein-Zustand haengt nicht an Strom und Wasser des Grundstuecks. */
    protected boolean needsPower() {
        return true;
    }

    /** true: jedes Teil rendert sein eigenes Modellstueck (noetig ab 3 Bloecken Kantenlaenge). */
    protected boolean hasSplitModel() {
        return false;
    }

    private int parts() {
        return width * height * depth;
    }

    private BlockPos partPos(BlockPos master, Direction facing, int part) {
        int x = part % width;
        int y = part / width % height;
        int z = part / (width * height);
        return master.relative(facing.getClockWise(), x).above(y).relative(facing.getOpposite(), z);
    }

    public BlockPos masterPos(BlockPos pos, BlockState state) {
        int part = state.getValue(PART);
        Direction facing = state.getValue(FACING);
        int x = part % width;
        int y = part / width % height;
        int z = part / (width * height);
        return pos.relative(facing.getClockWise(), -x).below(y).relative(facing.getOpposite(), -z);
    }

    /** Position des Hauptteils, falls dort eine Mehrblock-Maschine steht, sonst die Position selbst. */
    public static BlockPos controllerPos(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof MultiblockMachineBlock machine ? machine.masterPos(pos, state) : pos;
    }

    private VoxelShape[][] buildShapes(double[][] boxes) {
        VoxelShape[][] result = new VoxelShape[4][parts()];
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int part = 0; part < parts(); part++) {
                double cx = 16 * (part % width);
                double cy = 16 * (part / width % height);
                double cz = 16 * (part / (width * height));
                VoxelShape shape = Shapes.empty();
                for (double[] b : boxes) {
                    double x0 = Math.max(0, b[0] - cx), x1 = Math.min(16, b[3] - cx);
                    double y0 = Math.max(0, b[1] - cy), y1 = Math.min(16, b[4] - cy);
                    double z0 = Math.max(0, b[2] - cz), z1 = Math.min(16, b[5] - cz);
                    if (x0 >= x1 || y0 >= y1 || z0 >= z1) {
                        continue;
                    }
                    VoxelShape box = switch (facing) {
                        case EAST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
                        case SOUTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
                        case WEST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
                        default -> Block.box(x0, y0, z0, x1, y1, z1);
                    };
                    shape = Shapes.or(shape, box);
                }
                result[facing.get2DDataValue()][part] = shape.optimize();
            }
        }
        return result;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int part = Math.min(state.getValue(PART), parts() - 1);
        return shapes[state.getValue(FACING).get2DDataValue()][part];
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return hasSplitModel() || state.getValue(PART) == 0 ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    // ─── Platzieren ─────────────────────────────────────────────

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, LIT);
    }

    /** Richtung der Vorderseite beim Platzieren: normalerweise zum Spieler. */
    protected Direction placementFacing(BlockPlaceContext context) {
        return context.getHorizontalDirection().getOpposite();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos master = context.getClickedPos();
        BlockState state = defaultBlockState().setValue(FACING, placementFacing(context));
        for (int part = 1; part < parts(); part++) {
            BlockPos pos = partPos(master, state.getValue(FACING), part);
            if (pos.getY() >= level.getMaxBuildHeight()
                || !level.getWorldBorder().isWithinBounds(pos)
                || !level.getBlockState(pos).canBeReplaced(context)
                || !level.isUnobstructed(state.setValue(PART, part), pos, CollisionContext.empty())
                || !samePlot(master, pos)) {
                return null;
            }
        }
        return state;
    }

    /**
     * Der Grundstuecksschutz prueft nur den angeklickten Block, deshalb muessen alle Teile im selben
     * Grundstueck (und derselben Wohnung) liegen wie dieser.
     */
    private static boolean samePlot(BlockPos master, BlockPos pos) {
        PlotRegion plot = PlotManager.getPlotAt(master);
        if (PlotManager.getPlotAt(pos) != plot) {
            return false;
        }
        return plot == null || Objects.equals(plot.getSubAreaAt(master), plot.getSubAreaAt(pos));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        placeParts(level, pos, state, Block.UPDATE_ALL);
    }

    /** Setzt alle Teile ausser dem Hauptteil; auch fuer Code, der die Maschine ohne Spieler aufstellt. */
    public void placeParts(Level level, BlockPos master, BlockState state, int flags) {
        for (int part = 1; part < parts(); part++) {
            level.setBlock(partPos(master, state.getValue(FACING), part), state.setValue(PART, part), flags);
        }
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    // ─── Abbauen ────────────────────────────────────────────────

    /** Fehlt ein Teil, verschwindet auch dieser. */
    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        BlockPos master = masterPos(pos, state);
        Direction facing = state.getValue(FACING);
        for (int part = 0; part < parts(); part++) {
            if (partPos(master, facing, part).equals(neighborPos)) {
                boolean intact = neighbor.is(this)
                    && neighbor.getValue(PART) == part
                    && neighbor.getValue(FACING) == facing;
                return intact ? state : Blocks.AIR.defaultBlockState();
            }
        }
        return state;
    }

    /**
     * Abbau an einem Nebenteil: Hauptteil mit den Regeln des Spielers entfernen (genau ein Item,
     * keins im Kreativmodus). Den Inhalt droppt der MachineDropHandler.
     */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (state.getValue(PART) != 0) {
            BlockPos master = masterPos(pos, state);
            BlockState masterState = level.getBlockState(master);
            if (masterState.is(this) && masterState.getValue(PART) == 0) {
                if (!level.isClientSide && !player.isCreative() && player.hasCorrectToolForDrops(masterState)) {
                    Block.dropResources(masterState, level, master, level.getBlockEntity(master),
                        player, player.getMainHandItem());
                }
                level.setBlock(master, Blocks.AIR.defaultBlockState(),
                    Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    // ─── Bedienen und Betrieb ───────────────────────────────────

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos master = masterPos(pos, state);
        if (level.getBlockEntity(master) instanceof MenuProvider menu && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, menu, master);
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? createMachine(pos, state) : null;
    }

    /** Uebertraegt eine Eigenschaft des Hauptteils auf alle anderen Teile. */
    protected <T extends Comparable<T>> void copyToParts(Level level, BlockPos master, Property<T> property) {
        BlockState main = level.getBlockState(master);
        if (!main.is(this)) {
            return;
        }
        for (int part = 1; part < parts(); part++) {
            BlockPos pos = partPos(master, main.getValue(FACING), part);
            BlockState state = level.getBlockState(pos);
            if (state.is(this) && !state.getValue(property).equals(main.getValue(property))) {
                level.setBlock(pos, state.setValue(property, main.getValue(property)), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Bei geteilten Modellen muss jedes Teil den Ein-/Aus-Zustand tragen. */
    private void lightParts(Level level, BlockPos master, Direction facing, boolean lit) {
        for (int part = 1; part < parts(); part++) {
            BlockPos pos = partPos(master, facing, part);
            BlockState state = level.getBlockState(pos);
            if (state.is(this)) {
                level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || state.getValue(PART) != 0) {
            return null;
        }
        return (lvl, pos, current, machine) -> {
            boolean lit = tickMachine(machine) && (!needsPower() || PlotUtilityManager.areUtilitiesEnabled(pos));
            if (current.getValue(LIT) != lit) {
                lvl.setBlock(pos, current.setValue(LIT, lit), Block.UPDATE_CLIENTS);
                if (hasSplitModel()) {
                    lightParts(lvl, pos, current.getValue(FACING), lit);
                }
            }
        };
    }
}
