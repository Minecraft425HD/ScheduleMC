package de.rolandsw.schedulemc.chocolate.blocks;

import de.rolandsw.schedulemc.chocolate.blockentity.SmallMoldingStationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SmallMoldingStationBlock extends AbstractMoldingStationBlock {
    public SmallMoldingStationBlock(Properties properties) {
        super(properties, 1);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallMoldingStationBlockEntity(pos, state);
    }
}
