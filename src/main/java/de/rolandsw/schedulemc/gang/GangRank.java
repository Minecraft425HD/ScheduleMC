package de.rolandsw.schedulemc.gang;

/**
 * Raenge innerhalb einer Gang.
 *
 * Jeder Rang hat bestimmte Berechtigungen:
 * - BOSS: Alles (Gang loeschen, Raenge vergeben, Perks, Territory)
 * - UNDERBOSS: Invite, Kick Recruits/Members, Territory claimen
 * - MEMBER: Grundfunktionen, Gang-Missionen
 * - RECRUIT: Nur Grundfunktionen, kein Kick/Invite
 */
public enum GangRank {

    BOSS("Boss", "\u00A7c", 4, true, true, true, true, true),
    UNDERBOSS("Underboss", "\u00A76", 3, true, true, true, false, false),
    MEMBER("Member", "\u00A7e", 2, false, false, true, false, false),
    RECRUIT("Recruit", "\u00A77", 1, false, false, false, false, false);

    private final String displayName;
    private final String colorCode;
    private final int priority;
    private final boolean canInvite;
    private final boolean canKick;
    private final boolean canClaimTerritory;
    private final boolean canManagePerks;
    private final boolean canDisband;

    GangRank(String displayName, String colorCode, int priority,
             boolean canInvite, boolean canKick, boolean canClaimTerritory,
             boolean canManagePerks, boolean canDisband) {
        this.displayName = displayName;
        this.colorCode = colorCode;
        this.priority = priority;
        this.canInvite = canInvite;
        this.canKick = canKick;
        this.canClaimTerritory = canClaimTerritory;
        this.canManagePerks = canManagePerks;
        this.canDisband = canDisband;
    }

    public String getDisplayName() { return de.rolandsw.schedulemc.util.Tx.s(displayName); }

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    /** Beim Empfaenger eines Pakets: aus dem uebertragenen Namen den Text in dessen Sprache machen. */
    public static String displayOf(String name) {
        for (GangRank value : values()) {
            if (value.name().equals(name)) return value.getDisplayName();
        }
        return name;
    }

    public net.minecraft.network.chat.Component displayName() { return de.rolandsw.schedulemc.util.Tx.c(displayName); }
    public String getColorCode() { return colorCode; }
    public int getPriority() { return priority; }
    public boolean canInvite() { return canInvite; }
    public boolean canKick() { return canKick; }
    public boolean canClaimTerritory() { return canClaimTerritory; }
    public boolean canManagePerks() { return canManagePerks; }
    public boolean canDisband() { return canDisband; }

    /**
     * Prueft ob dieser Rang einen anderen Rang kicken kann.
     * Nur hoeherrangige koennen niedrigerrangige kicken.
     */
    public boolean canKickRank(GangRank other) {
        return canKick && this.priority > other.priority;
    }

    /**
     * Prueft ob dieser Rang einen anderen Rang befoerdern kann.
     * Kann nur bis zu einem Rang unter dem eigenen befoerdern.
     */
    public boolean canPromoteTo(GangRank targetRank) {
        return this.priority > targetRank.priority && targetRank.priority > 1;
    }

    /**
     * Mitgliederbeitrag-Multiplikator (invertiert: höherer Rang = mehr Verantwortung).
     * BOSS: 100% (trägt die Hauptlast)
     * UNDERBOSS: 75%
     * MEMBER: 50%
     * RECRUIT: 25% (Einsteigerfreundlich)
     */
    public double getFeeMultiplier() {
        return switch (this) {
            case BOSS -> 1.0;
            case UNDERBOSS -> 0.75;
            case MEMBER -> 0.50;
            case RECRUIT -> 0.25;
        };
    }

    public String getFormattedName() {
        return colorCode + getDisplayName();
    }
}
