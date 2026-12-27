package de.rolandsw.schedulemc.cheese.blocks;

import de.rolandsw.schedulemc.cheese.blockentity.PasteurizationStationBlockEntity;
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

/**
 * Pasteurisierungsstation - Erhitzt Milch zur Keimtotung
 */
public class PasteurizationStationBlock extends MultiblockMachineBlock {
    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {1, 0, 1.5, 31, 2.5, 14.5},
        {15, 2.5, 1, 29, 27, 15},
        {1, 2.5, 2.5, 11.5, 20, 13.5},
        {5, 27, 6.75, 22, 30, 9.25}
    };

    public PasteurizationStationBlock(Properties properties) {
        super(properties, 2, 2, 1, BOXES);
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new PasteurizationStationBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof PasteurizationStationBlockEntity station) {
            station.tick();
            return station.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (level.getBlockEntity(master) instanceof PasteurizationStationBlockEntity station && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, station, master);
        }
        return InteractionResult.SUCCESS;
    }
}
