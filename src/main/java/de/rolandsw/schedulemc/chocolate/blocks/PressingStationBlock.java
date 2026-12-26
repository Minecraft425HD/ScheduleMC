package de.rolandsw.schedulemc.chocolate.blocks;

import de.rolandsw.schedulemc.chocolate.blockentity.PressingStationBlockEntity;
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
import net.minecraftforge.network.NetworkHooks;

public class PressingStationBlock extends MultiblockMachineBlock {
    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.5, 0, 1, 31.5, 3, 15},
        {12, 3, 4.5, 31, 31.5, 12.5},
        {1, 3, 3, 11, 23, 13.5},
        {18.5, 3, 0.5, 24.5, 10.75, 4.5},
    };

    public PressingStationBlock(Properties properties) {
        super(properties, 2, 2, 1, BOXES);
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new PressingStationBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof PressingStationBlockEntity station) {
            station.tick();
            return station.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (level.getBlockEntity(master) instanceof PressingStationBlockEntity blockEntity && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, blockEntity, master);
        }
        return InteractionResult.SUCCESS;
    }
}
