package de.rolandsw.schedulemc.lsd.blocks;

import de.rolandsw.schedulemc.lsd.blockentity.DistillationApparatusBlockEntity;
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

/** Destillationsapparat (LSD), 1 Block breit, 2 hoch. */
public class DistillationApparatusBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.25, 0, 1, 15.75, 12.75, 15},          // Tisch
        {7.25, 12.75, 3.7, 14.75, 20, 12},       // Heizgeraet
        {8.4, 20, 5.4, 13.6, 27.25, 10.6},       // Siedesaeule
        {0.8, 12.75, 4.8, 7.2, 19, 11.2},        // Kolben
        {2.4, 19, 6.2, 5.6, 23.25, 9.8},         // Kolbenhals
        {0.25, 23.25, 6.3, 5.7, 32, 9.7}         // Kuehler
    };

    public DistillationApparatusBlock(Properties properties) {
        super(properties, 1, 2, 1, BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new DistillationApparatusBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof DistillationApparatusBlockEntity apparatus) {
            apparatus.tick();
            return apparatus.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (level.getBlockEntity(masterPos(pos, state)) instanceof DistillationApparatusBlockEntity machine && player instanceof ServerPlayer serverPlayer) {
            FeedMachineMenu.open(serverPlayer, machine);
        }
        return InteractionResult.SUCCESS;
    }
}
