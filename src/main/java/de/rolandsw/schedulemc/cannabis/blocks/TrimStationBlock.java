package de.rolandsw.schedulemc.cannabis.blocks;

import de.rolandsw.schedulemc.cannabis.blockentity.TrimStationBlockEntity;
import de.rolandsw.schedulemc.cannabis.menu.TrimStationMenu;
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
 * Trimm-Station – GUI öffnet immer bei Rechtsklick mit leerer Hand.
 * Buds werden direkt aus dem Spieler-Inventar verarbeitet.
 */
public class TrimStationBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.25, 0, 0.75, 31.75, 15, 15.25},
        {2, 15, 3, 30, 27, 15}
    };

    public TrimStationBlock(Properties properties) {
        super(properties, 2, 2, 1, BOXES);
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new TrimStationBlockEntity(pos, state);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TrimStationBlockEntity station) {
            net.minecraft.world.level.block.Block.popResource(level, pos, station.extractInputItem());
            net.minecraft.world.level.block.Block.popResource(level, pos, station.extractOutputTrimmedBud());
            net.minecraft.world.level.block.Block.popResource(level, pos, station.extractOutputTrim());
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

        @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof TrimStationBlockEntity station) {
            return station.hasInput();
        }
        return false;
    }

    @Override
    protected boolean needsPower() {
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (!(level.getBlockEntity(master) instanceof TrimStationBlockEntity station)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new TrimStationMenu.Provider(station), master);
        }
        return InteractionResult.CONSUME;
    }
}
