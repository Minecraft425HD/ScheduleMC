package de.rolandsw.schedulemc.beer.blocks;

import de.rolandsw.schedulemc.beer.blockentity.LargeBeerFermentationTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Grosser Biergaertank: 3x3x3 Bloecke. */
public class LargeBeerFermentationTankBlock extends AbstractBeerFermentationTankBlock {
    public LargeBeerFermentationTankBlock(Properties properties) {
        super(properties, 3, 3);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new LargeBeerFermentationTankBlockEntity(pos, state);
    }
}
