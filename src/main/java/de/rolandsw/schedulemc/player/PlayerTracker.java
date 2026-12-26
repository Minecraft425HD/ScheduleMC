package de.rolandsw.schedulemc.player;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import org.slf4j.Logger;

import java.io.File;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Tracks all players who have ever joined the server
 * Used by Contacts App to display all available contacts
 */
public class PlayerTracker {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<UUID, PlayerContact> playerContacts = new ConcurrentHashMap<>();
    private static final Gson gson = GsonHelper.get();

    private static final PlayerContactPersistenceManager persistence =
        new PlayerContactPersistenceManager(() -> de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_player_contacts.json"), gson);

    /**
     * Loads all player contacts from JSON file
     */
    public static void load() {
        persistence.load();
    }

    /**
     * Saves all player contacts to JSON file
     */
    public static void save() {
        persistence.save();
    }

    /**
     * Saves only if changes are present
     */
    public static void saveIfNeeded() {
        persistence.saveIfNeeded();
    }

    private static volatile int revision;

    /** Changes with every change of the contact list; used to sync it only then. */
    public static int getRevision() {
        return revision;
    }

    private static void markDirty() {
        revision++;
        persistence.markDirty();
    }

    /**
     * Registers a player when they join the server
     */
    public static void registerPlayer(UUID uuid, String name) {
        PlayerContact contact = playerContacts.get(uuid);
        if (contact == null) {
            contact = new PlayerContact(uuid, name);
            playerContacts.put(uuid, contact);
            markDirty();
            LOGGER.info("Registered new player contact: {} ({})", name, uuid);
        } else {
            // Update name if changed
            if (!contact.getName().equals(name)) {
                String oldName = contact.getName();
                contact.setName(name);
                markDirty();
                LOGGER.info("Updated player name: {} -> {} ({})", oldName, name, uuid);
            }
        }

        // Update last seen time (nur markDirty wenn >5min seit letztem Seen - reduziert Disk-IO)
        long now = System.currentTimeMillis();
        if (now - contact.getLastSeen() > 5 * 60 * 1000L) {
            contact.setLastSeen(now);
            markDirty();
        }
    }

    /**
     * Gets all registered player contacts, sorted alphabetically
     */
    public static List<PlayerContact> getAllContacts() {
        return playerContacts.values().stream()
            .sorted(Comparator.comparing(PlayerContact::getName))
            .collect(Collectors.toList());
    }

    /** Spieler, der schon einmal auf dem Server war; null, wenn der Name unbekannt ist. */
    public static PlayerContact findByName(String name) {
        for (PlayerContact contact : playerContacts.values()) {
            if (contact.getName().equalsIgnoreCase(name)) return contact;
        }
        return null;
    }

    private static final int SYNC_MAX_CONTACTS = 1000;

    /** Server side: the contact list for the client sync. */
    public static String toSnapshotJson() {
        com.google.gson.JsonArray arr = new com.google.gson.JsonArray();
        List<PlayerContact> all = getAllContacts();
        for (PlayerContact c : all.subList(0, Math.min(all.size(), SYNC_MAX_CONTACTS))) {
            com.google.gson.JsonObject o = new com.google.gson.JsonObject();
            o.addProperty("id", c.getUuid().toString());
            o.addProperty("name", c.getName());
            o.addProperty("seen", c.getLastSeen());
            arr.add(o);
        }
        return arr.toString();
    }

    /** Client side: replaces the local contact list with the synced one. */
    public static void applyClientSnapshot(String json) {
        Map<UUID, PlayerContact> fresh = new HashMap<>();
        for (com.google.gson.JsonElement el : com.google.gson.JsonParser.parseString(json).getAsJsonArray()) {
            com.google.gson.JsonObject o = el.getAsJsonObject();
            PlayerContact c = new PlayerContact(UUID.fromString(o.get("id").getAsString()), o.get("name").getAsString());
            c.setLastSeen(o.get("seen").getAsLong());
            fresh.put(c.getUuid(), c);
        }
        playerContacts.keySet().retainAll(fresh.keySet());
        playerContacts.putAll(fresh);
    }

    /**
     * Gets a specific player contact
     */
    public static PlayerContact getContact(UUID uuid) {
        return playerContacts.get(uuid);
    }

    /**
     * Simple player contact data class
     */
    public static class PlayerContact {
        private final UUID uuid;
        private String name;
        private long lastSeen;

        public PlayerContact(UUID uuid, String name) {
            this.uuid = uuid;
            this.name = name;
            this.lastSeen = System.currentTimeMillis();
        }

        public UUID getUuid() {
            return uuid;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public long getLastSeen() {
            return lastSeen;
        }

        public void setLastSeen(long lastSeen) {
            this.lastSeen = lastSeen;
        }
    }

    /**
     * Data class for JSON serialization
     */
    private static class PlayerContactData {
        String name;
        long lastSeen;
    }

    /**
     * Persistence manager for player contacts
     */
    private static class PlayerContactPersistenceManager extends AbstractPersistenceManager<Map<String, PlayerContactData>> {

        public PlayerContactPersistenceManager(java.util.function.Supplier<File> dataFile, Gson gson) {
            super(dataFile, gson);
        }

        @Override
        protected Type getDataType() {
            return new TypeToken<Map<String, PlayerContactData>>(){}.getType();
        }

        @Override
        protected void onDataLoaded(Map<String, PlayerContactData> data) {
            playerContacts.clear();
            revision++;

            int invalidCount = 0;
            int correctedCount = 0;

            // NULL CHECK
            if (data == null) {
                LOGGER.warn("Null data loaded for player contacts");
                invalidCount++;  // NOPMD
                return;
            }

            // Check collection size
            if (data.size() > 10000) {
                LOGGER.warn("Player contacts map size ({}) exceeds limit, potential corruption",
                    data.size());
                correctedCount++;
            }

            data.forEach((uuidStr, contactData) -> {
                try {
                    // VALIDATE UUID STRING
                    if (uuidStr == null || uuidStr.isEmpty()) {
                        LOGGER.warn("Null/empty UUID string in player contacts, skipping");
                        return;
                    }

                    // NULL CHECK
                    if (contactData == null) {
                        LOGGER.warn("Null contact data for UUID {}, skipping", uuidStr);
                        return;
                    }

                    UUID uuid;
                    try {
                        uuid = UUID.fromString(uuidStr);
                    } catch (IllegalArgumentException e) {
                        LOGGER.error("Invalid UUID in player contacts: {}", uuidStr, e);
                        return;
                    }

                    // VALIDATE NAME
                    if (contactData.name == null || contactData.name.isEmpty()) {
                        LOGGER.warn("Player contact {} has null/empty name, setting default", uuid);
                        contactData.name = "Unknown Player";
                        markDirty(); // Re-save corrected data
                    } else if (contactData.name.length() > 100) {
                        LOGGER.warn("Player contact {} name too long ({} chars), truncating",
                            uuid, contactData.name.length());
                        contactData.name = contactData.name.substring(0, 100);
                        markDirty(); // Re-save corrected data
                    }

                    // VALIDATE LAST SEEN (>= 0)
                    if (contactData.lastSeen < 0) {
                        LOGGER.warn("Player contact {} has negative lastSeen {}, resetting to 0",
                            uuid, contactData.lastSeen);
                        contactData.lastSeen = 0;
                        markDirty(); // Re-save corrected data
                    }

                    PlayerContact contact = new PlayerContact(uuid, contactData.name);
                    contact.setLastSeen(contactData.lastSeen);
                    playerContacts.put(uuid, contact);
                } catch (IllegalArgumentException e) {
                    LOGGER.error("Invalid UUID in player contacts: {}", uuidStr, e);
                }
            });

            // SUMMARY
            if (invalidCount > 0 || correctedCount > 0) {
                LOGGER.warn("Data validation: {} invalid entries, {} corrected entries",
                    invalidCount, correctedCount);
                if (correctedCount > 0) {
                    markDirty(); // Re-save corrected data
                }
            }
        }

        @Override
        protected Map<String, PlayerContactData> getCurrentData() {
            Map<String, PlayerContactData> saveMap = new HashMap<>();  // NOPMD

            playerContacts.forEach((uuid, contact) -> {
                PlayerContactData data = new PlayerContactData();
                data.name = contact.getName();
                data.lastSeen = contact.getLastSeen();
                saveMap.put(uuid.toString(), data);
            });

            return saveMap;
        }

        @Override
        protected String getComponentName() {
            return "Player Contact Tracker";
        }

        @Override
        protected String getHealthDetails() {
            return String.format("%d registered contacts", playerContacts.size());
        }

        @Override
        protected void onCriticalLoadFailure() {
            playerContacts.clear();
        }
    }

    /** Clears all in-memory data so that the next world does not inherit data of the previous one. */
    public static void resetForNewWorld() {
        playerContacts.clear();
        revision++;
        persistence.resetPersistenceState();
    }
}
