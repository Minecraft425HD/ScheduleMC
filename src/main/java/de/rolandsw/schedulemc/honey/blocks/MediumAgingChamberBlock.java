package de.rolandsw.schedulemc.honey.blocks;

import de.rolandsw.schedulemc.honey.blockentity.MediumAgingChamberBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class MediumAgingChamberBlock extends AbstractAgingChamberBlock {
    public MediumAgingChamberBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MediumAgingChamberBlockEntity(pos, state);
    }
}
