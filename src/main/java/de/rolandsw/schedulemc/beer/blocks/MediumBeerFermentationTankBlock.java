package de.rolandsw.schedulemc.beer.blocks;

import de.rolandsw.schedulemc.beer.blockentity.MediumBeerFermentationTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Mittlerer Biergaertank: 2x3x2 Bloecke. */
public class MediumBeerFermentationTankBlock extends AbstractBeerFermentationTankBlock {
    public MediumBeerFermentationTankBlock(Properties properties) {
        super(properties, 2, 3);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new MediumBeerFermentationTankBlockEntity(pos, state);
    }
}
