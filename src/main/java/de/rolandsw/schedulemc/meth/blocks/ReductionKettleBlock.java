package de.rolandsw.schedulemc.meth.blocks;

import de.rolandsw.schedulemc.production.machine.FeedMachineMenu;
import de.rolandsw.schedulemc.meth.blockentity.ReductionKettleBlockEntity;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * ReductionKettle Block - Zweiter Schritt der Meth-Herstellung
 * ACHTUNG: Temperaturkontrolle mit Explosionsgefahr!
 */
public class ReductionKettleBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {1.5, 0, 2, 14.5, 9, 14},
        {0.25, 9, 2, 14.5, 30, 14}
    };

    public ReductionKettleBlock(Properties properties) {
        super(properties, 1, 2, 1, BOXES);
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new ReductionKettleBlockEntity(pos, state);
    }

        @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof ReductionKettleBlockEntity station) {
            station.tick();
            return station.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);

        if (level.getBlockEntity(master) instanceof ReductionKettleBlockEntity machine && player instanceof ServerPlayer serverPlayer) {
            FeedMachineMenu.open(serverPlayer, machine);
        }
        return InteractionResult.SUCCESS;
    }


    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof ReductionKettleBlockEntity kettle) {
                kettle.clearActivePlayer();
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
