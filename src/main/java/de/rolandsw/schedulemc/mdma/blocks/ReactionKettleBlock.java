package de.rolandsw.schedulemc.mdma.blocks;

import de.rolandsw.schedulemc.production.machine.FeedMachineMenu;
import net.minecraft.server.level.ServerPlayer;
import de.rolandsw.schedulemc.mdma.blockentity.ReactionKettleBlockEntity;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class ReactionKettleBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {1.25, 0, 1.25, 15.5, 32, 14.75}
    };

    public ReactionKettleBlock(Properties properties) {
        super(properties, 1, 2, 1, BOXES);
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new ReactionKettleBlockEntity(pos, state);
    }

        @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof ReactionKettleBlockEntity station) {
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

        if (level.getBlockEntity(master) instanceof ReactionKettleBlockEntity machine && player instanceof ServerPlayer serverPlayer) {
            FeedMachineMenu.open(serverPlayer, machine);
        }
        return InteractionResult.SUCCESS;
    }
}
