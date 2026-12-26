package de.rolandsw.schedulemc.chocolate.blocks;

import de.rolandsw.schedulemc.chocolate.blockentity.EnrobingMachineBlockEntity;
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

public class EnrobingMachineBlock extends MultiblockMachineBlock {
    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0, 0, 1.5, 31.5, 11.25, 14.75},
        {6.5, 21.5, 3, 25.5, 32, 15.25},
        {8, 11.25, 13, 23.5, 22, 14.75},
    };

    public EnrobingMachineBlock(Properties properties) {
        super(properties, 2, 2, 1, BOXES);
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new EnrobingMachineBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof EnrobingMachineBlockEntity station) {
            station.tick();
            return station.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (level.getBlockEntity(master) instanceof EnrobingMachineBlockEntity blockEntity && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, blockEntity, master);
        }
        return InteractionResult.SUCCESS;
    }
}
