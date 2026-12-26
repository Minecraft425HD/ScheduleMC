package de.rolandsw.schedulemc.npc.life.witness;

/** Der Notruf eines Zeugen dauert 3 bis 6 Sekunden und kann bis dahin unterbrochen werden. */
public final class WitnessCallRules {

    public static final int MIN_SECONDS = 3;
    public static final int MAX_SECONDS = 6;
    /** Bedrohte Zeugen (Waffe in der Hand, so nah) legen auf. */
    public static final double THREAT_DISTANCE = 4.0;

    private WitnessCallRules() {
    }

    /** Dauer des Anrufs in Sekunden; {@code roll} in [0,1). */
    public static int callSeconds(double roll) {
        int span = MAX_SECONDS - MIN_SECONDS + 1;
        return MIN_SECONDS + Math.min(span - 1, (int) (Math.max(0.0, roll) * span));
    }

    /** Ein Zeuge ruft an, wenn der Wurf unter seiner Neigung liegt (0..1). */
    public static boolean willCall(double roll, double callChance) {
        return roll < Math.max(0.0, Math.min(1.0, callChance));
    }

    public static boolean isThreatened(double distanceToCriminal, boolean criminalArmed) {
        return criminalArmed && distanceToCriminal <= THREAT_DISTANCE;
    }
}
