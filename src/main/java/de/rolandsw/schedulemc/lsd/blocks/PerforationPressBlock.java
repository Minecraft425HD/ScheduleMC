package de.rolandsw.schedulemc.lsd.blocks;

import de.rolandsw.schedulemc.production.machine.FeedMachineMenu;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.server.level.ServerPlayer;
import de.rolandsw.schedulemc.lsd.blockentity.PerforationPressBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class PerforationPressBlock extends MultiblockMachineBlock {

private static final double[][] BOXES = {
    // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
    {0.85, 0, 2.5, 15.15, 9, 13.5},       // Gestell
    {0.65, 9, 1, 15.35, 12.4, 14},        // Tisch
    {1.6, 12.4, 4.5, 14.4, 22.2, 13},     // Gehaeuse
    {2.1, 22.2, 5.2, 13.9, 32, 12.2}      // Stempel und Motorkopf
};

public PerforationPressBlock(Properties properties) {
    super(properties, 1, 2, 1, BOXES);
}

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new PerforationPressBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof PerforationPressBlockEntity press) {
            press.tick();
            return press.isPressing();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (level.getBlockEntity(masterPos(pos, state)) instanceof PerforationPressBlockEntity machine && player instanceof ServerPlayer serverPlayer) {
            FeedMachineMenu.open(serverPlayer, machine);
        }
        return InteractionResult.SUCCESS;
    }
}
