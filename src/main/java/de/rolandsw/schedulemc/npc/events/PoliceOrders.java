package de.rolandsw.schedulemc.npc.events;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Befehle an Polizisten: wen sie gerade verfolgen sollen. Die Bewegung selbst macht {@code PolicePursuitGoal}. */
public final class PoliceOrders {

    private static final Map<UUID, UUID> chase = new ConcurrentHashMap<>();

    private PoliceOrders() {
    }

    public static void chase(UUID policeUUID, UUID targetPlayerUUID) {
        chase.put(policeUUID, targetPlayerUUID);
    }

    public static UUID chaseTarget(UUID policeUUID) {
        return chase.get(policeUUID);
    }

    public static void clear(UUID policeUUID) {
        chase.remove(policeUUID);
    }

    public static void clearTarget(UUID targetPlayerUUID) {
        chase.values().removeIf(targetPlayerUUID::equals);
    }
}
