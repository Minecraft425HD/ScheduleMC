package de.rolandsw.schedulemc.production.multiblock;

/** Hitbox der runden Gaertanks: n x n Grundflaeche, h Bloecke hoch. */
public final class TankShape {

    public static double[][] boxes(int n, int h) {
        double w = 16.0 * n;
        double height = 16.0 * h;
        double c = w / 2;
        double r = w * 0.40 + 0.55 * n;
        double legs = height * 0.12;
        double roof = height * 0.82;
        double q = w * 0.40 * 0.62;
        double d = 0.9 + 0.65 * n;
        return new double[][]{
            {c - q - d, 0, c - q - d, c - q + d, height * 0.17, c - q + d},   // Beine
            {c + q - d, 0, c - q - d, c + q + d, height * 0.17, c - q + d},
            {c - q - d, 0, c + q - d, c - q + d, height * 0.17, c + q + d},
            {c + q - d, 0, c + q - d, c + q + d, height * 0.17, c + q + d},
            {c - r, legs, c - 0.45 * r, c + r, roof, c + 0.45 * r},           // Mantel, gestuft rund
            {c - 0.8 * r, legs, c - 0.8 * r, c + 0.8 * r, roof, c + 0.8 * r},
            {c - 0.45 * r, legs, c - r, c + 0.45 * r, roof, c + r},
            {c - 0.7 * r, roof, c - 0.7 * r, c + 0.7 * r, height * 0.92, c + 0.7 * r},   // Kuppel
            {c - 0.32 * r, height * 0.92, c - 0.32 * r, c + 0.32 * r, height, c + 0.32 * r}
        };
    }

    private TankShape() {
    }
}
