package de.rolandsw.schedulemc.beer.blocks;

import de.rolandsw.schedulemc.beer.blockentity.SmallConditioningTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Kleiner Lagertank: 1x1x1 Bloecke. */
public class SmallConditioningTankBlock extends AbstractConditioningTankBlock {
    public SmallConditioningTankBlock(Properties properties) {
        super(properties, 1);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallConditioningTankBlockEntity(pos, state);
    }
}
