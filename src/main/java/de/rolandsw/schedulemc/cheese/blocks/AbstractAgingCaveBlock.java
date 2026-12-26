package de.rolandsw.schedulemc.cheese.blocks;

import de.rolandsw.schedulemc.cheese.blockentity.AbstractAgingCaveBlockEntity;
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

/** Shared by the three sizes; each size only creates its block entity. */
public abstract class AbstractAgingCaveBlock extends MultiblockMachineBlock {
    /** @param width Breite in Bloecken; der Schrank ist immer 2 hoch und 1 tief. */
    protected AbstractAgingCaveBlock(Properties properties, int width) {
        super(properties, width, 2, 1, new double[][]{{0, 0, 0, 16 * width, 31.5, 16}});
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractAgingCaveBlockEntity station) {
            station.tick();
            return station.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (level.getBlockEntity(master) instanceof AbstractAgingCaveBlockEntity cave && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, (net.minecraft.world.MenuProvider) cave, master);
        }
        return InteractionResult.SUCCESS;
    }
}
