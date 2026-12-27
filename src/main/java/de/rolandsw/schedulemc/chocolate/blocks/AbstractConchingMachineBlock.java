package de.rolandsw.schedulemc.chocolate.blocks;

import de.rolandsw.schedulemc.chocolate.blockentity.AbstractConchingMachineBlockEntity;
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

public abstract class AbstractConchingMachineBlock extends MultiblockMachineBlock {
    protected AbstractConchingMachineBlock(Properties properties, int size) {
        super(properties, size, size, size, boxes(size));
    }

    /** Hitbox passend zum Modell (Modellkoordinaten, 16 je Block). */
    private static double[][] boxes(int n) {
        double[][] one = {
            {0.75, 0, 0.75, 15.25, 5.6, 15.25},
            {1.5, 5.6, 1.5, 14.5, 11.7, 14.5},
            {0.25, 11.7, 6.5, 15.75, 14.4, 9.5},
            {5.5, 14.4, 5.5, 10.5, 16, 10.5},
        };
        for (double[] box : one) {
            for (int i = 0; i < box.length; i++) {
                box[i] *= n;
            }
        }
        return one;
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractConchingMachineBlockEntity station) {
            station.tick();
            return station.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (level.getBlockEntity(master) instanceof AbstractConchingMachineBlockEntity blockEntity && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, (net.minecraft.world.MenuProvider) blockEntity, master);
        }
        return InteractionResult.SUCCESS;
    }
}
