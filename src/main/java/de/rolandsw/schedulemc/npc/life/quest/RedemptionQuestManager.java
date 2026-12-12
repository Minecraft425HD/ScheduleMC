package de.rolandsw.schedulemc.npc.life.quest;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.npc.life.social.Faction;
import de.rolandsw.schedulemc.npc.life.social.FactionManager;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import de.rolandsw.schedulemc.util.WorldPaths;
import net.minecraft.server.MinecraftServer;
import com.google.gson.reflect.TypeToken;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Vergebungs-Quest-System: Erlaubt Spielern, verlorene Reputation wiederherzustellen.
 *
 * Quests werden automatisch verfuegbar wenn Reputation unter -20 faellt.
 * Abschluss einer Quest gibt +15 Reputation bei der betroffenen Fraktion.
 *
 * Quest-Typen:
 * - Community Service: Hilf der Stadt (LAW/CITIZENS)
 * - Spende: Zahle eine Geldstrafe (alle Fraktionen)
 * - Kurierdienst: Liefere Waren (TRADERS)
 * - Wachpatrouille: Patrouiliere ein Gebiet (LAW)
 */
public class RedemptionQuestManager extends AbstractPersistenceManager<RedemptionQuestManager.RedemptionData> {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile RedemptionQuestManager instance;
    private static final RedemptionQuestType[] QUEST_TYPES = RedemptionQuestType.values();

    // Aktive Vergebungs-Quests pro Spieler
    private final Map<UUID, RedemptionQuest> activeQuests = new ConcurrentHashMap<>();

    // Cooldown: Ein Quest pro Fraktion alle 30 Minuten
    private final Map<UUID, Map<Faction, Long>> cooldowns = new ConcurrentHashMap<>();

    private static final long COOLDOWN_MS = 30 * 60 * 1000L; // 30 Minuten
    private static final int REPUTATION_THRESHOLD = -20; // Ab wann Quests verfuegbar
    private static final int REPUTATION_REWARD = 15; // Belohnung pro Quest

    public enum RedemptionQuestType {
        COMMUNITY_SERVICE("Community service", "Help 5 NPCs with a task", 5),
        DONATION("Donation", "Pay a fine", 1),
        COURIER("Courier service", "Deliver 3 goods to NPCs", 3),
        PATROL("Guard patrol", "Patrol the city for 5 minutes", 1);

        private final String displayName;
        private final String description;
        private final int requiredProgress;

        RedemptionQuestType(String displayName, String description, int requiredProgress) {
            this.displayName = displayName;
            this.description = description;
            this.requiredProgress = requiredProgress;
        }

        public String getDisplayName() { return displayName; }
        public String getDescription() { return description; }
        public int getRequiredProgress() { return requiredProgress; }
    }

    public static class RedemptionQuest {
        private final UUID playerUUID;
        private final Faction targetFaction;
        private final RedemptionQuestType type;
        private int progress;
        private long startTimeMs = System.currentTimeMillis();
        private final Set<UUID> servedNpcs = new HashSet<>();

        public RedemptionQuest(UUID playerUUID, Faction targetFaction, RedemptionQuestType type) {
            this.playerUUID = playerUUID;
            this.targetFaction = targetFaction;
            this.type = type;
            this.progress = 0;
        }

        public UUID getPlayerUUID() { return playerUUID; }
        public Faction getTargetFaction() { return targetFaction; }
        public RedemptionQuestType getType() { return type; }
        public int getProgress() { return progress; }
        public boolean isComplete() { return progress >= type.getRequiredProgress(); }

        public void incrementProgress() { progress++; }
        public long getStartTimeMs() { return startTimeMs; }

        /** Restores persisted state. */
        void restore(int progress, long startTimeMs, Collection<UUID> served) {
            this.progress = progress;
            this.startTimeMs = startTimeMs;
            this.servedNpcs.addAll(served);
        }
        Set<UUID> getServedNpcs() { return servedNpcs; }
        /** Marks an NPC as served; false if this NPC has already been used for the quest. */
        public boolean markServed(UUID npcUUID) { return servedNpcs.add(npcUUID); }
    }

