package de.rolandsw.schedulemc.lsd.blocks;

import de.rolandsw.schedulemc.lsd.blockentity.FermentationTankBlockEntity;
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

/** Fermentationstank (LSD), Edelstahltank, 1 Block breit, 2 hoch. */
public class FermentationTankBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {2.25, 0, 2.25, 13.75, 4, 13.75},        // Beine
        {1.75, 4, 1.75, 14.25, 22, 14.25},       // Mantel
        {0.75, 21.5, 0.75, 15.25, 23.5, 15.25},  // Flansch
        {2.5, 23.5, 2.5, 13.5, 28, 13.5},        // Kuppel
        {6, 28, 6, 10, 31.25, 10},               // Ventil
        {4.75, 11, 0.5, 11.25, 18.25, 2.25}      // Anzeige
    };

    public FermentationTankBlock(Properties properties) {
        super(properties, 1, 2, 1, BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new FermentationTankBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof FermentationTankBlockEntity tank) {
            tank.tick();
            return tank.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (level.getBlockEntity(masterPos(pos, state)) instanceof FermentationTankBlockEntity machine && player instanceof ServerPlayer serverPlayer) {
            FeedMachineMenu.open(serverPlayer, machine);
        }
        return InteractionResult.SUCCESS;
    }
}
