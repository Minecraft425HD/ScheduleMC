package de.rolandsw.schedulemc.coca.blocks;

import de.rolandsw.schedulemc.coca.blockentity.SmallRefineryBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SmallRefineryBlock extends AbstractRefineryBlock {
    public SmallRefineryBlock(Properties properties) {
        super(properties, 1);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallRefineryBlockEntity(pos, state);
    }
}
