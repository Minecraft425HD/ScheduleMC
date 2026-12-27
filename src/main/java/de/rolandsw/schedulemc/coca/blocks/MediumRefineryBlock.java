package de.rolandsw.schedulemc.coca.blocks;

import de.rolandsw.schedulemc.coca.blockentity.MediumRefineryBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class MediumRefineryBlock extends AbstractRefineryBlock {
    public MediumRefineryBlock(Properties properties) {
        super(properties, 2);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new MediumRefineryBlockEntity(pos, state);
    }
}
