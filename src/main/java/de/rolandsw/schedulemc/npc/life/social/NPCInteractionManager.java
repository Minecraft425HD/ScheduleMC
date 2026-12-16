package de.rolandsw.schedulemc.npc.life.social;

import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * NPCInteractionManager - Verwaltet Interaktionen zwischen NPCs mit JSON-Persistenz
 *
 * Features:
 * - Warnsystem (NPCs warnen sich vor Gefahren)
 * - Handel zwischen NPCs
 * - Soziale Interaktionen (Gespräche, Grüße)
 * - Gerüchte verbreiten
 */
public class NPCInteractionManager extends AbstractPersistenceManager<Map<String, Object>> {

    // ═══════════════════════════════════════════════════════════
    // SINGLETON
    // ═══════════════════════════════════════════════════════════

    private static volatile NPCInteractionManager instance;
    private static final Object INSTANCE_LOCK = new Object();

    @Nullable
    public static NPCInteractionManager getInstance() {
        return instance;
    }

    public static NPCInteractionManager initialize(MinecraftServer server) {
        NPCInteractionManager result = instance;
        if (result == null) {
            synchronized (INSTANCE_LOCK) {
                result = instance;
                if (result == null) {
                    instance = result = new NPCInteractionManager(server);
                }
            }
        }
        return result;
    }

    /**
     * Helper method for level-based access.
     * Note: Manager is server-wide, not per-level.
     */
    public static NPCInteractionManager getManager(ServerLevel level) {
        return getInstance();
    }

    // ═══════════════════════════════════════════════════════════
    // CONSTANTS
    // ═══════════════════════════════════════════════════════════

    /** Maximale Distanz für NPC-NPC Interaktionen (in Blöcken) */
    public static final double INTERACTION_RANGE = 8.0;

    /** Cooldown zwischen Interaktionen (in Ticks) */
    public static final int INTERACTION_COOLDOWN = 600; // 30 Sekunden

    // ═══════════════════════════════════════════════════════════
    // DATA
    // ═══════════════════════════════════════════════════════════

    /** Aktive Interaktionen: NPC UUID -> InteractionContext (TRANSIENT - nicht persistiert) */
    private final Map<UUID, InteractionContext> activeInteractions = new ConcurrentHashMap<>();

    /** Cooldowns: NPC UUID Pair -> Ticks until can interact again (TRANSIENT - nicht persistiert) */
    private final Map<String, Integer> interactionCooldowns = new ConcurrentHashMap<>();

    // ═══════════════════════════════════════════════════════════
    // CONSTRUCTOR
    // ═══════════════════════════════════════════════════════════

    private NPCInteractionManager(MinecraftServer server) {
        super(
            de.rolandsw.schedulemc.util.WorldPaths.file("npc_life_interactions.json"),
            GsonHelper.get()
        );
        load();
    }

    // ═══════════════════════════════════════════════════════════
    // TICK / UPDATE
    // ═══════════════════════════════════════════════════════════

    /**
     * Wird jeden Tick aufgerufen
     */
    public void tick() {
        // Cooldowns verringern
        // Expliziter Iterator statt removeIf+setValue: setValue innerhalb von removeIf ist
        // ein spezifizierter Seiteneffekt, der von ConcurrentHashMap nicht unterstützt wird.
        Iterator<Map.Entry<String, Integer>> cooldownIter = interactionCooldowns.entrySet().iterator();
        while (cooldownIter.hasNext()) {
            Map.Entry<String, Integer> e = cooldownIter.next();
            int newVal = e.getValue() - 1;
            if (newVal <= 0) {
                cooldownIter.remove();
            } else {
                e.setValue(newVal);
            }
        }

        // Aktive Interaktionen ticken
        activeInteractions.entrySet().removeIf(e -> {
            e.getValue().tick();
            return e.getValue().isFinished();
        });
    }

    // ═══════════════════════════════════════════════════════════
    // WARNING SYSTEM
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // NPC TRADING
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // SOCIAL INTERACTIONS
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // UTILITY METHODS
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // ABSTRACT PERSISTENCE MANAGER IMPLEMENTATION
    // ═══════════════════════════════════════════════════════════

    @Override
    protected Type getDataType() {
        return new TypeToken<Map<String, Object>>(){}.getType();
    }

    @Override
    protected void onDataLoaded(Map<String, Object> data) {
        // Keine persistenten Daten - aktive Interaktionen und Cooldowns
        // werden bei Level-Load automatisch zurückgesetzt
        activeInteractions.clear();
        interactionCooldowns.clear();

        int invalidCount = 0;
        int correctedCount = 0;

        // NULL CHECK
        if (data == null) {
            LOGGER.warn("Null data loaded, using defaults");
            invalidCount++;
        } else if (!data.isEmpty()) {
            // If data is not empty, log a warning since we don't persist data
            LOGGER.warn("Unexpected data loaded ({}), ignoring - no persistent data expected",
                data.size());
            correctedCount++;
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
    protected Map<String, Object> getCurrentData() {
        // Keine persistenten Daten
        return new HashMap<>();
    }

    @Override
    protected String getComponentName() {
        return "NPCInteractionManager";
    }

    @Override
    protected String getHealthDetails() {
        return String.format("%d active, %d cooldowns",
            activeInteractions.size(), interactionCooldowns.size());
    }

    @Override
    protected void onCriticalLoadFailure() {
        activeInteractions.clear();
        interactionCooldowns.clear();
    }

    @Override
    public String toString() {
        return String.format("NPCInteractionManager{activeInteractions=%d, cooldowns=%d}",
            activeInteractions.size(), interactionCooldowns.size());
    }

    // ═══════════════════════════════════════════════════════════
    // INNER CLASSES
    // ═══════════════════════════════════════════════════════════

    /**
     * Typ der Interaktion
     */
    public enum InteractionType {
        GREETING,
        CONVERSATION,
        TRADE,
        WARNING,
        HELP_REQUEST
    }

    /**
     * Kontext einer laufenden Interaktion
     */
    public static class InteractionContext {
        public final UUID participant1;
        public final UUID participant2;
        public final InteractionType type;
        public int ticksRemaining;
        private boolean finished = false;

        public InteractionContext(UUID p1, UUID p2, InteractionType type, int duration) {
            this.participant1 = p1;
            this.participant2 = p2;
            this.type = type;
            this.ticksRemaining = duration;
        }

        public void tick() {
            ticksRemaining--;
            if (ticksRemaining <= 0) {
                finished = true;
            }
        }

        public void finish() {
            finished = true;
        }

        public boolean isFinished() {
            return finished;
        }
    }

    /** Drops the singleton so that the next world starts with fresh state and its own data files. */
    public static synchronized void resetInstance() {
        instance = null;
    }
}
