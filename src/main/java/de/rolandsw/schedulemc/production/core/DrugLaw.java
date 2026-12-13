package de.rolandsw.schedulemc.production.core;

/**
 * Welche Mengen sind strafbar? Eine Tabelle fuer Verkauf (Zeugen/Polizei) und Raid.
 *
 * <ul>
 *   <li>Tabak: ab 50 g</li>
 *   <li>Cannabis: ab 5 g</li>
 *   <li>Kokain, Heroin, Pilze: jede Menge</li>
 *   <li>Meth: legal (laut Vorgabe; nur Tabak, Cannabis, LSD, Kokain, Pilze, MDMA und Heroin sind illegal)</li>
 * </ul>
 * LSD und MDMA haben keinen {@link DrugType}; sie werden beim Raid ueber ihre Items erkannt (jede Menge).
 * Alle uebrigen Produktionen (Kaffee, Wein, Bier, Kaese, Schokolade, Honig ...) sind legal.
 */
public final class DrugLaw {

    private DrugLaw() {
    }

    /** Ab dieser Menge (g) ist der Besitz/Verkauf strafbar; 0 = jede Menge; unendlich = legal. */
    public static double illegalFromGrams(DrugType drug) {
        return switch (drug) {
            case TOBACCO -> 50.0;
            case CANNABIS -> 5.0;
            case COCAINE, HEROIN, MUSHROOM -> 0.0;
            case METH -> Double.POSITIVE_INFINITY;
        };
    }

    /** Ab dieser Menge (g) gilt es als grosser Handel; das Zehnfache der Strafbarkeitsgrenze, mindestens 50 g. */
    public static double largeFromGrams(DrugType drug) {
        double from = illegalFromGrams(drug);
        if (Double.isInfinite(from)) return Double.POSITIVE_INFINITY;
        return Math.max(50.0, from * 10.0);
    }

    public static boolean isIllegal(DrugType drug, double grams) {
        if (grams <= 0) return false;
        double from = illegalFromGrams(drug);
        return grams >= from;
    }

    public static boolean isLarge(DrugType drug, double grams) {
        return isIllegal(drug, grams) && grams >= largeFromGrams(drug);
    }

    /** Illegale Pflanzenbloecke (Registry-Pfad): Cannabis, Koka, Mohn. Tabak und Kaffee sind legal. */
    public static boolean isIllegalPlant(String path) {
        return path.contains("_plant")
            && (path.contains("cannabis") || path.contains("coca") || path.contains("poppy"));
    }
}
