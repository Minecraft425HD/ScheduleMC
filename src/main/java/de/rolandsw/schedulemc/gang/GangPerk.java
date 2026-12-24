package de.rolandsw.schedulemc.gang;

/**
 * Gang-Perks im 4-Zweige Perk-Tree.
 *
 * Zweige:
 * - TERRITORY: Territory control und Verteidigung
 * - ECONOMY: Financial benefits
 * - CRIME: Criminal benefits
 * - PRODUCTION: Production bonuses
 *
 * Jeder Perk hat ein benoetigtes Gang-Level und kostet 1 Perk-Punkt.
 * Pro Gang-Level erhaelt die Gang 1 Perk-Punkt.
 */
public enum GangPerk {

    // ═══════════════════════════════════════════════════════════
    // TERRITORY-ZWEIG
    // ═══════════════════════════════════════════════════════════
    TERRITORY_EXPAND("Territory Expansion", PerkBranch.TERRITORY, 3,
            "Allows more territory chunks (4 → 9)"),
    TERRITORY_FORTIFY("Fortress", PerkBranch.TERRITORY, 8,
            "Warning when strangers enter gang territory"),
    TERRITORY_DOMINANCE("Dominance", PerkBranch.TERRITORY, 15,
            "Max territory chunks (9 → 16)"),
    TERRITORY_STRONGHOLD("Stronghold", PerkBranch.TERRITORY, 22,
            "Max territory chunks (16 → 25), sales bonus in territory"),
    TERRITORY_EMPIRE("Empire", PerkBranch.TERRITORY, 28,
            "No territory limit"),

    // ═══════════════════════════════════════════════════════════
    // ECONOMY-ZWEIG
    // ═══════════════════════════════════════════════════════════
    ECONOMY_BANK("Gang Account", PerkBranch.ECONOMY, 4,
            "Shared gang bank account"),
    ECONOMY_TAX("Protection Money", PerkBranch.ECONOMY, 10,
            "5% income from shops in gang territory"),
    ECONOMY_TRADE("Trade Routes", PerkBranch.ECONOMY, 16,
            "10% discount on warehouse deliveries"),
    ECONOMY_LAUNDERING("Money Laundering", PerkBranch.ECONOMY, 21,
            "Reduced taxes for gang members"),
    ECONOMY_MONOPOLY("Monopoly", PerkBranch.ECONOMY, 27,
            "15% price bonus when selling in own territory"),

    // ═══════════════════════════════════════════════════════════
    // CRIME-ZWEIG
    // ═══════════════════════════════════════════════════════════
    CRIME_PROTECTION("Protection", PerkBranch.CRIME, 5,
            "Wanted level decays 20% faster in gang territory"),
    CRIME_BRIBERY("Bribery", PerkBranch.CRIME, 11,
            "30% discount on bribery costs"),
    CRIME_ESCAPE("Escape Routes", PerkBranch.CRIME, 17,
            "Escape timer 25% shorter"),
    CRIME_INTIMIDATION("Intimidation", PerkBranch.CRIME, 23,
            "NPCs in gang territory do not report crimes"),
    CRIME_UNTOUCHABLE("Untouchable", PerkBranch.CRIME, 29,
            "Max wanted level in own territory: 3 instead of 5"),

    // ═══════════════════════════════════════════════════════════
    // PRODUCTION-ZWEIG
    // ═══════════════════════════════════════════════════════════
    PRODUCTION_XP_BOOST("XP Boost", PerkBranch.PRODUCTION, 3,
            "+15% producer level XP for all members"),
    PRODUCTION_QUALITY("Quality Boost", PerkBranch.PRODUCTION, 9,
            "+10% production quality"),
    PRODUCTION_SHARED_STORAGE("Shared Storage", PerkBranch.PRODUCTION, 14,
            "Gang warehouse for all members"),
    PRODUCTION_EFFICIENCY("Efficiency", PerkBranch.PRODUCTION, 20,
            "Production time -15%"),
    PRODUCTION_MASTERY("Mastery", PerkBranch.PRODUCTION, 26,
            "+25% XP and +15% quality");

    private final String displayName;
    private final PerkBranch branch;
    private final int requiredGangLevel;
    private final String description;

    GangPerk(String displayName, PerkBranch branch, int requiredGangLevel, String description) {
        this.displayName = displayName;
        this.branch = branch;
        this.requiredGangLevel = requiredGangLevel;
        this.description = description;
    }

    public String getDisplayName() { return de.rolandsw.schedulemc.util.Tx.s(displayName); }

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component displayName() { return de.rolandsw.schedulemc.util.Tx.c(displayName); }
    public PerkBranch getBranch() { return branch; }
    public int getRequiredGangLevel() { return requiredGangLevel; }
    public String getDescription() { return de.rolandsw.schedulemc.util.Tx.s(description); }

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component description() { return de.rolandsw.schedulemc.util.Tx.c(description); }

    /**
     * Prueft ob dieser Perk mit dem gegebenen Gang-Level und Punktestand freigeschaltet werden kann.
     */
    public boolean canUnlock(int gangLevel) {
        return gangLevel >= requiredGangLevel;
    }

    /**
     * Perk-Zweige
     */
    public enum PerkBranch {
        TERRITORY("Territory", "\u00A72", "Territory control"),
        ECONOMY("Economy", "\u00A76", "Financial benefits"),
        CRIME("Crime", "\u00A7c", "Criminal benefits"),
        PRODUCTION("Production", "\u00A7b", "Production bonuses");

        private final String displayName;
        private final String colorCode;
        private final String description;

        PerkBranch(String displayName, String colorCode, String description) {
            this.displayName = displayName;
            this.colorCode = colorCode;
            this.description = description;
        }

        public String getDisplayName() { return de.rolandsw.schedulemc.util.Tx.s(displayName); }

        /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
        public net.minecraft.network.chat.Component displayName() { return de.rolandsw.schedulemc.util.Tx.c(displayName); }
        public String getColorCode() { return colorCode; }
        public String getDescription() { return de.rolandsw.schedulemc.util.Tx.s(description); }

        /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
        public net.minecraft.network.chat.Component description() { return de.rolandsw.schedulemc.util.Tx.c(description); }
    }
}
