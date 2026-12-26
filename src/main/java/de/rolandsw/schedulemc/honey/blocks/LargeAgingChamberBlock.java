package de.rolandsw.schedulemc.honey.blocks;

import de.rolandsw.schedulemc.honey.blockentity.LargeAgingChamberBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class LargeAgingChamberBlock extends AbstractAgingChamberBlock {
    public LargeAgingChamberBlock(Properties properties) {
        super(properties, 3);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new LargeAgingChamberBlockEntity(pos, state);
    }
}
