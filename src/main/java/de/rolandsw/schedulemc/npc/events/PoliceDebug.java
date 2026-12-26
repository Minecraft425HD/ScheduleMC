package de.rolandsw.schedulemc.npc.events;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Letzte Entscheidung jedes Polizisten (nur fuer den Admin-Befehl {@code /policedebug}). */
public final class PoliceDebug {

    public record Snapshot(long tick, int stars, boolean hasTarget, boolean resisting, boolean armed,
                           boolean surrendered, String fireMode, String state) {
    }

    private static final Map<UUID, Snapshot> LAST = new ConcurrentHashMap<>();

    private PoliceDebug() {
    }

    public static void record(UUID police, Snapshot snapshot) {
        LAST.put(police, snapshot);
    }

    public static Snapshot last(UUID police) {
        return LAST.get(police);
    }

    public static void forget(UUID police) {
        LAST.remove(police);
    }
}
