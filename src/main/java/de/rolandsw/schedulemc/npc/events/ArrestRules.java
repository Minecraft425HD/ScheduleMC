package de.rolandsw.schedulemc.npc.events;

/**
 * Regeln fuer Festnahme (Busted) und Kapitulation (rein, ohne Minecraft-Klassen).
 *
 * <ul>
 *   <li>Fesseln dauert die konfigurierte Zeit; wer stillsteht, verlangsamt ist oder sich ergeben hat, ist
 *       nach hoechstens 3 s gefesselt.</li>
 *   <li>Wer sich ergibt (Taste "Haende hoch"), muss stillstehen: Die Polizei hoert auf zu schiessen (auch bei
 *       5 Sternen) und nimmt fest; die Strafe sinkt um 25 %. Bewegung oder Angriff beendet die Kapitulation.</li>
 * </ul>
 */
public final class ArrestRules {

    /** Tempo (Bloecke pro Tick), bis zu dem ein Spieler als stillstehend gilt (Schleichen ~0,065, Gehen ~0,215). */
    public static final double STILL_SPEED = 0.12;
    /** Gefesselt nach hoechstens 3 s, wenn der Spieler stillsteht oder sich ergeben hat. */
    public static final long QUICK_CUFF_TICKS = 3 * 20L;
    /** So lange gilt eine Kapitulation (30 s), sofern der Spieler stillsteht. */
    public static final long SURRENDER_TICKS = 30 * 20L;
    /** Strafnachlass fuer Kapitulation: 25 %. */
    public static final double SURRENDER_SENTENCE_FACTOR = 0.75;

    private ArrestRules() {
    }

    public static boolean isStill(double speedBlocksPerTick, boolean slowed) {
        return slowed || speedBlocksPerTick <= STILL_SPEED;
    }

    public static long cuffTicks(long configTicks, boolean still, boolean surrendered) {
        return (still || surrendered) ? Math.min(configTicks, QUICK_CUFF_TICKS) : configTicks;
    }

    public static double fineAfterSurrender(double fine, boolean surrendered) {
        return surrendered ? fine * SURRENDER_SENTENCE_FACTOR : fine;
    }

    public static int jailAfterSurrender(int jailSeconds, boolean surrendered) {
        return surrendered ? (int) Math.round(jailSeconds * SURRENDER_SENTENCE_FACTOR) : jailSeconds;
    }
}
