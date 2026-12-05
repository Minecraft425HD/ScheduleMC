package de.rolandsw.schedulemc.player;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Verwaltet persistente Spieler-Einstellungen
 * SICHERHEIT: Thread-safe Map für concurrent access
 */
public class PlayerSettingsManager {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static File dataFile() {
        return de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_player_settings.json");
    }

    // SICHERHEIT: ConcurrentHashMap für Thread-safe Zugriff
    private static Map<String, PlayerSettings> settingsMap = new ConcurrentHashMap<>();
    private static volatile boolean needsSave = false;

    /**
     * Lädt alle Einstellungen aus der Datei
     */
    public static void load() {
        if (!dataFile().exists()) {
            LOGGER.info("Player settings file doesn't exist yet, creating new one");
            settingsMap = new ConcurrentHashMap<>();
            save();
            return;
        }

        try (BufferedReader reader = Files.newBufferedReader(dataFile().toPath(), StandardCharsets.UTF_8)) {
            Type type = new TypeToken<Map<String, PlayerSettings>>(){}.getType();
            Map<String, PlayerSettings> loaded = GSON.fromJson(reader, type);
            // SICHERHEIT: Konvertiere zu ConcurrentHashMap
            settingsMap = loaded != null ? new ConcurrentHashMap<>(loaded) : new ConcurrentHashMap<>();
            LOGGER.info("Loaded settings for {} players", settingsMap.size());
        } catch (IOException e) {
            LOGGER.error("Failed to load player settings", e);
            settingsMap = new ConcurrentHashMap<>();
        }
    }

    /**
     * Speichert alle Einstellungen in die Datei
     */
    public static void save() {
        try {
            dataFile().getParentFile().mkdirs();
            try (BufferedWriter writer = Files.newBufferedWriter(dataFile().toPath(), StandardCharsets.UTF_8)) {
                GSON.toJson(settingsMap, writer);
            }
            needsSave = false;
            LOGGER.debug("Saved settings for {} players", settingsMap.size());
        } catch (IOException e) {
            LOGGER.error("Failed to save player settings", e);
        }
    }

    /**
     * Speichert nur wenn Änderungen vorliegen
     */
    public static void saveIfNeeded() {
        if (needsSave) {
            save();
        }
    }

    /**
     * Holt die Einstellungen für einen Spieler (erstellt neue wenn nicht vorhanden)
     */
    public static PlayerSettings getSettings(UUID playerUUID) {
        String uuidStr = playerUUID.toString();
        return settingsMap.computeIfAbsent(uuidStr, k -> new PlayerSettings(playerUUID));
    }

    /**
     * Aktualisiert die Einstellungen für einen Spieler
     */
    public static void updateSettings(UUID playerUUID, PlayerSettings settings) {
        settings.setPlayerUUID(playerUUID.toString());
        settingsMap.put(playerUUID.toString(), settings);
        needsSave = true;
    }

    /**
     * Setzt eine spezifische Einstellung
     * OPTIMIERUNG: Setzt nur needsSave statt sofortigem save() - IncrementalSaveManager speichert periodisch
     */
    public static void setUtilityWarningsEnabled(UUID playerUUID, boolean enabled) {
        PlayerSettings settings = getSettings(playerUUID);
        settings.setUtilityWarningsEnabled(enabled);
        needsSave = true;
    }

    public static void setElectricityThreshold(UUID playerUUID, double threshold) {
        PlayerSettings settings = getSettings(playerUUID);
        settings.setElectricityWarningThreshold(threshold);
        needsSave = true;
    }

    public static void setWaterThreshold(UUID playerUUID, double threshold) {
        PlayerSettings settings = getSettings(playerUUID);
        settings.setWaterWarningThreshold(threshold);
        needsSave = true;
    }

    /** Clears all in-memory data so that the next world does not inherit data of the previous one. */
    public static void resetForNewWorld() {
        settingsMap.clear();
        needsSave = false;
    }
}
