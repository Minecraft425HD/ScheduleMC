package de.rolandsw.schedulemc.npc.events;

/** Welche Gegenstaende die Polizei bei Festnahme oder Tod durch Polizeischuesse einzieht (rein). */
public final class ConfiscationRules {

    private ConfiscationRules() {
    }

    /** Munition und Magazine des Waffensystems (Aufsaetze wie Visier/Schalldaempfer bleiben beim Spieler). */
    public static boolean isAmmoPath(String path) {
        return path.endsWith("_magazine") || path.endsWith("_ammo") || path.endsWith("_shells") || path.startsWith("ammo_");
    }
}
