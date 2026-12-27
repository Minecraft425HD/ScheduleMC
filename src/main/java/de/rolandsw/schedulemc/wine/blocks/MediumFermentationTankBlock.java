package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.wine.blockentity.MediumFermentationTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Mittlerer Weingaertank: 2x3x2 Bloecke. */
public class MediumFermentationTankBlock extends AbstractFermentationTankBlock {
    public MediumFermentationTankBlock(Properties properties) {
        super(properties, 2, 3);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new MediumFermentationTankBlockEntity(pos, state);
    }
}
