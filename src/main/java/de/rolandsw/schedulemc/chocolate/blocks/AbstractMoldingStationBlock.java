package de.rolandsw.schedulemc.chocolate.blocks;

import de.rolandsw.schedulemc.chocolate.blockentity.AbstractMoldingStationBlockEntity;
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

public abstract class AbstractMoldingStationBlock extends MultiblockMachineBlock {
    /** @param width Breite in Bloecken; die Station ist immer 2 hoch und 1 tief. */
    protected AbstractMoldingStationBlock(Properties properties, int width) {
        super(properties, width, 2, 1, boxes(width));
    }

    /** Hitbox passend zum Modell (Modellkoordinaten, 16 je Block). */
    private static double[][] boxes(int n) {
        double w = 16.0 * n;
        return new double[][]{
            {0.25, 0, 0.75, w - 0.25, 13.75, 15},              // Tisch mit Formen
            {1.75, 20.25, 4.25, w - 1.75, 31.75, 15.25},       // Tank mit Duesen
            {0.5, 13.75, 11.75, 2.5, 29, 14.75},               // Traeger
            {w - 2.5, 13.75, 11.75, w - 0.5, 29, 14.75}
        };
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractMoldingStationBlockEntity station) {
            station.tick();
            return station.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (level.getBlockEntity(master) instanceof AbstractMoldingStationBlockEntity blockEntity && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, (net.minecraft.world.MenuProvider) blockEntity, master);
        }
        return InteractionResult.SUCCESS;
    }
}
