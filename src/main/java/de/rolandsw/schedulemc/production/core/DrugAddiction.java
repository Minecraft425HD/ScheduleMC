package de.rolandsw.schedulemc.production.core;

/**
 * Wie schnell und wie stark NPCs von einer Droge abhaengig werden. Reine Tabelle (ohne Minecraft-Klassen).
 *
 * <ul>
 *   <li>gainPerGram: Praeferenz-Punkte (0-100) je verkauftem Gramm</li>
 *   <li>maxPreference: Obergrenze, die die Sucht nach dieser Droge erreichen kann</li>
 *   <li>prevalence: Gewicht, mit dem ein neuer NPC diese Droge als Vorliebe bekommt</li>
 * </ul>
 * Heroin, Meth und Kokain machen schnell und heftig suechtig; Tabak, Cannabis, Pilze und LSD langsam und schwach.
 */
public final class DrugAddiction {

    /** Obergrenze fuer den Zuwachs durch einen einzelnen Verkauf. */
    public static final int MAX_GAIN_PER_SALE = 25;

    private DrugAddiction() {
    }

    public static double gainPerGram(DrugType drug) {
        return switch (drug) {
            case TOBACCO -> 1.0;
            case CANNABIS -> 1.5;
            case MUSHROOM -> 1.0;
            case LSD -> 0.8;
            case MDMA -> 2.0;
            case COCAINE -> 3.5;
            case METH -> 5.0;
            case HEROIN -> 6.0;
        };
    }

    public static int maxPreference(DrugType drug) {
        return switch (drug) {
            case TOBACCO -> 60;
            case CANNABIS -> 70;
            case MUSHROOM -> 50;
            case LSD -> 45;
            case MDMA -> 75;
            case COCAINE, METH, HEROIN -> 100;
        };
    }

    public static double prevalence(DrugType drug) {
        return switch (drug) {
            case TOBACCO, CANNABIS -> 4.0;
            case MUSHROOM, MDMA, COCAINE -> 2.0;
            case METH -> 1.5;
            case LSD, HEROIN -> 1.0;
        };
    }

    /** Neue Praeferenz nach dem Kauf von {@code grams} Gramm (steigt, faellt nie, bleibt unter der Obergrenze). */
    public static int afterPurchase(DrugType drug, int current, double grams) {
        int max = maxPreference(drug);
        if (grams <= 0 || current >= max) return Math.min(current, max);
        int gain = (int) Math.max(1, Math.min(MAX_GAIN_PER_SALE, Math.round(gainPerGram(drug) * grams)));
        return Math.min(max, current + gain);
    }

    /** Waehlt eine Droge gewichtet nach Verbreitung; {@code roll} in [0,1). */
    public static DrugType pickWeighted(double roll) {
        double total = 0;
        for (DrugType t : DrugType.values()) total += prevalence(t);
        double x = roll * total;
        for (DrugType t : DrugType.values()) {
            x -= prevalence(t);
            if (x < 0) return t;
        }
        return DrugType.values()[DrugType.values().length - 1];
    }
}
