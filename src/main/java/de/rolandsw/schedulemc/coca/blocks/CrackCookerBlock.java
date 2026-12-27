package de.rolandsw.schedulemc.coca.blocks;

import de.rolandsw.schedulemc.coca.blockentity.CrackCookerBlockEntity;
import de.rolandsw.schedulemc.coca.menu.CrackCookerMenu;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Crack-Kocher - Kocht Kokain zu Crack
 * Mit Timing-Minigame!
 */
public class CrackCookerBlock extends MultiblockMachineBlock {

private static final double[][] BOXES = {
    // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
    {0.25, 0, 1, 31.75, 10.5, 15},          // Tisch
    {16.25, 10.5, 3, 27.25, 15.25, 13},     // Kochplatte
    {4.75, 10.5, 4.5, 11.75, 15.75, 11.5}   // Topf
};

public CrackCookerBlock(Properties properties) {
    super(properties, 2, 1, 1, BOXES);
}

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new CrackCookerBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof CrackCookerBlockEntity cooker) {
            cooker.tick();
            return cooker.isMinigameActive();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        BlockEntity be = level.getBlockEntity(master);
        if (!(be instanceof CrackCookerBlockEntity cooker)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new CrackCookerMenu.Provider(cooker), buf -> buf.writeBlockPos(master));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof CrackCookerBlockEntity cooker && cooker.hasOutput()) {
                ItemStack crack = cooker.extractCrack();
                if (!crack.isEmpty()) {
                    Block.popResource(level, pos, crack);
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
