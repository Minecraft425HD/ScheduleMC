package de.rolandsw.schedulemc.chocolate;

/**
 * Schokoladen-Verarbeitungsmethoden
 *
 * Beeinflusst Geschmack, Textur und Marktpreis
 */
public enum ChocolateProcessingMethod {
    PLAIN("Plain", 1.0, "§6", "chocolate.processing.plain"),
    FILLED("Filled", 1.3, "§d", "chocolate.processing.filled"),
    MIXED("Mixed", 1.2, "§e", "chocolate.processing.mixed");

    private final String displayName;
    private final double priceMultiplier;
    private final String colorCode;
    private final String translationKey;

    ChocolateProcessingMethod(String displayName, double priceMultiplier, String colorCode, String translationKey) {
        this.displayName = displayName;
        this.priceMultiplier = priceMultiplier;
        this.colorCode = colorCode;
        this.translationKey = translationKey;
    }

    public String getDisplayName() { return colorCode + de.rolandsw.schedulemc.util.Tx.s(displayName); }

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component displayName() { return de.rolandsw.schedulemc.util.Colored.of(colorCode, de.rolandsw.schedulemc.util.Tx.c(displayName)); }

    public double getPriceMultiplier() {
        return priceMultiplier;
    }

    public String getColorCode() {
        return colorCode;
    }

    public String getTranslationKey() {
        return translationKey;
    }

    /**
     * Gibt die Beschreibung der Verarbeitungsmethode zurück
     */
    public String getDescription() {
        return switch (this) {
            case PLAIN -> "Pure chocolate without any additions";
            case FILLED -> "Chocolate with filling (caramel, nougat, etc.)";
            case MIXED -> "Chocolate mixed with nuts, fruits, or other ingredients";
        };
    }

}
