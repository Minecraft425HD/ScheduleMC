package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.wine.blockentity.MediumAgingBarrelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Mittleres Reifefass: 2x2x2 Bloecke. */
public class MediumAgingBarrelBlock extends AbstractAgingBarrelBlock {
    public MediumAgingBarrelBlock(Properties properties) {
        super(properties, 2);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new MediumAgingBarrelBlockEntity(pos, state);
    }
}
