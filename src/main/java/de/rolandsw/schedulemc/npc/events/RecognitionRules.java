package de.rolandsw.schedulemc.npc.events;

/**
 * How easily the police recognise a wanted player in a vehicle, compared with the vehicle they last saw them in
 * (no Minecraft classes). Applied to the police detection radius.
 */
public final class RecognitionRules {

    /** Plate and paint match the wanted vehicle: spotted from further away. */
    public static final double KNOWN = 1.5;
    /** One of the two was changed. */
    public static final double DOUBTFUL = 1.0;
    /** New plate and new paint (or another vehicle): only recognised up close. */
    public static final double DISGUISED = 0.4;

    private RecognitionRules() {
    }

    public static double factor(boolean samePlate, boolean sameLook) {
        if (samePlate && sameLook) {
            return KNOWN;
        }
        return samePlate || sameLook ? DOUBTFUL : DISGUISED;
    }
}
