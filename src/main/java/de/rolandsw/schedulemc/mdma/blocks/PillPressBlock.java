package de.rolandsw.schedulemc.mdma.blocks;

import de.rolandsw.schedulemc.production.machine.FeedMachineMenu;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import de.rolandsw.schedulemc.mdma.blockentity.PillPressBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class PillPressBlock extends MultiblockMachineBlock {

private static final double[][] BOXES = {
    // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
    {0.5, 0, 1, 15.5, 13.5, 15},           // Tisch
    {3.25, 13.5, 2.5, 12.75, 15.5, 13.5},  // Sockel
    {4, 15.5, 3, 12, 32, 13},              // Saeule, Stempel und Kopf
    {2.25, 19.75, 8.75, 4, 23.25, 12.25}   // Handrad
};

public PillPressBlock(Properties properties) {
    super(properties, 1, 2, 1, BOXES);
}

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new PillPressBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof PillPressBlockEntity press) {
            press.tick();
            return press.isMinigameActive();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (level.getBlockEntity(masterPos(pos, state)) instanceof PillPressBlockEntity machine && player instanceof ServerPlayer serverPlayer) {
            FeedMachineMenu.open(serverPlayer, machine);
        }
        return InteractionResult.SUCCESS;
    }


    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof PillPressBlockEntity press) {
                press.cancelMinigame();
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
