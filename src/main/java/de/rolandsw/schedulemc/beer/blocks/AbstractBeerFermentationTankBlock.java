package de.rolandsw.schedulemc.beer.blocks;

import de.rolandsw.schedulemc.beer.blockentity.AbstractBeerFermentationTankBlockEntity;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import de.rolandsw.schedulemc.production.multiblock.TankShape;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Biergaertank: n x n Grundflaeche, h Bloecke hoch; das Modell ist je Block in ein Stueck geteilt. */
public abstract class AbstractBeerFermentationTankBlock extends MultiblockMachineBlock {

    protected AbstractBeerFermentationTankBlock(Properties properties, int size, int height) {
        super(properties, size, height, size, TankShape.boxes(size, height));
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractBeerFermentationTankBlockEntity tank) {
            tank.tick();
            return tank.isActivelyConsuming();
        }
        return false;
    }
}
