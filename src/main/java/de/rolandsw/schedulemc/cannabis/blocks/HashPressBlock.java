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
 * Hash-Presse - presst Trim zu Haschisch. Blockpresse, 1 Block breit, 2 hoch.
 */
public class HashPressBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.25, 0, 1.25, 15.75, 2.75, 14.75},   // Sockel
        {0.75, 2.5, 2.25, 15.25, 10.5, 13.5},  // Holzkasten
        {3.5, 10.25, 2.75, 12.5, 16.5, 12},    // Pressgehaeuse
        {3.5, 16.5, 4, 12.5, 25.75, 12},       // Pressplatte und Kopf
        {13, 10.25, 6, 15.5, 21, 9.5},         // Rohr mit Ventil
        {0.5, 10.25, 6, 4, 25, 10}             // Rohr zum Kopf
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
