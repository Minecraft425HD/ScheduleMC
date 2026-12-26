package de.rolandsw.schedulemc.chocolate.blocks;

import de.rolandsw.schedulemc.chocolate.blockentity.MediumConchingMachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class MediumConchingMachineBlock extends AbstractConchingMachineBlock {
    public MediumConchingMachineBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MediumConchingMachineBlockEntity(pos, state);
    }
}
