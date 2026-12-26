package de.rolandsw.schedulemc.production.multiblock;

/** Hitbox des Abfuellmaschinen-Modells (2 breit, 2 hoch, 1 tief), gemeinsam fuer Bier und Wein. */
public final class BottlingShape {

    public static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.25, 0, 1.75, 6.25, 14, 14.25},      // Schaltschrank
        {2, 14, 5, 5.5, 16.5, 12},             // Aufsatz
        {25.75, 0, 1.75, 31.75, 14, 14.25},    // Schaltschrank
        {6, 0, 1.5, 26, 10.25, 14},            // Unterschrank mit Foerderband
        {5.5, 10.25, 4, 26.5, 21.5, 13.5},     // Rahmen mit Flaschen
        {7.25, 21, 4, 24.75, 29, 12},          // Kessel
        {14, 29, 6, 18, 31.25, 10}             // Stutzen
    };

    private BottlingShape() {
    }
}
