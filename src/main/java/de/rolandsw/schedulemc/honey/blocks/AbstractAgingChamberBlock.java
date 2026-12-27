package de.rolandsw.schedulemc.honey.blocks;

import de.rolandsw.schedulemc.honey.blockentity.AbstractAgingChamberBlockEntity;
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

public abstract class AbstractAgingChamberBlock extends MultiblockMachineBlock {
    /** @param width Breite in Bloecken; der Schrank ist immer 2 hoch und 1 tief. */
    protected AbstractAgingChamberBlock(Properties properties, int width) {
        super(properties, width, 2, 1, new double[][]{{0.25, 0, 0.75, 16 * width - 0.25, 31.75, 15.25}});
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractAgingChamberBlockEntity station) {
            station.tick();
            return station.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (level.getBlockEntity(master) instanceof AbstractAgingChamberBlockEntity chamber && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, (net.minecraft.world.MenuProvider) chamber, master);
        }
        return InteractionResult.SUCCESS;
    }
}
