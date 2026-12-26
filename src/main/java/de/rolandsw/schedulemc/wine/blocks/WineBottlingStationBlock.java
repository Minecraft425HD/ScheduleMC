package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.wine.blockentity.WineBottlingStationBlockEntity;
import de.rolandsw.schedulemc.production.multiblock.BottlingShape;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Weinabfuellstation: 2 Bloecke breit, 2 hoch. */
public class WineBottlingStationBlock extends MultiblockMachineBlock {

    public WineBottlingStationBlock(Properties properties) {
        super(properties, 2, 2, 1, BottlingShape.BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new WineBottlingStationBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof WineBottlingStationBlockEntity station) {
            station.tick();
            return station.isActivelyConsuming();
        }
        return false;
    }
}
