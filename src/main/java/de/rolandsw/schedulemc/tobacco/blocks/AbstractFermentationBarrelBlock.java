package de.rolandsw.schedulemc.tobacco.blocks;

import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import de.rolandsw.schedulemc.tobacco.blockentity.AbstractFermentationBarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Fermentationsfass mit n Bloecken Kantenlaenge; das Modell ist je Block in ein Stueck geteilt. */
public abstract class AbstractFermentationBarrelBlock extends MultiblockMachineBlock {

    protected AbstractFermentationBarrelBlock(Properties properties, int size) {
        super(properties, size, size, size, boxes(size));
    }

    /** Hitbox passend zum Modell (Modellkoordinaten, 16 je Block). */
    private static double[][] boxes(int n) {
        double w = 16.0 * n;
        double c = w / 2;
        double r = w * 0.43 + 0.4 * n;
        double feet = w * 0.07;
        double q = w * 0.43 * 0.6;
        double d = 0.6 + 0.7 * n;
        return new double[][]{
            {c - q - d, 0, c - q - d, c - q + d, feet + 0.5, c - q + d},   // Fuesse
            {c + q - d, 0, c - q - d, c + q + d, feet + 0.5, c - q + d},
            {c - q - d, 0, c + q - d, c - q + d, feet + 0.5, c + q + d},
            {c + q - d, 0, c + q - d, c + q + d, feet + 0.5, c + q + d},
            {c - r, feet, c - 0.45 * r, c + r, w, c + 0.45 * r},           // Fass, gestuft rund
            {c - 0.8 * r, feet, c - 0.8 * r, c + 0.8 * r, w, c + 0.8 * r},
            {c - 0.45 * r, feet, c - r, c + 0.45 * r, w, c + r}
        };
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractFermentationBarrelBlockEntity barrel) {
            barrel.tick();
            return barrel.isActivelyConsuming();
        }
        return false;
    }
}
