package de.rolandsw.schedulemc.npc.events;

/**
 * Kampfregeln der Polizei (rein, ohne Minecraft-Klassen).
 *
 * <ul>
 *   <li>1 Stern: nur bei Gegenwehr, nur Gummimunition (nicht toedlich).</li>
 *   <li>2-4 Sterne: Schusswaffen nur bei Gegenwehr (Angriff auf die Polizei oder gezogene Waffe); wer unbewaffnet ist,
 *       bekommt bis 3 Sterne nur Gummimunition.</li>
 *   <li>5 Sterne: Schiessbefehl, kein Festnehmen.</li>
 * </ul>
 */
public final class PoliceCombatRules {

    public enum FireMode { NONE, NON_LETHAL, LETHAL }

    /**
     * Waffenklassen der Polizei. Jede entspricht einer echten Waffe des Mods (siehe {@code PoliceCombat.gunFor}):
     * Gummimunition und Pistole = Pistole, SMG = MP5, SHOTGUN = Schrotflinte, RIFLE = AK47. Schaden, Geschosse, Reichweite und
     * Magazingroesse kommen von der Waffe; hier stehen das KI-Feuertempo (zwischen zwei Schuessen), die Einsatzreichweite,
     * die Streuung und die Nachladezeit.
     */
    public enum Weapon {
        RUBBER(40, 20.0, 0.03, 40),
        PISTOL(30, 28.0, 0.04, 40),
        SMG(10, 24.0, 0.08, 50),
        SHOTGUN(45, 14.0, 0.10, 70),
        RIFLE(14, 36.0, 0.05, 55);

        public final int intervalTicks;
        public final double range;
        public final double baseSpread;
        public final int reloadTicks;

        Weapon(int intervalTicks, double range, double baseSpread, int reloadTicks) {
            this.intervalTicks = intervalTicks;
            this.range = range;
            this.baseSpread = baseSpread;
            this.reloadTicks = reloadTicks;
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

    /**
     * Feuermodus. Unbewaffnete Gegenwehr (Faeuste) wird bis 3 Sterne nur mit Gummimunition beantwortet,
     * scharf erst mit gehaltener Waffe oder ab 4 Sternen.
     */
    public static FireMode fireMode(int stars, boolean resisting, boolean armed) {
        if (stars >= 5) return FireMode.LETHAL;
        if (!resisting || stars <= 0) return FireMode.NONE;
        if (stars == 1) return FireMode.NON_LETHAL;
        return armed || stars >= 4 ? FireMode.LETHAL : FireMode.NON_LETHAL;
    }

    /** Festnehmen ist bei 5 Sternen (Schiessbefehl) nur moeglich, wenn der Spieler sich ergeben hat (oder der Kampf aus ist). */
    public static boolean arrestAllowed(int stars, boolean combatEnabled, boolean surrendered) {
        return !combatEnabled || stars < 5 || surrendered;
    }

    /** Waffe nach Stufe, Platz in der Gruppe und SWAT-Status. */
    public static Weapon weaponFor(FireMode mode, int stars, int slot, boolean swat) {
        if (mode == FireMode.NONE) return null;
        if (mode == FireMode.NON_LETHAL) return Weapon.RUBBER;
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
     * Streuung des Schusses (Zufallsbreite je Achse): waechst mit der Entfernung, sinkt mit der Stufe (besser
     * trainierte Einheiten). Bewegte Ziele werden zusaetzlich verfehlt, weil die Polizei nicht vorhaelt.
     *
     * @param accuracyMultiplier Config-Faktor (hoeher = genauer)
     */
    public static double spread(Weapon weapon, double distance, int stars, double accuracyMultiplier) {
        double level = 1.0 - 0.06 * (Math.max(1, Math.min(5, stars)) - 1);
        double s = weapon.baseSpread * (1.0 + Math.max(0.0, distance) / 25.0) * level / Math.max(0.1, accuracyMultiplier);
        return Math.min(0.6, s);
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
