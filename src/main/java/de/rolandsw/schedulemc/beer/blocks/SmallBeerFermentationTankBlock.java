package de.rolandsw.schedulemc.beer.blocks;

import de.rolandsw.schedulemc.beer.blockentity.SmallBeerFermentationTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Kleiner Biergaertank: 1x2x1 Bloecke. */
public class SmallBeerFermentationTankBlock extends AbstractBeerFermentationTankBlock {
    public SmallBeerFermentationTankBlock(Properties properties) {
        super(properties, 1, 2);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallBeerFermentationTankBlockEntity(pos, state);
    }
}
