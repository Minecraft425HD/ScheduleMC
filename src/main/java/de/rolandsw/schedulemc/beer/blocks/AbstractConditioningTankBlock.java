package de.rolandsw.schedulemc.beer.blocks;

import de.rolandsw.schedulemc.beer.blockentity.AbstractConditioningTankBlockEntity;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Bier-Lagertank mit n Bloecken Kantenlaenge; das Modell ist je Block in ein Stueck geteilt. */
public abstract class AbstractConditioningTankBlock extends MultiblockMachineBlock {

    protected AbstractConditioningTankBlock(Properties properties, int size) {
        super(properties, size, size, size, boxes(size));
    }

    /** Hitbox passend zum Modell (Modellkoordinaten, 16 je Block). */
    private static double[][] boxes(int n) {
        double w = 16.0 * n;
        double c = w / 2;
        double r = w * 0.40 + 0.45 * n;
        double q = w * 0.40 * 0.82;
        double d = 1.05 + 0.45 * n;
        double body = w * 0.30;
        double top = w * 0.915;
        return new double[][]{
            {c - q - d, 0, c - q - d, c - q + d, body, c - q + d},       // Fuesse
            {c + q - d, 0, c - q - d, c + q + d, body, c - q + d},
            {c - q - d, 0, c + q - d, c - q + d, body, c + q + d},
            {c + q - d, 0, c + q - d, c + q + d, body, c + q + d},
            {c - 0.6 * r, w * 0.16, c - 0.6 * r, c + 0.6 * r, body, c + 0.6 * r},   // Konus
            {c - r, body, c - 0.45 * r, c + r, top, c + 0.45 * r},       // Mantel, gestuft rund
            {c - 0.8 * r, body, c - 0.8 * r, c + 0.8 * r, top, c + 0.8 * r},
            {c - 0.45 * r, body, c - r, c + 0.45 * r, top, c + r},
            {c - 0.25 * r, top, c - 0.25 * r, c + 0.25 * r, w, c + 0.25 * r}        // Ventil
        };
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractConditioningTankBlockEntity tank) {
            tank.tick();
            return tank.isActivelyConsuming();
        }
        return false;
    }
}
