package de.rolandsw.schedulemc.beer.blocks;

import de.rolandsw.schedulemc.beer.blockentity.SmallBrewKettleBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Kleiner Sudkessel: 1x1x1 Bloecke. */
public class SmallBrewKettleBlock extends AbstractBrewKettleBlock {
    public SmallBrewKettleBlock(Properties properties) {
        super(properties, 1);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallBrewKettleBlockEntity(pos, state);
    }
}
