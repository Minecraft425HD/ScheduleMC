package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.wine.blockentity.SmallFermentationTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Kleiner Weingaertank: 1x2x1 Bloecke. */
public class SmallFermentationTankBlock extends AbstractFermentationTankBlock {
    public SmallFermentationTankBlock(Properties properties) {
        super(properties, 1, 2);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallFermentationTankBlockEntity(pos, state);
    }
}
