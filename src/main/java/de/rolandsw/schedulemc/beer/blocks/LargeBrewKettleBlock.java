package de.rolandsw.schedulemc.beer.blocks;

import de.rolandsw.schedulemc.beer.blockentity.LargeBrewKettleBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Grosser Sudkessel: 3x3x3 Bloecke. */
public class LargeBrewKettleBlock extends AbstractBrewKettleBlock {
    public LargeBrewKettleBlock(Properties properties) {
        super(properties, 3);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new LargeBrewKettleBlockEntity(pos, state);
    }
}
