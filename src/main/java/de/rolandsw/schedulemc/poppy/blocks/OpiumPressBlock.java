package de.rolandsw.schedulemc.poppy.blocks;

import de.rolandsw.schedulemc.poppy.blockentity.OpiumPressBlockEntity;
import de.rolandsw.schedulemc.poppy.menu.OpiumPressMenu;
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

/** Opium-Presse: presst Mohnbrocken zu Rohopium. 1 Block breit, 2 hoch. */
public class OpiumPressBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.25, 0, 0.75, 15.75, 13, 15.25},   // Gestell mit Platte
        {10.5, 13, 8, 14.5, 31.75, 12.5},    // Staender
        {1.75, 25.25, 6.75, 11, 30, 11.25},  // Ausleger und Buchse
        {1.75, 13, 3, 10.5, 15.25, 13},      // Schale
        {3.85, 15, 5.85, 8.65, 25.25, 10.65} // Spindel mit Stempel
    };

    public OpiumPressBlock(Properties properties) {
        super(properties, 1, 2, 1, BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new OpiumPressBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof OpiumPressBlockEntity presse) {
            presse.tick();
            return presse.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (!(level.getBlockEntity(master) instanceof OpiumPressBlockEntity press)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new OpiumPressMenu.Provider(press), buf -> buf.writeBlockPos(master));
        }
        return InteractionResult.SUCCESS;
    }
}
