package de.rolandsw.schedulemc.chocolate.blocks;

import de.rolandsw.schedulemc.chocolate.blockentity.LargeConchingMachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class LargeConchingMachineBlock extends AbstractConchingMachineBlock {
    public LargeConchingMachineBlock(Properties properties) {
        super(properties, 3);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new LargeConchingMachineBlockEntity(pos, state);
    }
}
