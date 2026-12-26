package de.rolandsw.schedulemc.traffic;

/** Rules of the speed cameras, without Minecraft classes. */
public final class SpeedRules {

    /** Cameras are at least this many chunks apart (in x or z). */
    public static final int CAMERA_SPACING_CHUNKS = 2;
    /** Every this many offences the driver goes to jail. */
    public static final int OFFENCES_PER_JAIL = 10;
    public static final int JAIL_SECONDS = 60;
    /** A driver this close to a camera is measured (blocks). */
    public static final double RANGE = 8.0;

    private SpeedRules() {
    }

    public static boolean tooClose(int chunkX, int chunkZ, int otherChunkX, int otherChunkZ) {
        return Math.abs(chunkX - otherChunkX) < CAMERA_SPACING_CHUNKS
                && Math.abs(chunkZ - otherChunkZ) < CAMERA_SPACING_CHUNKS;
    }

    /** @param speed driven distance per tick, horizontally */
    public static boolean speeding(double speed, double limit) {
        return speed > limit * 1.05;
    }

    /** Does the offence with this running number (1, 2, ...) end in jail? */
    public static boolean jailed(int offence) {
        return offence > 0 && offence % OFFENCES_PER_JAIL == 0;
    }

    /** Blocks per tick as the km/h the speedometer shows. */
    public static int kmh(double blocksPerTick) {
        return (int) Math.round(blocksPerTick * 20 * 3.6);
    }
}
