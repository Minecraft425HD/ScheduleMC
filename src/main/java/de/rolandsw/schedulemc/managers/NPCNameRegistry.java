package de.rolandsw.schedulemc.managers;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.util.GsonHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * NPCNameRegistry - Verwaltet eindeutige NPC-Namen
 *
 * Features:
 * - Globale Name-Registrierung (verhindert Duplikate)
 * - Name → Entity-ID Mapping
 * - Persistenz über Server-Neustarts
 * - Thread-safe Operations
 */
public class NPCNameRegistry {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, Integer> nameToEntityId = new ConcurrentHashMap<>();
    private static File dataFile() {
        return de.rolandsw.schedulemc.util.WorldPaths.file("npc_names.json");
    }
    private static final Gson GSON = GsonHelper.get();

    // SICHERHEIT: volatile für Memory Visibility zwischen Threads
    private static volatile boolean dirty = false;

    // ═══════════════════════════════════════════════════════════
    // REGISTRIERUNG
    // ═══════════════════════════════════════════════════════════

    /**
     * Registriert einen NPC-Namen
     *
     * @param name Der NPC-Name
     * @param entityId Die Entity-ID des NPCs
     * @return true wenn erfolgreich registriert, false wenn Name bereits existiert
     */
    public static boolean registerName(String name, int entityId) {
        if (name == null || name.isBlank()) {
            return false;
        }

        String normalizedName = name.trim();

        // Prüfe ob Name bereits existiert
        if (nameToEntityId.containsKey(normalizedName)) {
            LOGGER.warn("NPC name already taken: {}", normalizedName);
            return false;
        }

        nameToEntityId.put(normalizedName, entityId);
        dirty = true;

        LOGGER.info("NPC registriert: {} (Entity-ID: {})", normalizedName, entityId);

        return true;
    }

