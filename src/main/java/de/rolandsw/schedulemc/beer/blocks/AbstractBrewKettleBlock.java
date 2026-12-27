package de.rolandsw.schedulemc.beer.blocks;

import de.rolandsw.schedulemc.beer.blockentity.AbstractBrewKettleBlockEntity;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Sudkessel mit n Bloecken Kantenlaenge; das Modell ist je Block in ein Stueck geteilt. */
public abstract class AbstractBrewKettleBlock extends MultiblockMachineBlock {

    protected AbstractBrewKettleBlock(Properties properties, int size) {
        super(properties, size, size, size, boxes(size));
    }

    /** Hitbox passend zum Modell (Modellkoordinaten, 16 je Block). */
    private static double[][] boxes(int n) {
        double w = 16.0 * n;
        double c = w / 2;
        double r = w * 0.39 + 0.35 * n;
        double legs = w * 0.17;
        double top = w * 0.90 + 1.7 * n;
        double q = w * 0.39 * 0.62;
        double d = 1.05 + 0.5 * n;
        return new double[][]{
            {c - q - d, 0, c - q - d, c - q + d, legs + 1, c - q + d},   // Beine
            {c + q - d, 0, c - q - d, c + q + d, legs + 1, c - q + d},
            {c - q - d, 0, c + q - d, c - q + d, legs + 1, c + q + d},
            {c + q - d, 0, c + q - d, c + q + d, legs + 1, c + q + d},
            {c - r, legs, c - 0.45 * r, c + r, top, c + 0.45 * r},       // Kessel, gestuft rund
            {c - 0.8 * r, legs, c - 0.8 * r, c + 0.8 * r, top, c + 0.8 * r},
            {c - 0.45 * r, legs, c - r, c + 0.45 * r, top, c + r}
        };
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractBrewKettleBlockEntity kettle) {
            kettle.tick();
            return kettle.isActivelyConsuming();
        }
        return false;
    }
}
