package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.wine.blockentity.LargeAgingBarrelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Grosses Reifefass: 3x3x3 Bloecke. */
public class LargeAgingBarrelBlock extends AbstractAgingBarrelBlock {
    public LargeAgingBarrelBlock(Properties properties) {
        super(properties, 3);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new LargeAgingBarrelBlockEntity(pos, state);
    }
}
