package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.wine.blockentity.LargeFermentationTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Grosser Weingaertank: 3x3x3 Bloecke. */
public class LargeFermentationTankBlock extends AbstractFermentationTankBlock {
    public LargeFermentationTankBlock(Properties properties) {
        super(properties, 3, 3);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new LargeFermentationTankBlockEntity(pos, state);
    }
}
