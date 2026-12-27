package de.rolandsw.schedulemc.coca.blocks;

import de.rolandsw.schedulemc.coca.blockentity.BigExtractionVatBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class BigExtractionVatBlock extends AbstractExtractionVatBlock {
    public BigExtractionVatBlock(Properties properties) {
        super(properties, 2, 16);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new BigExtractionVatBlockEntity(pos, state);
    }
}
