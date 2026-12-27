package de.rolandsw.schedulemc.honey.blocks;

import de.rolandsw.schedulemc.honey.blockentity.BottlingStationBlockEntity;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Honigabfuellstation: Werkbank mit Fass, 2 Bloecke breit, 2 hoch. */
public class BottlingStationBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.5, 0, 1, 31.5, 10.5, 15},           // Werkbank
        {17, 10.5, 3, 29, 30, 15},             // Fass auf dem Bock
        {21.25, 10.5, 1.25, 24.75, 18, 3.25},  // Zapfhahn mit Glas
        {2, 10.5, 2.9, 15, 15, 6.6},           // Fertige Glaeser
        {1.5, 10.5, 9, 12.5, 21, 14.5}         // Bedienpult
    };

    public BottlingStationBlock(Properties properties) {
        super(properties, 2, 2, 1, BOXES);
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
