package de.rolandsw.schedulemc.chocolate.blocks;

import de.rolandsw.schedulemc.chocolate.blockentity.LargeMoldingStationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class LargeMoldingStationBlock extends AbstractMoldingStationBlock {
    public LargeMoldingStationBlock(Properties properties) {
        super(properties, 3);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new LargeMoldingStationBlockEntity(pos, state);
    }
}
