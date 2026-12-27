package de.rolandsw.schedulemc.meth.blocks;

import de.rolandsw.schedulemc.production.machine.FeedMachineMenu;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.server.level.ServerPlayer;
import de.rolandsw.schedulemc.meth.blockentity.VacuumDryerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Vakuum-Trockner Block - Vierter und letzter Schritt der Meth-Herstellung
 * Trocknet Kristall-Meth (feucht) zu fertigem Meth
 */
public class VacuumDryerBlock extends MultiblockMachineBlock {

private static final double[][] BOXES = {
    // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
    {1.25, 0, 1.25, 14.75, 16, 15.25}
};

public VacuumDryerBlock(Properties properties) {
    super(properties, 1, 1, 1, BOXES);
}

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new VacuumDryerBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof VacuumDryerBlockEntity dryer) {
            dryer.tick();
            return dryer.isActive();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (level.getBlockEntity(pos) instanceof VacuumDryerBlockEntity machine && player instanceof ServerPlayer serverPlayer) {
            FeedMachineMenu.open(serverPlayer, machine);
        }
        return InteractionResult.SUCCESS;
    }
}
