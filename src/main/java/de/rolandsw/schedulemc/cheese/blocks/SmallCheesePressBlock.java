package de.rolandsw.schedulemc.cheese.blocks;

import de.rolandsw.schedulemc.cheese.blockentity.SmallCheesePressBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SmallCheesePressBlock extends AbstractCheesePressBlock {
    public SmallCheesePressBlock(Properties properties) {
        super(properties, 1);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallCheesePressBlockEntity(pos, state);
    }
}
