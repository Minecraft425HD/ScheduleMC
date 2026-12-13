package de.rolandsw.schedulemc.npc.crime;

import java.util.List;

/**
 * Reine Rechenfunktionen fuer Strafen (ohne Minecraft, daher voll testbar).
 * Alle Werte sind Startwerte fuer die Balance und stehen an genau einer Stelle.
 */
public final class PoliceBalance {

    private PoliceBalance() {
    }

    /** Geldstrafe darf hoechstens diesen Anteil des Vermoegens (Bargeld + Konto) betragen. */
    public static final double FINE_ASSET_CAP = 0.35;
    /** Mindeststrafe je Stern, damit Arme nicht straffrei bleiben (wird nur bezahlt, soweit Geld da ist). */
    public static final double FINE_FLOOR_PER_STAR = 500.0;
    /** Haftsekunden je Haft-Tag der Tat. */
    public static final int JAIL_SECONDS_PER_PRISON_DAY = 20;
    public static final int JAIL_MIN_SECONDS = 30;
    public static final int JAIL_MAX_SECONDS = 15 * 60;

    /** Haftzeit nach Beweislage (Multiplikator 0.5-2.0), begrenzt auf Minimum und Maximum der Haft. */
    public static int jailWithEvidence(int jailSeconds, float multiplier) {
        if (jailSeconds <= 0) return jailSeconds;
        int scaled = Math.round(jailSeconds * multiplier);
        return Math.max(JAIL_MIN_SECONDS, Math.min(JAIL_MAX_SECONDS, scaled));
    }
    /** Rueckfall, wenn kein Record vorliegt (z. B. Sterne per Admin-Befehl): 60 s je Stern. */
    public static final int JAIL_SECONDS_PER_STAR_FALLBACK = 60;
    /** Wer die Mindeststrafe nicht zahlen kann, sitzt 50 % laenger. */
    public static final double UNPAID_JAIL_FACTOR = 1.5;
    /** Kaution = Geldstrafe x Faktor (mindestens {@link #FINE_FLOOR_PER_STAR} je Stern). */
    public static final double BAIL_FACTOR = 1.25;

    /** Ab so vielen illegalen Pflanzen gilt ein Raid als grosser Drogenhandel (Mengen je Droge: DrugLaw). */
    public static final int RAID_LARGE_ITEM_COUNT = 10;
    /** Oder ab so viel Schwarzgeld. */
    public static final double RAID_LARGE_CASH = 50_000.0;

    /** Grosser Drogenhandel statt kleinem Handel (Menge der Funde bestimmt den Typ). */
    public static boolean isLargeDrugRaid(int illegalItemsAndPlants, double cashFound) {
        return illegalItemsAndPlants >= RAID_LARGE_ITEM_COUNT || cashFound >= RAID_LARGE_CASH;
    }

    /** Entfernung von der Zelle, ab der ein Gefangener als ausgebrochen gilt. */
    public static final double PRISON_ESCAPE_DISTANCE = 30.0;
    /** Zusaetzliche Haft nach einem Ausbruchsversuch. */
    public static final int PRISON_ESCAPE_EXTRA_SECONDS = 120;

    public static boolean isPrisonEscape(double distanceSqToCell) {
        return distanceSqToCell > PRISON_ESCAPE_DISTANCE * PRISON_ESCAPE_DISTANCE;
    }

    /** Ergebnis einer Strafberechnung. */
    public record Sentence(double fine, double floor, int jailSeconds, double bail) {
    }

    /**
     * Strafe aus den noch nicht abgesessenen Taten.
     *
     * @param fines       Geldstrafen der Taten (CrimeType.getFine)
     * @param prisonDays  Haft-Tage der Taten
     * @param stars       aktuelle Fahndungsstufe
     * @param assets      Vermoegen des Spielers (Bargeld + Konto)
     */
    public static Sentence sentence(List<Double> fines, List<Integer> prisonDays, int stars, double assets) {
        stars = Math.max(1, stars);
        double sumFine = 0;
        for (double f : fines) sumFine += Math.max(0, f);
        int sumDays = 0;
        for (int d : prisonDays) sumDays += Math.max(0, d);

        double floor = stars * FINE_FLOOR_PER_STAR;
        double fine;
        int jail;
        if (fines.isEmpty()) {
            fine = floor;
            jail = stars * JAIL_SECONDS_PER_STAR_FALLBACK;
        } else {
            double cap = Math.max(0, assets) * FINE_ASSET_CAP;
            fine = Math.min(sumFine, Math.max(cap, Math.min(sumFine, floor)));
            jail = Math.max(JAIL_MIN_SECONDS, Math.min(JAIL_MAX_SECONDS, sumDays * JAIL_SECONDS_PER_PRISON_DAY));
        }
        if (assets < fine) {
            // Geldstrafe nicht voll bezahlbar: Haft verlaengern (wird dem Spieler auch so gemeldet)
            jail = (int) Math.min(JAIL_MAX_SECONDS * UNPAID_JAIL_FACTOR, Math.round(jail * UNPAID_JAIL_FACTOR));
        }
        double bail = Math.max(fine * BAIL_FACTOR, floor);
        return new Sentence(fine, floor, jail, bail);
    }

    /** Hoechste Fahndungsstufe aller online Spieler (Marktwirkung), nie die eines einzelnen Falls. */
    public static int globalWantedLevel(Iterable<Integer> onlineLevels) {
        int max = 0;
        for (int l : onlineLevels) max = Math.max(max, l);
        return max;
    }
}
