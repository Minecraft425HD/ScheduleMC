package de.rolandsw.schedulemc.tobacco.blocks;

import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import de.rolandsw.schedulemc.tobacco.blockentity.MediumPackagingTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/** Mittlerer Packtisch: 2x2x1 Bloecke. Leuchtet, solange etwas auf dem Tisch liegt. */
public class MediumPackagingTableBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.25, 0, 0.75, 31.75, 15, 15.25},
        {1, 15, 2, 31, 27, 14.5}
    };

    public MediumPackagingTableBlock(Properties properties) {
        super(properties, 2, 2, 1, BOXES);
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new MediumPackagingTableBlockEntity(pos, state);
    }

    @Override
    protected boolean needsPower() {
        return false; // Handarbeit
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        return machine instanceof MediumPackagingTableBlockEntity table && table.isInUse();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (level.getBlockEntity(master) instanceof MediumPackagingTableBlockEntity table && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, table, master);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MediumPackagingTableBlockEntity table) {
            table.drops();
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
