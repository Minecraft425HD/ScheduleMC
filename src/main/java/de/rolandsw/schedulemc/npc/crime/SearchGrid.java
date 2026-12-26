package de.rolandsw.schedulemc.npc.crime;

/**
 * Raster-Suche (rein): Der Suchkreis wird in Sektoren (Tortenstücke) aufgeteilt, jede suchende
 * Einheit bekommt einen eigenen Sektor und wählt darin Ziele zwischen 30 % und 100 % des
 * aktuellen Suchradius. So verteilen sich mehrere Einheiten über die Fläche statt zu klumpen.
 */
public final class SearchGrid {

    private static final double MIN_FRACTION = 0.3;

    private SearchGrid() {}

    /**
     * @param slot   Index der Einheit (0-basiert)
     * @param slots  Anzahl suchender Einheiten (&gt;= 1)
     * @param radius aktueller Suchradius in Blöcken
     * @param rollAngle  Zufallswert [0,1) für die Position im Sektor
     * @param rollRadius Zufallswert [0,1) für den Abstand
     * @return Versatz {dx, dz} zur letzten bekannten Position
     */
    public static double[] offset(int slot, int slots, double radius, double rollAngle, double rollRadius) {
        int n = Math.max(1, slots);
        int s = Math.floorMod(slot, n);
        double sector = 2.0 * Math.PI / n;
        double angle = sector * s + sector * clamp01(rollAngle);
        double dist = radius * (MIN_FRACTION + (1.0 - MIN_FRACTION) * clamp01(rollRadius));
        return new double[]{Math.cos(angle) * dist, Math.sin(angle) * dist};
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(0.999999, v));
    }
}
