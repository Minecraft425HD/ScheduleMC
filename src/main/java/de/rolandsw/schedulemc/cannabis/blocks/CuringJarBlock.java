package de.rolandsw.schedulemc.cannabis.blocks;

import de.rolandsw.schedulemc.cannabis.blockentity.CuringJarBlockEntity;
import de.rolandsw.schedulemc.cannabis.menu.CuringJarMenu;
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
 * Fermentierungsglas. Die Blueten sind sichtbar, solange etwas im Glas liegt.
 */
public class CuringJarBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {3, 0, 3, 13, 13, 13},              // Glas
        {3.6, 13, 3.6, 12.4, 16, 12.4}      // Deckel
    };

    public CuringJarBlock(Properties properties) {
        super(properties, 1, 1, 1, BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new CuringJarBlockEntity(pos, state);
    }

    @Override
    protected boolean needsPower() {
        return false;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof CuringJarBlockEntity jar) {
            jar.tick();
            return jar.hasContent() || jar.hasOutput();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof CuringJarBlockEntity jar)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new CuringJarMenu.Provider(jar), jar.getBlockPos());
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CuringJarBlockEntity jar) {
            Block.popResource(level, pos, jar.getStoredItem().copy());
            Block.popResource(level, pos, jar.getOutputItem().copy());
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
