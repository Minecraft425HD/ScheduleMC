package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.wine.blockentity.LargeWinePressBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Weinpresse: 3x3x3 Bloecke. */
public class LargeWinePressBlock extends AbstractWinePressBlock {
    public LargeWinePressBlock(Properties properties) {
        super(properties, 3);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new LargeWinePressBlockEntity(pos, state);
    }
}
