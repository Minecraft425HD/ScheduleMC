package de.rolandsw.schedulemc.fan.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Haelt keine Daten; sie sorgt nur dafuer, dass der Ventilator ticken und sich drehen kann. */
public class FanBlockEntity extends BlockEntity {

    public FanBlockEntity(BlockPos pos, BlockState state) {
        super(FanBlocks.FAN_BLOCK_ENTITY.get(), pos, state);
    }
}
