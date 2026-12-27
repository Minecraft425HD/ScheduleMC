package de.rolandsw.schedulemc.tobacco.blocks;

import de.rolandsw.schedulemc.tobacco.blockentity.MediumFermentationBarrelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Mittleres Fermentationsfass: 2x2x2 Bloecke. */
public class MediumFermentationBarrelBlock extends AbstractFermentationBarrelBlock {
    public MediumFermentationBarrelBlock(Properties properties) {
        super(properties, 2);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new MediumFermentationBarrelBlockEntity(pos, state);
    }
}
