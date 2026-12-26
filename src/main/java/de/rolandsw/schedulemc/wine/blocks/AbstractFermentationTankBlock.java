package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.wine.blockentity.AbstractFermentationTankBlockEntity;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import de.rolandsw.schedulemc.production.multiblock.TankShape;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Weingaertank: n x n Grundflaeche, h Bloecke hoch; das Modell ist je Block in ein Stueck geteilt. */
public abstract class AbstractFermentationTankBlock extends MultiblockMachineBlock {

    protected AbstractFermentationTankBlock(Properties properties, int size, int height) {
        super(properties, size, height, size, TankShape.boxes(size, height));
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractFermentationTankBlockEntity tank) {
            tank.tick();
            return tank.isActivelyConsuming();
        }
        return false;
    }
}
