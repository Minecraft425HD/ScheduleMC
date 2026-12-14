package de.rolandsw.schedulemc.npc.events;

/**
 * Kampfregeln der Polizei (rein, ohne Minecraft-Klassen).
 *
 * <ul>
 *   <li>1 Stern: nur bei Gegenwehr, nur Taser (nicht toedlich).</li>
 *   <li>2-4 Sterne: Schusswaffen nur bei Gegenwehr (Angriff auf die Polizei oder gezogene Waffe).</li>
 *   <li>5 Sterne: Schiessbefehl, kein Festnehmen.</li>
 * </ul>
 */
public final class PoliceCombatRules {

    public enum FireMode { NONE, TASER, LETHAL }

    /** Waffenklassen: Schaden (Herzhaelften/HP), Schussabstand in Ticks, Reichweite, Grundtrefferchance. */
    public enum Weapon {
        TASER(0.5, 60, 12.0, 0.75),
        PISTOL(2.0, 30, 28.0, 0.60),
        SMG(1.0, 8, 24.0, 0.45),
        SHOTGUN(5.0, 45, 12.0, 0.70),
        RIFLE(2.0, 10, 36.0, 0.50);

        public final double damage;
        public final int intervalTicks;
        public final double range;
        public final double baseAccuracy;

        Weapon(double damage, int intervalTicks, double range, double baseAccuracy) {
            this.damage = damage;
            this.intervalTicks = intervalTicks;
            this.range = range;
            this.baseAccuracy = baseAccuracy;
        }
    }

    public enum Role { ENGAGE, COVER, FLANK }

    /** Lebensanteil, unter dem sich ein Polizist zurueckzieht / ab dem er wieder kaempft. */
    public static final double RETREAT_BELOW = 0.30;
    public static final double RESUME_ABOVE = 0.60;
    /** Wie lange Gegenwehr nach dem letzten Angriff gilt (Ticks, 60 s). */
    public static final long RESIST_TICKS = 60 * 20L;
    /** Lebenspunkte einer SWAT-Einheit. */
    public static final double SWAT_MAX_HEALTH = 40.0;
    /** Bis zu dieser Entfernung (Bloecke) wechselt ein Polizist in den Kampf. */
    public static final double ENGAGE_DISTANCE = 32.0;
    /** Abstand der Flankierer zum Ziel (Bloecke). */
    public static final double FLANK_DISTANCE = 14.0;

    private PoliceCombatRules() {
    }

    public static FireMode fireMode(int stars, boolean resisting) {
        if (stars >= 5) return FireMode.LETHAL;
        if (!resisting || stars <= 0) return FireMode.NONE;
        return stars == 1 ? FireMode.TASER : FireMode.LETHAL;
    }

    /** Festnehmen ist bei 5 Sternen (Schiessbefehl) nicht moeglich - ausser der Kampf ist abgeschaltet. */
    public static boolean arrestAllowed(int stars, boolean combatEnabled) {
        return !combatEnabled || stars < 5;
    }

    /** Waffe nach Stufe, Platz in der Gruppe und SWAT-Status. */
    public static Weapon weaponFor(FireMode mode, int stars, int slot, boolean swat) {
        if (mode == FireMode.NONE) return null;
        if (mode == FireMode.TASER) return Weapon.TASER;
        int s = Math.max(2, Math.min(5, stars));
        boolean even = Math.floorMod(slot, 2) == 0;
        if (swat) return s >= 5 || even ? Weapon.RIFLE : Weapon.SHOTGUN;
        return switch (s) {
            case 2 -> Weapon.PISTOL;
            case 3 -> even ? Weapon.PISTOL : Weapon.SMG;
            case 4 -> even ? Weapon.SMG : Weapon.SHOTGUN;
            default -> even ? Weapon.RIFLE : Weapon.SHOTGUN;
        };
    }

    /**
     * Trefferchance: faellt mit Entfernung und Tempo des Ziels, steigt mit der Stufe.
     *
     * @param targetSpeed Tempo des Ziels in Bloecken pro Tick (Sprint ~0,28)
     */
    public static double hitChance(Weapon weapon, double distance, double targetSpeed, int stars, double multiplier) {
        double rangeFactor = Math.max(0.15, 1.0 - distance / (weapon.range * 1.4));
        double speedPenalty = Math.min(0.35, targetSpeed * 1.2);
        double levelBonus = 0.03 * (Math.max(1, Math.min(5, stars)) - 1);
        double chance = (weapon.baseAccuracy * rangeFactor - speedPenalty + levelBonus) * multiplier;
        return Math.max(0.05, Math.min(0.95, chance));
    }

    /** Zieht sich zurueck: unter 30 % Leben, bleibt es bis 60 % (Hysterese). */
    public static boolean shouldRetreat(double health, double maxHealth, boolean alreadyRetreating) {
        if (maxHealth <= 0) return false;
        double ratio = health / maxHealth;
        return alreadyRetreating ? ratio < RESUME_ABOVE : ratio < RETREAT_BELOW;
    }

    /** Rolle nach Rang in der Gruppe: der Naechste haelt Druck, dann wechseln Deckung und Flanke. */
    public static Role roleFor(int rank, boolean flankingEnabled) {
        if (rank <= 0) return Role.ENGAGE;
        if (rank % 2 == 1) return flankingEnabled ? Role.FLANK : Role.COVER;
        return Role.COVER;
    }

    /**
     * Flankenposition relativ zum Ziel.
     *
     * @param targetYawRad Blickrichtung des Ziels (Minecraft-Yaw in Bogenmass)
     * @param flankIndex   0 = links, 1 = rechts, 2 = hinten, 3 = links-hinten ...
     * @return {dx, dz}
     */
    public static double[] flankOffset(double targetYawRad, int flankIndex, double distance) {
        // Minecraft: Blick nach vorn = (-sin(yaw), cos(yaw))
        double[] angles = {Math.PI / 2, -Math.PI / 2, Math.PI, 3 * Math.PI / 4, -3 * Math.PI / 4};
        double a = targetYawRad + angles[Math.floorMod(flankIndex, angles.length)];
        return new double[]{-Math.sin(a) * distance, Math.cos(a) * distance};
    }

    /** Zusaetzliche SWAT-Einheiten je Stufe (ab 4 Sternen). */
    public static int swatUnits(int stars) {
        return stars >= 5 ? 4 : stars == 4 ? 2 : 0;
    }
}
