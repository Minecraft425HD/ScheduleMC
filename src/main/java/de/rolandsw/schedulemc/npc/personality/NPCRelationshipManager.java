package de.rolandsw.schedulemc.npc.personality;

import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import net.minecraft.server.MinecraftServer;

import javax.annotation.Nullable;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * NPC Relationship Manager - Verwaltet alle NPC-Spieler Beziehungen mit JSON-Persistenz
 *
 * Features:
 * - Beziehungstracking zwischen NPCs und Spielern
 * - Persistence (JSON)
 * - Lookup-Performance-Optimierung
 */
public class NPCRelationshipManager extends AbstractPersistenceManager<NPCRelationshipManager.NPCRelationshipManagerData> {

    // ═══════════════════════════════════════════════════════════
    // SINGLETON
    // ═══════════════════════════════════════════════════════════

    private static volatile NPCRelationshipManager instance;
    private static final Object INSTANCE_LOCK = new Object();

    @Nullable
    public static NPCRelationshipManager getInstance() {
        return instance;
    }

    public static NPCRelationshipManager initialize(MinecraftServer server) {
        NPCRelationshipManager result = instance;
        if (result == null) {
            synchronized (INSTANCE_LOCK) {
                result = instance;
                if (result == null) {
                    instance = result = new NPCRelationshipManager(server);
                }
            }
        }
        return result;
    }

    // ═══════════════════════════════════════════════════════════
    // DATA
    // ═══════════════════════════════════════════════════════════

    /**
     * Relationships: "npcId:playerId" → NPCRelationship
     */
    private final Map<String, NPCRelationship> relationships = new ConcurrentHashMap<>();

    /**
     * Index: PlayerId → Set<NPCId> (für schnellen Lookup)
     */
    private final Map<UUID, Set<UUID>> playerToNPCs = new ConcurrentHashMap<>();

    /**
     * Index: NPCId → Set<PlayerId> (für schnellen Lookup)
     */
    private final Map<UUID, Set<UUID>> npcToPlayers = new ConcurrentHashMap<>();

    // ═══════════════════════════════════════════════════════════
    // CONSTRUCTOR
    // ═══════════════════════════════════════════════════════════

    private NPCRelationshipManager(MinecraftServer server) {
        super(
            de.rolandsw.schedulemc.util.WorldPaths.file("npc_life_relationships.json"),
            GsonHelper.get()
        );
        load();
    }

    // ═══════════════════════════════════════════════════════════
    // RELATIONSHIP MANAGEMENT
    // ═══════════════════════════════════════════════════════════

    /**
     * Applies a relationship event (purchase, theft, attack ...) if the manager is available.
     */
    public static void apply(@Nullable UUID npcId, @Nullable UUID playerId,
                             java.util.function.Consumer<NPCRelationship> action) {
        NPCRelationshipManager manager = getInstance();
        if (manager == null || npcId == null || playerId == null) return;
        action.accept(manager.getOrCreateRelationship(npcId, playerId));
        manager.markDirty();
    }

    /** Price modifier (0.8 - 1.5) of the relationship between an NPC and a player; 1.0 if unavailable. */
    public static double getPriceModifier(@Nullable UUID npcId, @Nullable UUID playerId) {
        NPCRelationshipManager manager = getInstance();
        if (manager == null || npcId == null || playerId == null) return 1.0;
        return manager.getOrCreateRelationship(npcId, playerId).getPriceModifier();
    }

    /**
     * Holt oder erstellt Relationship
     */
    public NPCRelationship getOrCreateRelationship(UUID npcId, UUID playerId) {
        String key = makeKey(npcId, playerId);

        return relationships.computeIfAbsent(key, k -> {
            NPCRelationship rel = new NPCRelationship(npcId, playerId);

            // Update Indices
            playerToNPCs.computeIfAbsent(playerId, p -> ConcurrentHashMap.newKeySet()).add(npcId);
            npcToPlayers.computeIfAbsent(npcId, n -> ConcurrentHashMap.newKeySet()).add(playerId);

            markDirty();
            return rel;
        });
    }

    // ═══════════════════════════════════════════════════════════
    // HELPER METHODS
    // ═══════════════════════════════════════════════════════════

    private String makeKey(UUID npcId, UUID playerId) {
        return npcId.toString() + ":" + playerId.toString();
    }

    // ═══════════════════════════════════════════════════════════
    // STATISTICS
    // ═══════════════════════════════════════════════════════════

    public int getPlayerCount() {
        return playerToNPCs.size();
    }

    public int getNPCCount() {
        return npcToPlayers.size();
    }

    // ═══════════════════════════════════════════════════════════
    // ABSTRACT PERSISTENCE MANAGER IMPLEMENTATION
    // ═══════════════════════════════════════════════════════════

    @Override
    protected Type getDataType() {
        return new TypeToken<NPCRelationshipManagerData>(){}.getType();
    }

