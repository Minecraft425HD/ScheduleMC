package de.rolandsw.schedulemc.coca.blocks;

import de.rolandsw.schedulemc.coca.blockentity.AbstractRefineryBlockEntity;
import de.rolandsw.schedulemc.coca.menu.RefineryMenu;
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
public abstract class AbstractRefineryBlock extends MultiblockMachineBlock {

    /** @param width Breite in Bloecken; die Raffinerie ist immer 2 hoch und 1 tief. */
    protected AbstractRefineryBlock(Properties properties, int width) {
        super(properties, width, 2, 1, new double[][]{
                {0.25, 0, 1, 16 * width - 0.25, 9.25, 15},
                {0.75, 9.25, 3, 16 * width - 0.75, 30, 13.5}});
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

        @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractRefineryBlockEntity station) {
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
        BlockEntity be = level.getBlockEntity(master);
        if (!(be instanceof AbstractRefineryBlockEntity refineryBE)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new RefineryMenu.Provider(refineryBE), buf -> buf.writeBlockPos(master));
        }
        return InteractionResult.SUCCESS;
    }


}
