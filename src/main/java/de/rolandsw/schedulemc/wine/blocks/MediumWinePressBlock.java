package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.wine.blockentity.MediumWinePressBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Weinpresse: 2x2x2 Bloecke. */
public class MediumWinePressBlock extends AbstractWinePressBlock {
    public MediumWinePressBlock(Properties properties) {
        super(properties, 2);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new MediumWinePressBlockEntity(pos, state);
    }
}
