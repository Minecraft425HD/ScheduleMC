package de.rolandsw.schedulemc.coca.blocks;

import de.rolandsw.schedulemc.coca.blockentity.SmallExtractionVatBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SmallExtractionVatBlock extends AbstractExtractionVatBlock {
    public SmallExtractionVatBlock(Properties properties) {
        super(properties, 1, 10);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallExtractionVatBlockEntity(pos, state);
    }
}