    // ═══════════════════════════════════════════════════════════
    // SINGLETON
    // ═══════════════════════════════════════════════════════════

    private RedemptionQuestManager() {
        super(() -> WorldPaths.file("npc_life_redemption.json"), GsonHelper.get());
    }

    /** Loads the persisted quests of the current world. */
    public static RedemptionQuestManager initialize(MinecraftServer server) {
        RedemptionQuestManager manager = getInstance();
        manager.load();
        return manager;
    }

    /** Drops the singleton so the next world starts with its own data. */
    public static synchronized void resetInstance() {
        instance = null;
    }

    public static RedemptionQuestManager getInstance() {
        if (instance == null) {
            synchronized (RedemptionQuestManager.class) {
                if (instance == null) {
                    instance = new RedemptionQuestManager();
                }
            }
        }
        return instance;
    }

    // ═══════════════════════════════════════════════════════════
    // QUEST MANAGEMENT
    // ═══════════════════════════════════════════════════════════

    /**
     * Prueft ob ein Spieler eine Vergebungs-Quest annehmen kann.
     */
    public boolean canAcceptQuest(UUID playerUUID, Faction faction) {
        // Schon eine aktive Quest?
        if (activeQuests.containsKey(playerUUID)) return false;

        // Cooldown pruefen
        Map<Faction, Long> playerCooldowns = cooldowns.get(playerUUID);
        if (playerCooldowns != null) {
            Long lastTime = playerCooldowns.get(faction);
            if (lastTime != null && System.currentTimeMillis() - lastTime < COOLDOWN_MS) {
                return false;
            }
        }

        // Reputation muss unter Schwellwert sein
        FactionManager fm = FactionManager.getInstance();
        if (fm == null) return false;  // NOPMD

        return fm.getReputation(playerUUID, faction) <= REPUTATION_THRESHOLD;
    }

    /**
     * Startet eine Vergebungs-Quest.
     */
    @Nullable
    public RedemptionQuest startQuest(ServerPlayer player, Faction faction) {
        UUID uuid = player.getUUID();
        if (!canAcceptQuest(uuid, faction)) return null;

        // Zufaelligen Quest-Typ waehlen
        RedemptionQuestType type = QUEST_TYPES[java.util.concurrent.ThreadLocalRandom.current().nextInt(QUEST_TYPES.length)];

        RedemptionQuest quest = new RedemptionQuest(uuid, faction, type);
        activeQuests.put(uuid, quest);
        markDirty();

        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§6§l★ Redemption quest accepted! ★§r\n§fFaction: §e%s\n§fTask: §e%s\n§f%s\n§7Reward: §a+%s reputation", faction.getDisplayName(), type.getDisplayName(), type.getDescription(), REPUTATION_REWARD));

        LOGGER.info("Player {} started redemption quest for faction {} (type: {})",
            uuid, faction, type);
        return quest;
    }

    /**
     * Meldet Fortschritt fuer eine aktive Quest.
     */
    public void reportProgress(ServerPlayer player) {
        UUID uuid = player.getUUID();
        RedemptionQuest quest = activeQuests.get(uuid);
        if (quest == null) return;

        quest.incrementProgress();
        markDirty();

        if (quest.isComplete()) {
            completeQuest(player, quest);
        } else {
            player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§a[Quest] §7Progress: %s/%s", quest.getProgress(), quest.getType().getRequiredProgress()));
        }
    }

    /** Test hook: registers a quest without the start conditions. */
    void putQuestForTest(RedemptionQuest quest) {
        activeQuests.put(quest.getPlayerUUID(), quest);
        markDirty();
    }

    /** Fine paid for a DONATION quest. */
    public static final int DONATION_AMOUNT = 500;
    /** Minimum duration of a PATROL quest. */
    public static final long PATROL_MIN_MS = 5 * 60 * 1000L;

