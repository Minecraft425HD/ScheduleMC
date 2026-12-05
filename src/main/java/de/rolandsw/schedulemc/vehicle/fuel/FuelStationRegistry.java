package de.rolandsw.schedulemc.vehicle.fuel;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Verwaltet Registrierung und IDs aller Zapfsäulen
 * SICHERHEIT: Thread-safe Collections für concurrent access
 */
public class FuelStationRegistry {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static File dataFile() {
        return de.rolandsw.schedulemc.util.WorldPaths.file("fuel_station_registry.json");
    }

    // SICHERHEIT: ConcurrentHashMap für Thread-safe Zugriff
    // UUID → FuelStationEntry
    private static Map<UUID, FuelStationEntry> fuelStations = new ConcurrentHashMap<>();
    // BlockPos → UUID (für schnelle Lookup)
    private static Map<BlockPos, UUID> positionToId = new ConcurrentHashMap<>();
    // SICHERHEIT: volatile für Memory Visibility
    private static volatile boolean isDirty = false;

    /**
     * Lädt Registry vom Disk
     */
    public static void load() {
        if (!dataFile().exists()) {
            LOGGER.info("No fuel pump registry found, starting with empty database");
            return;
        }

        try (BufferedReader reader = Files.newBufferedReader(dataFile().toPath(), StandardCharsets.UTF_8)) {
            List<FuelStationEntry> loaded = GSON.fromJson(reader,
                new TypeToken<List<FuelStationEntry>>(){}.getType());

            if (loaded != null) {
                fuelStations.clear();
                positionToId.clear();
                for (FuelStationEntry entry : loaded) {
                    fuelStations.put(entry.id, entry);
                    positionToId.put(entry.position, entry.id);
                }
                LOGGER.info("Fuel pump registry loaded: {} pumps", fuelStations.size());
            }
        } catch (Exception e) {
            LOGGER.error("Error loading fuel pump registry!", e);
        }
    }

    /**
     * Speichert Registry auf Disk
     */
    public static void save() {
        dataFile().getParentFile().mkdirs();
        try {
            List<FuelStationEntry> toSave = new ArrayList<>(fuelStations.values());
            File tempFile = new File(dataFile().getParent(), dataFile().getName() + ".tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(tempFile.toPath(), StandardCharsets.UTF_8)) {
                GSON.toJson(toSave, writer);
                writer.flush();
            }
            Files.move(tempFile.toPath(), dataFile().toPath(),
                StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            isDirty = false;
            LOGGER.info("Fuel pump registry saved");
        } catch (Exception e) {
            LOGGER.error("Error saving fuel pump registry!", e);
        }
    }

    /**
     * Speichert nur wenn Änderungen vorhanden
     */
    public static void saveIfNeeded() {
        if (isDirty) {
            save();
        }
    }

    /**
     * Registriert eine neue Zapfsäule oder gibt existierende ID zurück
     */
    public static UUID registerFuelStation(BlockPos position) {
        // Prüfe ob bereits registriert
        UUID existing = positionToId.get(position);
        if (existing != null) {
            return existing;
        }

        // Erstelle neue Zapfsäule
        UUID id = UUID.randomUUID();
        String displayName = net.minecraft.network.chat.Component.translatable("fuel_station.numbered",
            String.valueOf(fuelStations.size() + 1)
        ).getString();

        FuelStationEntry entry = new FuelStationEntry(id, position, displayName);
        fuelStations.put(id, entry);
        positionToId.put(position, id);
        isDirty = true;

        LOGGER.info("New fuel pump registered: {} at {}", displayName, position);
        return id;
    }

    /**
     * Gibt die ID einer Zapfsäule an einer Position zurück
     */
    public static UUID getIdByPosition(BlockPos position) {
        return positionToId.get(position);
    }

    /**
     * Gibt den Anzeigenamen einer Zapfsäule zurück
     */
    public static String getDisplayName(UUID id) {
        FuelStationEntry entry = fuelStations.get(id);
        return entry != null ? entry.displayName :
            net.minecraft.network.chat.Component.translatable("fuel_station.unknown").getString();
    }

    /**
     * Gibt alle Zapfsäulen-IDs zurück
     */
    public static Set<UUID> getAllFuelStationIds() {
        return new HashSet<>(fuelStations.keySet());
    }

    /**
     * Gibt alle Zapfsäulen zurück
     */
    public static Collection<FuelStationEntry> getAllFuelStations() {
        return new ArrayList<>(fuelStations.values());
    }

    /**
     * Setzt einen benutzerdefinierten Namen für eine Zapfsäule
     */
    public static void setDisplayName(UUID id, String displayName) {
        FuelStationEntry entry = fuelStations.get(id);
        if (entry != null) {
            entry.displayName = displayName;
            isDirty = true;
        }
    }

    /**
     * Entfernt eine Zapfsäule aus der Registry
     */
    public static void unregisterFuelStation(BlockPos position) {
        UUID id = positionToId.remove(position);
        if (id != null) {
            fuelStations.remove(id);
            isDirty = true;
            LOGGER.info("Fuel pump removed: {}", position);
        }
    }

    /**
     * Repräsentiert eine registrierte Zapfsäule
     */
    public static class FuelStationEntry {
        public UUID id;
        public BlockPos position;
        public String displayName;

        public FuelStationEntry(UUID id, BlockPos position, String displayName) {
            this.id = id;
            this.position = position;
            this.displayName = displayName;
        }

        // No-arg constructor für GSON
        public FuelStationEntry() {
        }
    }

    /** Clears all in-memory data so that the next world does not inherit data of the previous one. */
    public static void resetForNewWorld() {
        fuelStations.clear();
        positionToId.clear();
        isDirty = false;
    }
}
