package de.rolandsw.schedulemc.beer.blocks;

import de.rolandsw.schedulemc.beer.blockentity.BottlingStationBlockEntity;
import de.rolandsw.schedulemc.production.multiblock.BottlingShape;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Bierabfuellstation: 2 Bloecke breit, 2 hoch. */
public class BottlingStationBlock extends MultiblockMachineBlock {

    public BottlingStationBlock(Properties properties) {
        super(properties, 2, 2, 1, BottlingShape.BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new BottlingStationBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof BottlingStationBlockEntity station) {
            station.tick();
            return station.isActivelyConsuming();
        }
        return false;
    }
}
