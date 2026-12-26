package de.rolandsw.schedulemc.poppy.blocks;

import de.rolandsw.schedulemc.poppy.blockentity.CookingStationBlockEntity;
import de.rolandsw.schedulemc.poppy.menu.CookingStationMenu;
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

/** Kochstation (Mohn): 2 Bloecke breit, 2 hoch. */
public class CookingStationBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0, 0, 1, 32, 15, 15},               // Tisch
        {21, 15, 3.5, 30.5, 28.75, 12.5},    // Kochplatte mit Rundkolben
        {13.75, 15, 9.5, 20.25, 32, 13},     // Stativ mit Buerette
        {6, 15, 3.25, 15, 26.75, 11.75},     // Kegelkolben
        {0.85, 15, 4.85, 7.15, 23.25, 11.15} // Becherglas
    };

    public CookingStationBlock(Properties properties) {
        super(properties, 2, 2, 1, BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new CookingStationBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof CookingStationBlockEntity station) {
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
        if (!(level.getBlockEntity(master) instanceof CookingStationBlockEntity station)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new CookingStationMenu.Provider(station), buf -> buf.writeBlockPos(master));
        }
        return InteractionResult.SUCCESS;
    }
}
