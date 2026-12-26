package de.rolandsw.schedulemc.meth.blocks;

import de.rolandsw.schedulemc.meth.blockentity.CrystallizerBlockEntity;
import de.rolandsw.schedulemc.production.machine.FeedMachineMenu;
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

/**
 * Crystallizer Block - Dritter Schritt der Meth-Herstellung
 * Wandelt Roh-Meth in Kristall-Meth (feucht) um
 */
public class CrystallizerBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {1.25, 2.75, 1.25, 14.75, 16, 14.75},  // Schrank
        {2, 0, 2, 4.5, 2.75, 4.5},             // Rollfuesse
        {11.5, 0, 2, 14, 2.75, 4.5},
        {2, 0, 11.5, 4.5, 2.75, 14},
        {11.5, 0, 11.5, 14, 2.75, 14},
        {0, 9.25, 6.5, 1.25, 11.75, 9}         // Ventil
    };

    public CrystallizerBlock(Properties properties) {
        super(properties, 1, 1, 1, BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new CrystallizerBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof CrystallizerBlockEntity crystal) {
            crystal.tick();
            return crystal.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (level.getBlockEntity(pos) instanceof CrystallizerBlockEntity machine && player instanceof ServerPlayer serverPlayer) {
            FeedMachineMenu.open(serverPlayer, machine);
        }
        return InteractionResult.SUCCESS;
    }
}