    @Override
    protected void onDataLoaded(NPCRelationshipManagerData data) {
        relationships.clear();
        playerToNPCs.clear();
        npcToPlayers.clear();

        int invalidCount = 0;
        int correctedCount = 0;

        if (data.relationships != null) {
            // Check collection size
            if (data.relationships.size() > 100000) {
                LOGGER.warn("Relationships list size ({}) exceeds limit, potential corruption",
                    data.relationships.size());
                correctedCount++;
            }

            for (SerializedRelationship sr : data.relationships) {
                try {
                    // NULL CHECK
                    if (sr == null) {
                        LOGGER.warn("Null serialized relationship, skipping");
                        invalidCount++;
                        continue;
                    }

                    // VALIDATE UUIDs
                    if (sr.npcId == null || sr.npcId.isEmpty()) {
                        LOGGER.warn("Null/empty NPC ID in relationship, skipping");
                        invalidCount++;
                        continue;
                    }
                    if (sr.playerId == null || sr.playerId.isEmpty()) {
                        LOGGER.warn("Null/empty player ID in relationship, skipping");
                        invalidCount++;
                        continue;
                    }

                    UUID npcId;
                    UUID playerId;
                    try {
                        npcId = UUID.fromString(sr.npcId);
                        playerId = UUID.fromString(sr.playerId);
                    } catch (IllegalArgumentException e) {
                        LOGGER.warn("Invalid UUID in relationship (npc: {}, player: {}), skipping",
                            sr.npcId, sr.playerId);
                        invalidCount++;
                        continue;
                    }

                    NPCRelationship rel = new NPCRelationship(npcId, playerId);

                    // VALIDATE RELATIONSHIP LEVEL
                    if (sr.relationshipLevel < -100 || sr.relationshipLevel > 100) {
                        LOGGER.warn("Relationship level {} out of range for NPC {} and player {}, clamping to -100/100",
                            sr.relationshipLevel, npcId, playerId);
                        sr.relationshipLevel = Math.max(-100, Math.min(100, sr.relationshipLevel));
                        correctedCount++;
                    }

                    rel.setRelationshipLevel(sr.relationshipLevel);
                    rel.restoreCounts(sr.totalPurchases, sr.totalSales, sr.timesStolen, sr.timesHelped);

                    String key = makeKey(npcId, playerId);
                    relationships.put(key, rel);

                    // Update Indices
                    playerToNPCs.computeIfAbsent(playerId, p -> ConcurrentHashMap.newKeySet()).add(npcId);
                    npcToPlayers.computeIfAbsent(npcId, n -> ConcurrentHashMap.newKeySet()).add(playerId);

                } catch (Exception e) {
                    LOGGER.error("Error loading relationship: {}", sr, e);
                    invalidCount++;
                }
            }
        }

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
    protected NPCRelationshipManagerData getCurrentData() {
        NPCRelationshipManagerData data = new NPCRelationshipManagerData();
        data.relationships = new ArrayList<>();

        for (NPCRelationship rel : relationships.values()) {
            data.relationships.add(new SerializedRelationship(
                rel.getNpcId().toString(),
                rel.getPlayerId().toString(),
                rel.getRelationshipLevel()
            ).counts(rel)); 
        }

        return data;
    }

    @Override
    protected String getComponentName() {
        return "NPCRelationshipManager";
    }

    @Override
    protected String getHealthDetails() {
        return String.format("%d relationships, %d players, %d NPCs",
            relationships.size(), playerToNPCs.size(), npcToPlayers.size());
    }

    @Override
    protected void onCriticalLoadFailure() {
        relationships.clear();
        playerToNPCs.clear();
        npcToPlayers.clear();
    }

    // ═══════════════════════════════════════════════════════════
    // DATA CLASSES FOR JSON SERIALIZATION
    // ═══════════════════════════════════════════════════════════

    public static class NPCRelationshipManagerData {
        public List<SerializedRelationship> relationships;
    }

    public static class SerializedRelationship {
        public String npcId;
        public String playerId;
        public int relationshipLevel;
        public int totalPurchases;
        public int totalSales;
        public int timesStolen;
        public int timesHelped;

        SerializedRelationship counts(NPCRelationship rel) {
            this.totalPurchases = rel.getTotalPurchases();
            this.totalSales = rel.getTotalSales();
            this.timesStolen = rel.getTimesStolen();
            this.timesHelped = rel.getTimesHelped();
            return this;
        }

        public SerializedRelationship(String npcId, String playerId, int relationshipLevel) {
            this.npcId = npcId;
            this.playerId = playerId;
            this.relationshipLevel = relationshipLevel;
        }
    }

    // ═══════════════════════════════════════════════════════════
    // UTILITY
    // ═══════════════════════════════════════════════════════════

    public void clearAll() {
        relationships.clear();
        playerToNPCs.clear();
        npcToPlayers.clear();
        markDirty();
        LOGGER.warn("All relationships cleared!");
    }

    public void printStatus() {
        LOGGER.info("═══ NPCRelationshipManager Status ═══");
        LOGGER.info("Total Relationships: {}", relationships.size());
        LOGGER.info("Players with Relationships: {}", playerToNPCs.size());
        LOGGER.info("NPCs with Relationships: {}", npcToPlayers.size());
        LOGGER.info("═══════════════════════════════════════");
    }

    /** Drops the singleton so that the next world starts with fresh state and its own data files. */
    public static synchronized void resetInstance() {
        instance = null;
    }
}
