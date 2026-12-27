package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.wine.blockentity.CrushingStationBlockEntity;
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

public class CrushingStationBlock extends MultiblockMachineBlock {
    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {1, 0, 1, 15, 9, 15},
        {0.5, 9, 1.5, 15.5, 32, 14.5}
    };

    public CrushingStationBlock(Properties properties) {
        super(properties, 1, 2, 1, BOXES);
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new CrushingStationBlockEntity(pos, state);
    }

        @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof CrushingStationBlockEntity station) {
            station.tick();
            return station.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (level.getBlockEntity(master) instanceof CrushingStationBlockEntity crushingStation && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, crushingStation, master);
        }
        return InteractionResult.SUCCESS;
    }
}
