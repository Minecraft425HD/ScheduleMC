package de.rolandsw.schedulemc.coca.blocks;

import de.rolandsw.schedulemc.coca.blockentity.BigRefineryBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class BigRefineryBlock extends AbstractRefineryBlock {
    public BigRefineryBlock(Properties properties) {
        super(properties, 3);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new BigRefineryBlockEntity(pos, state);
    }
}
