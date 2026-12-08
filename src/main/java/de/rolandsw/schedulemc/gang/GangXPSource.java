package de.rolandsw.schedulemc.gang;

/**
 * XP-Quellen fuer das Gang-Level-System.
 *
 * Gang-XP wird kollektiv durch Aktionen aller Mitglieder gesammelt.
 */
public enum GangXPSource {

    // Mitglieder-Verkaeufe
    MEMBER_SALE_LEGAL("Legal sale", 3),
    MEMBER_SALE_ILLEGAL("Illegal sale", 6),

    // Territory
    TERRITORY_HELD("Territory held (per day/chunk)", 2),
    TERRITORY_CAPTURED("New territory claimed", 15),

    // Missionen
    MISSION_COMPLETED("Gang mission completed", 50),
    MISSION_BONUS("Bonus mission", 100),

    // Mitglieder
    MEMBER_LEVEL_UP("Member level-up", 20),
    MEMBER_JOINED("New member", 10),

    // Crime
    SURVIVE_POLICE_RAID("Raid survived (member)", 30),
    SUCCESSFUL_BRIBE("Successful bribe", 8),

    // Sonstiges
    DAILY_ACTIVITY("Daily activity", 5);

    private final String displayName;
    private final int baseXP;

    GangXPSource(String displayName, int baseXP) {
        this.displayName = displayName;
        this.baseXP = baseXP;
    }

    public String getDisplayName() { return displayName; }
    public int getBaseXP() { return baseXP; }

    /**
     * Berechnet die XP mit optionalem Multiplikator.
     */
    public int calculateXP(int amount, double multiplier) {
        return (int) (baseXP * amount * multiplier);
    }

    public int calculateXP(int amount) {
        return calculateXP(amount, 1.0);
    }
}
