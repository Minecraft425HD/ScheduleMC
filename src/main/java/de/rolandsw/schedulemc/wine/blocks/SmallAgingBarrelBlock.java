package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.wine.blockentity.SmallAgingBarrelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Kleines Reifefass: 1x1x1 Bloecke. */
public class SmallAgingBarrelBlock extends AbstractAgingBarrelBlock {
    public SmallAgingBarrelBlock(Properties properties) {
        super(properties, 1);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallAgingBarrelBlockEntity(pos, state);
    }
}
