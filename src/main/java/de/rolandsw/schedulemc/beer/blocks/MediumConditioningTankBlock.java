package de.rolandsw.schedulemc.beer.blocks;

import de.rolandsw.schedulemc.beer.blockentity.MediumConditioningTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Mittlerer Lagertank: 2x2x2 Bloecke. */
public class MediumConditioningTankBlock extends AbstractConditioningTankBlock {
    public MediumConditioningTankBlock(Properties properties) {
        super(properties, 2);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new MediumConditioningTankBlockEntity(pos, state);
    }
}
