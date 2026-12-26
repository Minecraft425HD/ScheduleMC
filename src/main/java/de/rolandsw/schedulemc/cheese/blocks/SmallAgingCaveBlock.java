package de.rolandsw.schedulemc.cheese.blocks;

import de.rolandsw.schedulemc.cheese.blockentity.SmallAgingCaveBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SmallAgingCaveBlock extends AbstractAgingCaveBlock {
    public SmallAgingCaveBlock(Properties properties) {
        super(properties, 1);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallAgingCaveBlockEntity(pos, state);
    }
}
