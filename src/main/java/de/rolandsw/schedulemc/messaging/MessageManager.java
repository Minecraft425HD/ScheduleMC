package de.rolandsw.schedulemc.messaging;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.File;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Manages all messaging conversations and persistence
 *
 * Nutzt AbstractPersistenceManager für robuste Datenpersistenz
 */
public class MessageManager {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<UUID, Map<UUID, Conversation>> playerConversations = new ConcurrentHashMap<>();
    private static final Gson gson = GsonHelper.get();

    // Persistence-Manager (eliminiert ~180 Zeilen Duplikation)
    private static final MessagePersistenceManager persistence =
        new MessagePersistenceManager(() -> de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_messages.json"), gson);

    /**
     * Loads all conversations from JSON file
     */
    public static void loadMessages() {
        persistence.load();
    }

    /**
     * Saves all conversations to JSON file
     */
    public static void saveMessages() {
        persistence.save();
    }

    /**
     * Saves only if changes are present
     */
    public static void saveIfNeeded() {
        persistence.saveIfNeeded();
    }

    private static void markDirty() {
        persistence.markDirty();
    }

    private static volatile long serverClockOffset;

    /** Client side: server time minus client time, so "5m ago" labels do not depend on the client clock. */
    public static void setServerClockOffset(long offsetMs) {
        serverClockOffset = offsetMs;
    }

    /** Current time on the server's clock as far as the client knows it (message timestamps are server time). */
    public static long serverNow() {
        return System.currentTimeMillis() + serverClockOffset;
    }

    /** Messages per conversation / conversations per player that go into a client sync. */
    private static final int SYNC_MAX_MESSAGES = 100;
    private static final int SYNC_MAX_CONVERSATIONS = 50;

    /** Server side: the player's conversations for the client sync (newest conversations first). */
    public static String toSnapshotJson(UUID playerUUID) {
        com.google.gson.JsonArray arr = new com.google.gson.JsonArray();
        List<Conversation> list = getConversations(playerUUID);
        for (Conversation c : list.subList(0, Math.min(list.size(), SYNC_MAX_CONVERSATIONS))) {
            com.google.gson.JsonObject o = new com.google.gson.JsonObject();
            o.addProperty("id", c.getParticipantUUID().toString());
            o.addProperty("name", c.getParticipantName());
            o.addProperty("player", c.isPlayerParticipant());
            o.addProperty("rep", c.getReputation());
            o.addProperty("last", c.getLastMessageTime());
            o.addProperty("read", c.getLastReadTime());
            com.google.gson.JsonArray msgs = new com.google.gson.JsonArray();
            List<Message> all = c.getMessages();
            for (Message m : all.subList(Math.max(0, all.size() - SYNC_MAX_MESSAGES), all.size())) {
                com.google.gson.JsonObject mo = new com.google.gson.JsonObject();
                mo.addProperty("from", m.getSenderUUID().toString());
                mo.addProperty("n", m.getSenderName());
                mo.addProperty("c", m.getContent());
                mo.addProperty("t", m.getTimestamp());
                mo.addProperty("p", m.isPlayerSender());
                msgs.add(mo);
            }
            o.add("msgs", msgs);
            arr.add(o);
        }
        return arr.toString();
    }

    /**
     * Client side: merges the synced conversations into the local ones. Existing {@link Conversation}
     * objects are updated in place (an open chat keeps its reference); synced conversations that
     * disappeared on the server are removed, empty local ones are kept.
     */
    public static void applyClientSnapshot(UUID playerUUID, String json) {
        Map<UUID, Conversation> local = playerConversations.computeIfAbsent(playerUUID, k -> new ConcurrentHashMap<>());
        Set<UUID> seen = new HashSet<>();
        for (com.google.gson.JsonElement el : com.google.gson.JsonParser.parseString(json).getAsJsonArray()) {
            com.google.gson.JsonObject o = el.getAsJsonObject();
            UUID id = UUID.fromString(o.get("id").getAsString());
            seen.add(id);
            List<Message> msgs = new ArrayList<>();
            for (com.google.gson.JsonElement me : o.getAsJsonArray("msgs")) {
                com.google.gson.JsonObject mo = me.getAsJsonObject();
                msgs.add(new Message(UUID.fromString(mo.get("from").getAsString()), mo.get("n").getAsString(),
                    mo.get("c").getAsString(), mo.get("t").getAsLong(), mo.get("p").getAsBoolean()));
            }
            Conversation conv = local.get(id);
            if (conv == null) {
                conv = new Conversation(id, o.get("name").getAsString(), o.get("player").getAsBoolean());
                local.put(id, conv);
            }
            conv.replaceMessages(msgs, o.get("last").getAsLong(), o.get("rep").getAsInt(), o.get("read").getAsLong());
        }
        local.entrySet().removeIf(e -> !seen.contains(e.getKey()) && e.getValue().getMessageCount() > 0);
    }

    /**
     * Sends a message from one entity to another
     * OPTIMIERT: Wiederverwendung des Message-Objekts statt Duplikation
     */
    public static void sendMessage(UUID fromUUID, String fromName, boolean isFromPlayer,
                                   UUID toUUID, String toName, boolean isToPlayer, String content) {
        long timestamp = System.currentTimeMillis();

        // OPTIMIERT: Ein Message-Objekt für beide Konversationen (Message ist immutable)
        Message message = new Message(fromUUID, fromName, content, timestamp, isFromPlayer);

        // Add message to sender's conversation
        addMessageToConversation(fromUUID, toUUID, toName, isToPlayer, message);

        // Add message to receiver's conversation
        addMessageToConversation(toUUID, fromUUID, fromName, isFromPlayer, message);

        markDirty();
        de.rolandsw.schedulemc.messaging.network.PhoneSyncHandler.requestSync(fromUUID);
        de.rolandsw.schedulemc.messaging.network.PhoneSyncHandler.requestSync(toUUID);
        LOGGER.debug("Message sent from {} to {}", fromName, toName);
    }

    private static void addMessageToConversation(UUID ownerUUID, UUID participantUUID,
                                                 String participantName, boolean isPlayerParticipant,
                                                 Message message) {
        Map<UUID, Conversation> conversations =
                playerConversations.computeIfAbsent(ownerUUID, k -> new ConcurrentHashMap<>());

        Conversation conv = conversations.computeIfAbsent(participantUUID,
                k -> new Conversation(participantUUID, participantName, isPlayerParticipant));

        conv.addMessage(message);
        // What you write yourself is read
        if (message.getSenderUUID().equals(ownerUUID)) {
            conv.markAsRead();
        }
    }

    /** Marks the conversation of the player with the participant as read (persisted). */
    public static void markConversationRead(UUID playerUUID, UUID participantUUID) {
        Conversation conv = getConversation(playerUUID, participantUUID);
        if (conv != null && conv.getUnreadCount() > 0) {
            conv.markAsRead();
            markDirty();
        }
    }

    /**
     * Gets all conversations for a player, sorted by last message time
     */
    public static List<Conversation> getConversations(UUID playerUUID) {
        Map<UUID, Conversation> convMap = playerConversations.get(playerUUID);
        if (convMap == null) {
            return new ArrayList<>();
        }

        return convMap.values().stream()
            .sorted((a, b) -> Long.compare(b.getLastMessageTime(), a.getLastMessageTime()))
            .collect(Collectors.toList());
    }

    /**
     * Gets a specific conversation
     */
    public static Conversation getConversation(UUID playerUUID, UUID participantUUID) {
        Map<UUID, Conversation> convMap = playerConversations.get(playerUUID);
        return convMap != null ? convMap.get(participantUUID) : null;
    }

    /**
     * Gets or creates a conversation (used for opening chats with NPCs/players)
     */
    public static Conversation getOrCreateConversation(UUID playerUUID, UUID participantUUID,
                                                      String participantName, boolean isPlayerParticipant) {
        playerConversations.computeIfAbsent(playerUUID, k -> new ConcurrentHashMap<>());
        Map<UUID, Conversation> conversations = playerConversations.get(playerUUID);

        Conversation conv = conversations.get(participantUUID);
        if (conv == null) {
            conv = new Conversation(participantUUID, participantName, isPlayerParticipant);
            conversations.put(participantUUID, conv);
            markDirty();
            LOGGER.debug("Created new conversation: {} <-> {}", playerUUID, participantName);
        }

        return conv;
    }

    /**
     * Returns total unread message count for a player across all conversations
     */
    public static int getUnreadCount(UUID playerUUID) {
        Map<UUID, Conversation> convMap = playerConversations.get(playerUUID);
        if (convMap == null) return 0;
        return convMap.values().stream().mapToInt(Conversation::getUnreadCount).sum();
    }

    /**
     * Marks all conversations for a player as read
     */
    public static void markAllAsRead(UUID playerUUID) {
        Map<UUID, Conversation> convMap = playerConversations.get(playerUUID);
        if (convMap == null) return;
        convMap.values().forEach(Conversation::markAsRead);
    }

    /**
     * Deletes a specific message (identified by timestamp) from a conversation
     */
    public static boolean deleteMessage(UUID playerUUID, UUID participantUUID, long timestamp) {
        Map<UUID, Conversation> convMap = playerConversations.get(playerUUID);
        if (convMap == null) return false;
        Conversation conv = convMap.get(participantUUID);
        if (conv == null) return false;
        boolean removed = conv.removeMessage(timestamp);
        if (removed) markDirty();
        return removed;
    }

    /**
     * Deletes all messages in a conversation
     */
    public static void deleteAllMessages(UUID playerUUID, UUID participantUUID) {
        Map<UUID, Conversation> convMap = playerConversations.get(playerUUID);
        if (convMap == null) return;
        Conversation conv = convMap.get(participantUUID);
        if (conv != null) {
            conv.clearMessages();
            markDirty();
        }
    }

    /**
     * Returns total message count for a player across all conversations
     */
    public static int getTotalMessageCount(UUID playerUUID) {
        Map<UUID, Conversation> convMap = playerConversations.get(playerUUID);
        if (convMap == null) return 0;
        return convMap.values().stream().mapToInt(Conversation::getMessageCount).sum();
    }

    /**
     * Returns health status
     */
    public static boolean isHealthy() {
        return persistence.isHealthy();
    }

    /**
     * Returns last error message
     */
    @Nullable
    public static String getLastError() {
        return persistence.getLastError();
    }

    /**
     * Returns health info for monitoring
     */
    public static String getHealthInfo() {
        return persistence.getHealthInfo();
    }

    /**
     * Helper classes for JSON serialization
     */
    private static class ConversationData {
        String participantName;
        boolean isPlayerParticipant;
        int reputation;
        Long lastReadTime; // null in old saves
        List<MessageData> messages;
    }

    private static class MessageData {
        String senderUUID;
        String senderName;
        String content;
        long timestamp;
        boolean isPlayerSender;
    }

    /**
     * Innere Persistence-Manager-Klasse
     */
    private static class MessagePersistenceManager extends AbstractPersistenceManager<Map<String, Map<String, ConversationData>>> {

        public MessagePersistenceManager(java.util.function.Supplier<File> dataFile, Gson gson) {
            super(dataFile, gson);
        }

        @Override
        protected Type getDataType() {
            return new TypeToken<Map<String, Map<String, ConversationData>>>(){}.getType();
        }

        @Override
        protected void onDataLoaded(Map<String, Map<String, ConversationData>> data) {
            playerConversations.clear();

            int invalidCount = 0;
            int correctedCount = 0;

            // NULL CHECK
            if (data == null) {
                LOGGER.warn("Null data loaded for messages");
                invalidCount++;  // NOPMD
                return;
            }

            // Check collection size
            if (data.size() > 10000) {
                LOGGER.warn("Message data map size ({}) exceeds limit, potential corruption",
                    data.size());
                correctedCount++;
            }

            data.forEach((playerKey, conversations) -> {
                try {
                    // VALIDATE UUID STRING
                    if (playerKey == null || playerKey.isEmpty()) {
                        LOGGER.warn("Null/empty player UUID string in messages, skipping");
                        return;
                    }

                    // NULL CHECK
                    if (conversations == null) {
                        LOGGER.warn("Null conversations for player {}, skipping", playerKey);
                        return;
                    }

                    UUID playerUUID;
                    try {
                        playerUUID = UUID.fromString(playerKey);
                    } catch (IllegalArgumentException e) {
                        LOGGER.error("Invalid player UUID: {}", playerKey, e);
                        return;
                    }

                    Map<UUID, Conversation> convMap = new ConcurrentHashMap<>();

                    conversations.forEach((participantKey, convData) -> {
                        try {
                            // VALIDATE UUID STRING
                            if (participantKey == null || participantKey.isEmpty()) {
                                LOGGER.warn("Null/empty participant UUID string for player {}, skipping",
                                    playerUUID);
                                return;
                            }

                            // NULL CHECK
                            if (convData == null) {
                                LOGGER.warn("Null conversation data for player {} participant {}, skipping",
                                    playerUUID, participantKey);
                                return;
                            }

                            UUID participantUUID;
                            try {
                                participantUUID = UUID.fromString(participantKey);
                            } catch (IllegalArgumentException e) {
                                LOGGER.error("Invalid participant UUID: {}", participantKey, e);
                                return;
                            }

                            // VALIDATE PARTICIPANT NAME
                            String participantName = convData.participantName;
                            if (participantName == null || participantName.isEmpty()) {
                                participantName = "Unknown";
                            } else if (participantName.length() > 100) {
                                participantName = participantName.substring(0, 100);
                            }

                            Conversation conv = new Conversation(
                                participantUUID,
                                participantName,
                                convData.isPlayerParticipant
                            );

                            // VALIDATE REPUTATION (-100 to 100)
                            int reputation = convData.reputation;
                            if (reputation < -100 || reputation > 100) {
                                reputation = Math.max(-100, Math.min(100, reputation));
                            }
                            conv.setReputation(reputation);

                            // VALIDATE MESSAGES
                            if (convData.messages != null) {
                                convData.messages.forEach(msgData -> {
                                    try {
                                        if (msgData == null) return;

                                        // VALIDATE SENDER UUID
                                        if (msgData.senderUUID == null || msgData.senderUUID.isEmpty()) {
                                            return;
                                        }

                                        UUID senderUUID;
                                        try {
                                            senderUUID = UUID.fromString(msgData.senderUUID);
                                        } catch (IllegalArgumentException e) {
                                            return;
                                        }

                                        // VALIDATE MESSAGE CONTENT
                                        String content = msgData.content;
                                        if (content == null) content = "";
                                        if (content.length() > 500) {
                                            content = content.substring(0, 500);
                                        }

                                        // VALIDATE SENDER NAME
                                        String senderName = msgData.senderName;
                                        if (senderName == null || senderName.isEmpty()) {
                                            senderName = "Unknown";
                                        } else if (senderName.length() > 100) {
                                            senderName = senderName.substring(0, 100);
                                        }

                                        // VALIDATE TIMESTAMP (>= 0)
                                        long timestamp = msgData.timestamp;
                                        if (timestamp < 0) {
                                            timestamp = 0;
                                        }

                                        Message msg = new Message(
                                            senderUUID,
                                            senderName,
                                            content,
                                            timestamp,
                                            msgData.isPlayerSender
                                        );
                                        conv.addMessage(msg);
                                    } catch (Exception e) {
                                        LOGGER.error("Error loading message", e);
                                    }
                                });
                            }

                            if (convData.lastReadTime != null) {
                                conv.setLastReadTime(Math.max(0, convData.lastReadTime));
                            } else {
                                conv.markAsRead(); // old save without read state: nothing is unread
                            }

                            convMap.put(participantUUID, conv);
                        } catch (IllegalArgumentException e) {
                            LOGGER.error("Invalid participant UUID: {}", participantKey, e);
                        }
                    });

                    playerConversations.put(playerUUID, convMap);
                } catch (IllegalArgumentException e) {
                    LOGGER.error("Invalid player UUID: {}", playerKey, e);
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
        protected Map<String, Map<String, ConversationData>> getCurrentData() {
            Map<String, Map<String, ConversationData>> saveMap = new HashMap<>();  // NOPMD

            playerConversations.forEach((playerUUID, conversations) -> {
                Map<String, ConversationData> convMap = new HashMap<>();  // NOPMD

                conversations.forEach((participantUUID, conv) -> {
                    ConversationData data = new ConversationData();
                    data.participantName = conv.getParticipantName();
                    data.isPlayerParticipant = conv.isPlayerParticipant();
                    data.reputation = conv.getReputation();
                    data.lastReadTime = conv.getLastReadTime();
                    data.messages = new ArrayList<>();

                    conv.getMessages().forEach(msg -> {
                        MessageData msgData = new MessageData();
                        msgData.senderUUID = msg.getSenderUUID().toString();
                        msgData.senderName = msg.getSenderName();
                        msgData.content = msg.getContent();
                        msgData.timestamp = msg.getTimestamp();
                        msgData.isPlayerSender = msg.isPlayerSender();
                        data.messages.add(msgData);
                    });

                    convMap.put(participantUUID.toString(), data);
                });

                saveMap.put(playerUUID.toString(), convMap);
            });

            return saveMap;
        }

        @Override
        protected String getComponentName() {
            return "Message System";
        }

        @Override
        protected String getHealthDetails() {
            int totalConversations = playerConversations.values().stream()
                .mapToInt(Map::size)
                .sum();
            return String.format("%d players, %d conversations", playerConversations.size(), totalConversations);
        }

        @Override
        protected void onCriticalLoadFailure() {
            playerConversations.clear();
        }
    }

    /** Clears all in-memory data so that the next world does not inherit data of the previous one. */
    public static void resetForNewWorld() {
        playerConversations.clear();
        persistence.resetPersistenceState();
    }
}
