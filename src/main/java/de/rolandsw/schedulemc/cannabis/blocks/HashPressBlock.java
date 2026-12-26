package de.rolandsw.schedulemc.cannabis.blocks;

import de.rolandsw.schedulemc.cannabis.blockentity.HashPressBlockEntity;
import de.rolandsw.schedulemc.cannabis.menu.HashPressMenu;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Hash-Presse - presst Trim zu Haschisch. Hydraulikpresse, 1 Block breit, 2 hoch.
 */
public class HashPressBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {1.75, 0, 2, 15.75, 4.25, 14},        // Fuesse und Grundplatten
        {4.75, 4.25, 3.75, 12.75, 10, 12},    // Pressform
        {12.2, 4.25, 6.6, 15, 26.5, 9.4},     // Saeulen
        {2.5, 4.25, 6.6, 5.3, 26.5, 9.4},
        {6, 9.5, 5.2, 11.6, 26.5, 10.8},      // Stempel und Zylinder
        {2.25, 26.5, 4.75, 15.25, 32, 11.25}, // Querhaupt
        {0, 6.75, 6.75, 4.75, 19.25, 9.25}    // Handhebel
    };

    public HashPressBlock(Properties properties) {
        super(properties, 1, 2, 1, BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new HashPressBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof HashPressBlockEntity press) {
            press.tick();
            return press.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (!(level.getBlockEntity(master) instanceof HashPressBlockEntity press)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new HashPressMenu.Provider(press), master);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof HashPressBlockEntity press) {
            Block.popResource(level, pos, press.getOutputItem().copy());
            Block.popResource(level, pos, press.getInputDisplayItem());
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
