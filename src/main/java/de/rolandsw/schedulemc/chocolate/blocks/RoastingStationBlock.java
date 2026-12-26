package de.rolandsw.schedulemc.chocolate.blocks;

import de.rolandsw.schedulemc.chocolate.blockentity.RoastingStationBlockEntity;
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

public class RoastingStationBlock extends MultiblockMachineBlock {
private static final double[][] BOXES = {
    // x0, y0, z0, x1, y1, z1 in Modellkoordinaten (2x2x2 Bloecke)
    {2.5, 0, 8.5, 29.5, 12.25, 30.5},        // Unterschrank
    {7.6, 12.25, 11, 24.4, 28, 28},          // Trommel
    {11, 28, 14, 21, 32, 24},                // Trichter
    {3, 12.25, 24.25, 8.25, 31.25, 29.75},   // Abzugsrohr
    {19.25, 2, 0.25, 28.75, 12, 9.75}        // Kuehlsieb
};

public RoastingStationBlock(Properties properties) {
    super(properties, 2, 2, 2, BOXES);
}

@Override
protected boolean hasSplitModel() {
    return true;
}

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new RoastingStationBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof RoastingStationBlockEntity roaster) {
            roaster.tick();
            return roaster.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (level.getBlockEntity(master) instanceof RoastingStationBlockEntity blockEntity && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, blockEntity, master);
        }
        return InteractionResult.SUCCESS;
    }
}