    /**
     * Whether this NPC (identified by its faction) can currently be used for redemption: either the player has
     * an active quest for this faction or may accept a new one.
     */
    public boolean isAvailableAt(UUID playerUUID, Faction npcFaction) {
        RedemptionQuest quest = activeQuests.get(playerUUID);
        if (quest != null) return quest.getTargetFaction() == npcFaction;
        return canAcceptQuest(playerUUID, npcFaction);
    }

    /**
     * One dialogue step with an NPC of the quest faction: starts a new quest, or performs the task of the
     * active one (donation, helping, courier delivery, patrol check).
     */
    public void interact(ServerPlayer player, UUID npcUUID, Faction npcFaction) {
        UUID uuid = player.getUUID();
        RedemptionQuest quest = activeQuests.get(uuid);
        if (quest == null) {
            startQuest(player, npcFaction);
            return;
        }
        if (quest.getTargetFaction() != npcFaction) return;

        switch (quest.getType()) {
            case DONATION -> {
                if (de.rolandsw.schedulemc.economy.WalletManager.getBalance(uuid) < DONATION_AMOUNT) {
                    player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("You need %s cash for the donation.", DONATION_AMOUNT));
                    return;
                }
                de.rolandsw.schedulemc.economy.WalletManager.removeMoney(uuid, DONATION_AMOUNT);
                reportProgress(player);
            }
            case COMMUNITY_SERVICE -> {
                if (!quest.markServed(npcUUID)) {
                    player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("You have already helped this person. Find someone else."));
                    return;
                }
                reportProgress(player);
            }
            case COURIER -> {
                net.minecraft.world.item.ItemStack held = player.getMainHandItem();
                if (held.isEmpty()) {
                    player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("Hold a good in your hand to deliver it."));
                    return;
                }
                if (!quest.markServed(npcUUID)) {
                    player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("You have already delivered something here. Find someone else."));
                    return;
                }
                held.shrink(1);
                reportProgress(player);
            }
            case PATROL -> {
                long elapsed = System.currentTimeMillis() - quest.getStartTimeMs();
                if (elapsed < PATROL_MIN_MS) {
                    player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("Keep patrolling. Come back in %s min.",
                        (int) Math.ceil((PATROL_MIN_MS - elapsed) / 60000.0)));
                    return;
                }
                reportProgress(player);
            }
        }
    }

    private void completeQuest(ServerPlayer player, RedemptionQuest quest) {
        UUID uuid = player.getUUID();

        // Reputation wiederherstellen
        FactionManager fm = FactionManager.getInstance();
        if (fm != null) {
            fm.modifyReputation(uuid, quest.getTargetFaction(), REPUTATION_REWARD);
        }

        // Cooldown setzen
        cooldowns.computeIfAbsent(uuid, k -> new ConcurrentHashMap<>())
            .put(quest.getTargetFaction(), System.currentTimeMillis());
        markDirty();

        // Quest entfernen
        activeQuests.remove(uuid);
        markDirty();

        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§a§l✔ Redemption quest completed! ✔§r\n§a+%s reputation with %s", REPUTATION_REWARD, quest.getTargetFaction().getDisplayName()));

        LOGGER.info("Player {} completed redemption quest for faction {} (+{} rep)",
            uuid, quest.getTargetFaction(), REPUTATION_REWARD);
    }

    /**
     * Gibt die aktive Quest eines Spielers zurueck.
     */
    @Nullable
    public RedemptionQuest getActiveQuest(UUID playerUUID) {
        return activeQuests.get(playerUUID);
    }

    /**
     * Bricht eine aktive Quest ab.
     */
    public void abandonQuest(UUID playerUUID) {
        activeQuests.remove(playerUUID);
        markDirty();
    }

    /**
     * Gibt verfuegbare Vergebungs-Fraktionen fuer einen Spieler zurueck.
     */
    public List<Faction> getAvailableFactions(UUID playerUUID) {
        List<Faction> available = new ArrayList<>();
        for (Faction faction : Faction.values()) {
            if (canAcceptQuest(playerUUID, faction)) {
                available.add(faction);
            }
        }
        return available;
    }

    // ═══════════════════════════════════════════════════════════
    // PERSISTENCE
    // ═══════════════════════════════════════════════════════════

    /** JSON form of an active quest. */
    public static class QuestDto {
        public String player;
        public String faction;
        public String type;
        public int progress;
        public long startTimeMs;
        public List<String> servedNpcs = new ArrayList<>();
    }

    public static class RedemptionData {
        public List<QuestDto> quests = new ArrayList<>();
        /** player UUID -> (faction name -> completion time) */
        public Map<String, Map<String, Long>> cooldowns = new HashMap<>();
    }

    @Override
    protected java.lang.reflect.Type getDataType() {
        return new TypeToken<RedemptionData>() {}.getType();
    }

    @Override
    protected void onDataLoaded(RedemptionData data) {
        activeQuests.clear();
        cooldowns.clear();
        if (data == null) return;
        long now = System.currentTimeMillis();
        if (data.quests != null) {
            for (QuestDto dto : data.quests) {
                try {
                    UUID player = UUID.fromString(dto.player);
                    RedemptionQuest quest = new RedemptionQuest(player, Faction.valueOf(dto.faction),
                        RedemptionQuestType.valueOf(dto.type));
                    List<UUID> served = new ArrayList<>();
                    if (dto.servedNpcs != null) {
                        for (String id : dto.servedNpcs) served.add(UUID.fromString(id));
                    }
                    quest.restore(Math.max(0, dto.progress), dto.startTimeMs > 0 ? dto.startTimeMs : now, served);
                    activeQuests.put(player, quest);
                } catch (IllegalArgumentException e) {
                    LOGGER.warn("Skipping invalid redemption quest entry: {}", e.getMessage());
                }
            }
        }
        if (data.cooldowns != null) {
            for (Map.Entry<String, Map<String, Long>> e : data.cooldowns.entrySet()) {
                try {
                    UUID player = UUID.fromString(e.getKey());
                    Map<Faction, Long> map = new ConcurrentHashMap<>();
                    for (Map.Entry<String, Long> c : e.getValue().entrySet()) {
                        if (c.getValue() != null && now - c.getValue() < COOLDOWN_MS) {
                            map.put(Faction.valueOf(c.getKey()), c.getValue());
                        }
                    }
                    if (!map.isEmpty()) cooldowns.put(player, map);
                } catch (IllegalArgumentException ex) {
                    LOGGER.warn("Skipping invalid redemption cooldown entry: {}", ex.getMessage());
                }
            }
        }
    }

    @Override
    protected RedemptionData getCurrentData() {
        RedemptionData data = new RedemptionData();
        for (RedemptionQuest q : activeQuests.values()) {
            QuestDto dto = new QuestDto();
            dto.player = q.getPlayerUUID().toString();
            dto.faction = q.getTargetFaction().name();
            dto.type = q.getType().name();
            dto.progress = q.getProgress();
            dto.startTimeMs = q.getStartTimeMs();
            for (UUID npc : q.getServedNpcs()) dto.servedNpcs.add(npc.toString());
            data.quests.add(dto);
        }
        long now = System.currentTimeMillis();
        cooldowns.forEach((player, map) -> {
            Map<String, Long> out = new HashMap<>();
            map.forEach((f, t) -> {
                if (now - t < COOLDOWN_MS) out.put(f.name(), t);
            });
            if (!out.isEmpty()) data.cooldowns.put(player.toString(), out);
        });
        return data;
    }

    @Override
    protected String getComponentName() {
        return "RedemptionQuestManager";
    }

    @Override
    protected String getHealthDetails() {
        return activeQuests.size() + " active quests, " + cooldowns.size() + " players on cooldown";
    }

    @Override
    protected void onCriticalLoadFailure() {
        activeQuests.clear();
        cooldowns.clear();
    }
}