    /**
     * Entfernt einen NPC-Namen aus der Registrierung
     *
     * @param name Der zu entfernende Name
     */
    public static void unregisterName(String name) {
        if (name == null) return;

        String normalizedName = name.trim();
        synchronized (NPCNameRegistry.class) {
            if (nameToEntityId.remove(normalizedName) != null) {
                dirty = true;
                LOGGER.info("NPC name removed: {}", normalizedName);
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // SUCHE & VALIDIERUNG
    // ═══════════════════════════════════════════════════════════

    /**
     * Prüft ob ein Name bereits registriert ist
     *
     * @param name Der zu prüfende Name
     * @return true wenn Name bereits existiert
     */
    public static boolean isNameTaken(String name) {
        if (name == null) return false;  // NOPMD
        return nameToEntityId.containsKey(name.trim());
    }

    /**
     * Gibt die Entity-ID für einen Namen zurück
     *
     * @param name Der NPC-Name
     * @return Die Entity-ID oder null wenn nicht gefunden
     */
    public static Integer getEntityId(String name) {
        if (name == null) return null;
        return nameToEntityId.get(name.trim());
    }

    /**
     * Sucht einen NPC nach Namen in einem ServerLevel
     *
     * @param name Der NPC-Name
     * @param level Das ServerLevel
     * @return Der gefundene CustomNPCEntity oder null
     */
    public static CustomNPCEntity findNPCByName(String name, ServerLevel level) {
        if (name == null) return null;
        String wanted = name.trim();
        Integer entityId = getEntityId(wanted);
        if (entityId != null && level.getEntity(entityId) instanceof CustomNPCEntity npc
                && wanted.equals(npc.getNpcName())) {
            return npc;
        }

        // Entity IDs are only valid until the world is reloaded: search by name and remember the new ID.
        // Nothing is removed if there is no match, the NPC may simply be in an unloaded chunk.
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof CustomNPCEntity npc && wanted.equals(npc.getNpcName())) {
                nameToEntityId.put(wanted, npc.getId());
                dirty = true;
                return npc;
            }
        }
        return null;
    }

    /** Called when a registered NPC is loaded again and therefore has a new entity ID. */
    public static void updateEntityId(String name, int entityId) {
        if (name != null && nameToEntityId.replace(name.trim(), entityId) != null) {
            dirty = true;
        }
    }

    /**
     * Gibt alle registrierten NPC-Namen zurück
     *
     * @return Set aller Namen
     */
    public static Set<String> getAllNames() {
        return new HashSet<>(nameToEntityId.keySet());
    }

    /**
     * Gibt alle registrierten NPC-Namen als sortierte Liste zurück
     *
     * @return Sortierte Liste aller Namen
     */
    public static List<String> getAllNamesSorted() {
        List<String> names = new ArrayList<>(nameToEntityId.keySet());
        Collections.sort(names);
        return names;
    }

    // ═══════════════════════════════════════════════════════════
    // PERSISTENZ
    // ═══════════════════════════════════════════════════════════

    /**
     * Lädt die NPC-Namen aus der Datei
     */
    public static void loadRegistry() {
        try {
            if (!dataFile().exists()) {
                LOGGER.info("NPC name file does not exist, creating new one");
                dataFile().getParentFile().mkdirs();
                saveRegistry();
                return;
            }

            Type mapType = new TypeToken<Map<String, Integer>>(){}.getType();

            try (BufferedReader reader = Files.newBufferedReader(dataFile().toPath(), StandardCharsets.UTF_8)) {
                Map<String, Integer> loaded = GSON.fromJson(reader, mapType);

                if (loaded != null) {
                    nameToEntityId.clear();
                    nameToEntityId.putAll(loaded);
                    LOGGER.info("NPC names loaded: {} NPCs", nameToEntityId.size());
                } else {
                    LOGGER.warn("Leere NPC-Namen-Datei");
                }
            }

            dirty = false;

        } catch (Exception e) {
            LOGGER.error("Error loading NPC names", e);
        }
    }

    /**
     * Speichert die NPC-Namen in eine Datei
     */
    public static void saveRegistry() {
        try {
            dataFile().getParentFile().mkdirs();

            // Atomic write: temp file + move
            File tempFile = new File(dataFile().getParent(), dataFile().getName() + ".tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(tempFile.toPath(), StandardCharsets.UTF_8)) {
                GSON.toJson(nameToEntityId, writer);
                writer.flush();
            }
            Files.move(tempFile.toPath(), dataFile().toPath(),
                StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);

            dirty = false;
            LOGGER.info("NPC names saved: {} NPCs", nameToEntityId.size());

        } catch (Exception e) {
            LOGGER.error("Error saving NPC names", e);
        }
    }

    /**
     * Speichert nur wenn Änderungen vorhanden (dirty)
     */
    public static void saveIfNeeded() {
        if (dirty) {
            saveRegistry();
        }
    }

    /**
     * Bereinigt ungültige Einträge (NPCs die nicht mehr existieren)
     *
     * @param level Das ServerLevel zum Prüfen
     */
    public static void cleanup(ServerLevel level) {
        List<String> toRemove = new ArrayList<>();

        for (Map.Entry<String, Integer> entry : nameToEntityId.entrySet()) {
            Entity entity = level.getEntity(entry.getValue());
            if (!(entity instanceof CustomNPCEntity)) {
                toRemove.add(entry.getKey());
            }
        }

        if (!toRemove.isEmpty()) {
            for (String name : toRemove) {
                unregisterName(name);
            }
            LOGGER.info("NPC names cleaned: {} invalid entries removed", toRemove.size());
        }
    }

    /**
     * Löscht alle Einträge (für Tests/Debug)
     */
    public static void clear() {
        nameToEntityId.clear();
        dirty = true;
        LOGGER.warn("NPC-Namen-Registry geleert!");
    }

    /**
     * Gibt die Anzahl registrierter NPCs zurück
     */
    public static int size() {
        return nameToEntityId.size();
    }

    /** Clears all in-memory data so that the next world does not inherit data of the previous one. */
    public static void resetForNewWorld() {
        nameToEntityId.clear();
        dirty = false;
    }
}
