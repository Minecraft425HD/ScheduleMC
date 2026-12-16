package de.rolandsw.schedulemc.production.core;

/**
 * Welche Mengen sind strafbar? Eine Tabelle fuer Verkauf (Zeugen/Polizei) und Raid.
 *
 * <ul>
 *   <li>Tabak: ab 50 g</li>
 *   <li>Cannabis: bis 10 g legal, ab mehr als 10 g strafbar; ab 10 Pflanzen strafbar</li>
 *   <li>Kokain, Heroin, Pilze, Meth, LSD, MDMA: jede Menge</li>
 *   <li>Zwischenprodukte (Blaetter, Paste, Rohopium, Chemikalien ...): bis 30 Stueck insgesamt legal</li>
 * </ul>
 * LSD-Blotter und MDMA-Pillen zaehlen je Stueck als 1 g.
 * Alle uebrigen Produktionen (Kaffee, Wein, Bier, Kaese, Schokolade, Honig ...) sind legal.
 */
public final class DrugLaw {

    private DrugLaw() {
    }

    /** Ab dieser Menge (g) ist der Besitz/Verkauf strafbar; 0 = jede Menge; unendlich = legal. */
    public static double illegalFromGrams(DrugType drug) {
        return switch (drug) {
            case TOBACCO -> 50.0;
            case CANNABIS -> Math.nextUp(10.0); // bis einschliesslich 10 g legal
            case COCAINE, HEROIN, MUSHROOM, METH, LSD, MDMA -> 0.0;
        };
    }

    /** Ab dieser Menge (g) gilt es als grosser Handel; das Zehnfache der Strafbarkeitsgrenze, mindestens 50 g. */
    public static double largeFromGrams(DrugType drug) {
        double from = illegalFromGrams(drug);
        if (Double.isInfinite(from)) return Double.POSITIVE_INFINITY;
        return Math.max(50.0, Math.round(from * 10.0));
    }

    public static boolean isIllegal(DrugType drug, double grams) {
        if (grams <= 0) return false;
        double from = illegalFromGrams(drug);
        return grams >= from;
    }

    public static boolean isLarge(DrugType drug, double grams) {
        return isIllegal(drug, grams) && grams >= largeFromGrams(drug);
    }

    /** Ab so vielen Cannabis-Pflanzen ist der Besitz strafbar. */
    public static final int CANNABIS_PLANT_LIMIT = 10;

    /** Bis zu so vielen Zwischenprodukten (insgesamt) sind legal. */
    public static final int INTERMEDIATE_LEGAL_LIMIT = 30;

    private static final java.util.Set<String> INTERMEDIATES = java.util.Set.of(
        "fresh_cannabis_bud", "dried_cannabis_bud", "cannabis_trim",
        "fresh_bolivian_coca_leaf", "fresh_colombian_coca_leaf", "fresh_peruvian_coca_leaf",
        "coca_paste_bolivian", "coca_paste_colombian", "coca_paste_peruvian",
        "afghan_poppy_pod", "turkish_poppy_pod", "indian_poppy_pod", "raw_opium", "morphine",
        "fresh_cubensis", "fresh_azurescens", "fresh_mexicana",
        "ephedrine", "pseudoephedrine", "red_phosphorus", "iodine", "meth_paste", "raw_meth", "crystal_meth",
        "ergot", "ergot_culture", "lysergic_acid", "lsd_solution",
        "safrole", "mdma_base", "mdma_crystal");

    /** Zwischenprodukt einer illegalen Produktion (Registry-Pfad ohne Namespace). */
    public static boolean isIntermediate(String path) {
        return INTERMEDIATES.contains(path);
    }

    public static boolean intermediatesIllegal(int count) {
        return count > INTERMEDIATE_LEGAL_LIMIT;
    }

    public static boolean cannabisPlantsIllegal(int plants) {
        return plants >= CANNABIS_PLANT_LIMIT;
    }

    /** Fertige Droge als Einzelitem (1 Stueck = 1 g) oder null, wenn der Pfad keine ist. */
    public static DrugType rawProductDrug(String path) {
        return switch (path) {
            case "cocaine", "crack_rock" -> DrugType.COCAINE;
            case "heroin" -> DrugType.HEROIN;
            case "meth" -> DrugType.METH;
            case "lsd_blotter" -> DrugType.LSD;
            case "ecstasy_pill" -> DrugType.MDMA;
            case "trimmed_cannabis_bud", "cured_cannabis_bud", "cannabis_hash", "cannabis_oil" -> DrugType.CANNABIS;
            case "dried_cubensis", "dried_azurescens", "dried_mexicana" -> DrugType.MUSHROOM;
            default -> null;
        };
    }

    /** Cannabis-Pflanzenblock (zaehlt gegen das Pflanzenlimit). */
    public static boolean isCannabisPlant(String path) {
        return path.contains("_plant") && path.contains("cannabis");
    }

    /** Immer illegale Pflanzenbloecke (Registry-Pfad): Koka und Mohn. Tabak und Kaffee sind legal, Cannabis hat ein Limit. */
    public static boolean isIllegalPlant(String path) {
        return path.contains("_plant") && (path.contains("coca") || path.contains("poppy"));
    }
}
