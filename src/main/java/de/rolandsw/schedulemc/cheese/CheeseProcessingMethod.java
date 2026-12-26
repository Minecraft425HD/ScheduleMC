package de.rolandsw.schedulemc.cheese;

/**
 * Kase-Verarbeitungsmethoden
 *
 * Beeinflusst Geschmack und Marktpreis
 */
public enum CheeseProcessingMethod {
    NATURAL("Natural", "§f", 1.0),
    SMOKED("Smoked", "§6", 1.4),
    HERB("Herb cheese", "§a", 1.6);

    private final String displayName;
    private final String colorCode;
    private final double priceMultiplier;

    CheeseProcessingMethod(String displayName, String colorCode, double priceMultiplier) {
        this.displayName = displayName;
        this.colorCode = colorCode;
        this.priceMultiplier = priceMultiplier;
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
}
