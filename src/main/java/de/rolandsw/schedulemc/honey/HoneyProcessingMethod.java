package de.rolandsw.schedulemc.honey;

/**
 * Honig-Verarbeitungsmethoden
 *
 * Beeinflusst Textur, Aussehen und Marktpreis
 */
public enum HoneyProcessingMethod {
    LIQUID("Liquid", "§6", 1.0, "honey.processing.liquid"),           // Flüssiger Honig (Standard)
    CREAMED("Creamed", "§e", 1.2, "honey.processing.creamed"),        // Cremiger Honig (kontrollierte Kristallisation)
    CHUNK("Chunk", "§c", 1.4, "honey.processing.chunk");              // Wabenhonig (mit Wabenstücken)

    private final String displayName;
    private final String colorCode;
    private final double priceMultiplier;
    private final String translationKey;

    HoneyProcessingMethod(String displayName, String colorCode, double priceMultiplier, String translationKey) {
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

    /**
     * Gibt eine Beschreibung der Verarbeitungsmethode zurück
     */
    public String getDescription() {
        return switch (this) {
            case LIQUID -> "Liquid honey, extracted straight from the comb";
            case CREAMED -> "Cremiger Honig durch kontrollierte Kristallisation";
            case CHUNK -> "Comb honey with natural comb pieces";
        };
    }

}
