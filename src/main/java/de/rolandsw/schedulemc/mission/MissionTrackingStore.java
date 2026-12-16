package de.rolandsw.schedulemc.mission;

import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import de.rolandsw.schedulemc.util.WorldPaths;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Persistent per-player bookkeeping for mission counters that need memory:
 * the districts a player has already visited (so each one only counts once)
 * and the fractional driving distance that has not yet added up to a full km.
 */
public class MissionTrackingStore extends AbstractPersistenceManager<MissionTrackingStore.TrackingData> {

    private static volatile MissionTrackingStore instance;

    private final Map<UUID, Set<String>> visitedDistricts = new ConcurrentHashMap<>();
    private final Map<UUID, Double> drivenRemainder = new ConcurrentHashMap<>();

    private MissionTrackingStore() {
        super(() -> WorldPaths.file("schedulemc_mission_tracking.json"), GsonHelper.get());
    }

    public static MissionTrackingStore initialize(net.minecraft.server.MinecraftServer server) {
        MissionTrackingStore store = getInstance();
        store.load();
        return store;
    }

    public static MissionTrackingStore getInstance() {
        MissionTrackingStore local = instance;
        if (local == null) {
            synchronized (MissionTrackingStore.class) {
                local = instance;
                if (local == null) {
                    instance = local = new MissionTrackingStore();
                }
            }
        }
        return local;
    }

    public static synchronized void resetInstance() {
        instance = null;
    }

    /** Persisted form. */
    public static class TrackingData {
        public Map<UUID, Set<String>> visitedDistricts = new HashMap<>();
        public Map<UUID, Double> drivenRemainder = new HashMap<>();
    }

    /**
     * Marks a district as visited.
     *
     * @return true if the player had not visited it before
     */
    public boolean markDistrictVisited(UUID player, String district) {
        if (player == null || district == null || district.isBlank()) return false;
        String key = district.trim().toLowerCase(Locale.ROOT);
        boolean added = visitedDistricts
                .computeIfAbsent(player, k -> ConcurrentHashMap.newKeySet()).add(key);
        if (added) markDirty();
        return added;
    }

    public int getVisitedDistrictCount(UUID player) {
        Set<String> set = visitedDistricts.get(player);
        return set == null ? 0 : set.size();
    }

    /**
     * Adds driven distance and returns how many full kilometres were completed by it.
     * The remainder stays stored for the next call.
     */
    public int addDrivenDistance(UUID player, double km) {
        if (player == null || km <= 0) return 0;
        double total = drivenRemainder.getOrDefault(player, 0.0) + km;
        int whole = (int) Math.floor(total);
        drivenRemainder.put(player, total - whole);
        if (whole > 0) markDirty();
        return whole;
    }

    public double getDrivenRemainder(UUID player) {
        return drivenRemainder.getOrDefault(player, 0.0);
    }

    @Override
    protected java.lang.reflect.Type getDataType() {
        return new com.google.gson.reflect.TypeToken<TrackingData>() {}.getType();
    }

    @Override
    protected void onDataLoaded(TrackingData data) {
        visitedDistricts.clear();
        drivenRemainder.clear();
        if (data == null) return;
        if (data.visitedDistricts != null) {
            data.visitedDistricts.forEach((k, v) -> {
                if (k == null || v == null) return;
                Set<String> set = ConcurrentHashMap.newKeySet();
                set.addAll(v);
                visitedDistricts.put(k, set);
            });
        }
        if (data.drivenRemainder != null) {
            data.drivenRemainder.forEach((k, v) -> {
                if (k != null && v != null && v >= 0 && v < 1) drivenRemainder.put(k, v);
            });
        }
    }

    @Override
    protected TrackingData getCurrentData() {
        TrackingData data = new TrackingData();
        visitedDistricts.forEach((k, v) -> data.visitedDistricts.put(k, new HashSet<>(v)));
        data.drivenRemainder.putAll(drivenRemainder);
        return data;
    }

    @Override
    protected String getComponentName() {
        return "MissionTrackingStore";
    }

    @Override
    protected String getHealthDetails() {
        return visitedDistricts.size() + " players with visited districts, "
                + drivenRemainder.size() + " with driving remainder";
    }

    @Override
    protected void onCriticalLoadFailure() {
        visitedDistricts.clear();
        drivenRemainder.clear();
    }
}
