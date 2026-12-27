package de.rolandsw.schedulemc.beer.blocks;

import de.rolandsw.schedulemc.beer.blockentity.MediumBrewKettleBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Mittlerer Sudkessel: 2x2x2 Bloecke. */
public class MediumBrewKettleBlock extends AbstractBrewKettleBlock {
    public MediumBrewKettleBlock(Properties properties) {
        super(properties, 2);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new MediumBrewKettleBlockEntity(pos, state);
    }
}
