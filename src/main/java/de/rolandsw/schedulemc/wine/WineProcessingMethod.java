package de.rolandsw.schedulemc.wine;

/**
 * Wein-Verarbeitungsmethoden
 *
 * Beeinflusst Geschmack und Marktpreis
 */
public enum WineProcessingMethod {
    DRY("Dry", "§f", 1.0),          // Standard (0-9g Restzucker/Liter)
    SEMI_DRY("Semi-dry", "§e", 1.1), // Leicht süßlich (9-18g)
    SWEET("Sweet", "§6", 1.3),            // Deutlich süß (18-45g)
    DESSERT("Dessert wine", "§d", 1.8);  // Sehr süß (>45g)

    private final String displayName;
    private final String colorCode;
    private final double priceMultiplier;

    WineProcessingMethod(String displayName, String colorCode, double priceMultiplier) {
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
