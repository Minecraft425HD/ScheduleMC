package de.rolandsw.schedulemc.beer;

/**
 * Bier-Verarbeitungsmethoden
 *
 * Beeinflusst Geschmack, Frische und Marktpreis
 */
public enum BeerProcessingMethod {
    DRAFT("Draft", "§6", 1.2, "beer.processing.draft"),        // Fass/Keg (frischeste Form)
    BOTTLED("Bottled", "§e", 1.0, "beer.processing.bottled"),  // Flasche (Standard)
    CANNED("Canned", "§7", 0.9, "beer.processing.canned");     // Dose (praktisch, aber weniger wertvoll)

    private final String displayName;
    private final String colorCode;
    private final double priceMultiplier;
    private final String translationKey;

    BeerProcessingMethod(String displayName, String colorCode, double priceMultiplier, String translationKey) {
        this.displayName = displayName;
        this.colorCode = colorCode;
        this.priceMultiplier = priceMultiplier;
        this.translationKey = translationKey;
    }

    public String getDisplayName() { return colorCode + de.rolandsw.schedulemc.util.Tx.s(displayName); }

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component displayName() { return de.rolandsw.schedulemc.util.Colored.of(colorCode, de.rolandsw.schedulemc.util.Tx.c(displayName)); }

    public String getColorCode() {
        return colorCode;
    }

    public double getPriceMultiplier() {
        return priceMultiplier;
    }

    public String getTranslationKey() {
        return translationKey;
    }

}
