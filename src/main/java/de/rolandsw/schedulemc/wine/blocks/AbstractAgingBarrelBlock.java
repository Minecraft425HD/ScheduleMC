package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import de.rolandsw.schedulemc.wine.blockentity.AbstractAgingBarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Liegendes Reifefass mit n Bloecken Kantenlaenge; das Modell ist je Block in ein Stueck geteilt. */
public abstract class AbstractAgingBarrelBlock extends MultiblockMachineBlock {

    protected AbstractAgingBarrelBlock(Properties properties, int size) {
        super(properties, size, size, size, boxes(size));
    }

    /** Hitbox passend zum Modell (Modellkoordinaten, 16 je Block). */
    private static double[][] boxes(int n) {
        double w = 16.0 * n;
        double c = w / 2;
        double r = w * 0.40 + 0.45 * n;
        double axis = w * 0.57;
        double front = w * 0.07;
        double back = w * 0.93;
        double post = w * 0.40 * 0.86 + 1.4 + 1.2 * n;
        return new double[][]{
            {c - post, 0, front, c + post, w * 0.19, back},                          // Gestell
            {c - r, axis - 0.45 * r, front, c + r, axis + 0.45 * r, back},           // Fass, gestuft rund
            {c - 0.8 * r, axis - 0.8 * r, front, c + 0.8 * r, axis + 0.8 * r, back},
            {c - 0.45 * r, axis - r, front, c + 0.45 * r, axis + r, back}
        };
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractAgingBarrelBlockEntity barrel) {
            barrel.tick();
            return barrel.isActivelyConsuming();
        }
        return false;
    }
}
