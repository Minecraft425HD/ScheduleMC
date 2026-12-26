package de.rolandsw.schedulemc.cheese.blocks;

import de.rolandsw.schedulemc.cheese.blockentity.LargeCheesePressBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class LargeCheesePressBlock extends AbstractCheesePressBlock {
    public LargeCheesePressBlock(Properties properties) {
        super(properties, 3);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new LargeCheesePressBlockEntity(pos, state);
    }
}
