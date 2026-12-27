package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.wine.blockentity.SmallWinePressBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Weinpresse: 1x1x1 Bloecke. */
public class SmallWinePressBlock extends AbstractWinePressBlock {
    public SmallWinePressBlock(Properties properties) {
        super(properties, 1);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallWinePressBlockEntity(pos, state);
    }
}
