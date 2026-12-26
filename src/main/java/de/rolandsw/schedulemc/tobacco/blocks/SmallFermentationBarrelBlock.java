package de.rolandsw.schedulemc.tobacco.blocks;

import de.rolandsw.schedulemc.tobacco.blockentity.SmallFermentationBarrelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Kleines Fermentationsfass: 1x1x1 Bloecke. */
public class SmallFermentationBarrelBlock extends AbstractFermentationBarrelBlock {
    public SmallFermentationBarrelBlock(Properties properties) {
        super(properties, 1);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallFermentationBarrelBlockEntity(pos, state);
    }
}
