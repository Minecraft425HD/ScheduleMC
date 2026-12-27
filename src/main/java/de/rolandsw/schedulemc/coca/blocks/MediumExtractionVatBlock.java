package de.rolandsw.schedulemc.coca.blocks;

import de.rolandsw.schedulemc.coca.blockentity.MediumExtractionVatBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class MediumExtractionVatBlock extends AbstractExtractionVatBlock {
    public MediumExtractionVatBlock(Properties properties) {
        super(properties, 1, 16);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new MediumExtractionVatBlockEntity(pos, state);
    }
}
