package de.rolandsw.schedulemc.npc.life.quest;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.NPCLifeConstants;
import de.rolandsw.schedulemc.npc.life.core.EmotionState;
import de.rolandsw.schedulemc.npc.life.core.MemoryType;
import de.rolandsw.schedulemc.npc.life.core.NPCLifeData;
import de.rolandsw.schedulemc.npc.life.social.Faction;
import de.rolandsw.schedulemc.npc.life.social.FactionManager;
import org.slf4j.Logger;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import de.rolandsw.schedulemc.util.NbtTypeAdapter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * QuestManager - Verwaltet alle Quests im System mit JSON-Persistenz
 *
 * Verantwortlich für:
 * - Quest-Vorlagen registrieren
 * - Dynamische Quest-Generierung
 * - Spieler-Fortschritt verwalten
 * - Quest-Belohnungen verteilen
 */
public class QuestManager extends AbstractPersistenceManager<QuestManager.QuestManagerData> {

    /** QuestProgress holds ItemStack rewards, so it is stored through its NBT form */
    static final Gson GSON = GsonHelper.get().newBuilder()
        .registerTypeAdapter(QuestProgress.class, NbtTypeAdapter.of(QuestProgress::save, QuestProgress::load))
        .create();

    private static final Logger LOGGER = LogUtils.getLogger();

    // ═══════════════════════════════════════════════════════════
    // SINGLETON
    // ═══════════════════════════════════════════════════════════

    private static volatile QuestManager instance;
    private static final Object INSTANCE_LOCK = new Object();

    @Nullable
    public static QuestManager getInstance() {
        return instance;
    }

    public static QuestManager initialize(MinecraftServer server) {
        QuestManager result = instance;
        if (result == null) {
            synchronized (INSTANCE_LOCK) {
                result = instance;
                if (result == null) {
                    instance = result = new QuestManager(server);
                }
            }
        }
        return result;
    }

    /**
     * Gets manager instance for a specific level (convenience method).
     * Note: Manager is server-wide, not per-level.
     */
    public static QuestManager getManager(ServerLevel level) {
        return getInstance();
    }

    // ═══════════════════════════════════════════════════════════
    // DATA
    // ═══════════════════════════════════════════════════════════

    /** Registrierte Quest-Vorlagen: Template ID -> Template (TRANSIENT - nicht persistiert) */
    private final Map<String, QuestTemplate> questTemplates = new ConcurrentHashMap<>();

    /** Spieler-Fortschritt: Player UUID -> Progress */
    private final Map<UUID, QuestProgress> playerProgress = new ConcurrentHashMap<>();

    /** NPC-Quest-Angebote: NPC UUID -> List of Quest IDs currently offered */
    private final Map<UUID, List<String>> npcQuestOffers = new ConcurrentHashMap<>();

    /** Quest-ID-Zähler für eindeutige IDs */
    private int questIdCounter = 0;

    // ═══════════════════════════════════════════════════════════
    // CONSTRUCTOR
    // ═══════════════════════════════════════════════════════════

    private QuestManager(MinecraftServer server) {
        super(
            de.rolandsw.schedulemc.util.WorldPaths.file("npc_life_quests.json"),
            GSON
        );
        load();
        registerDefaultTemplates();  // NOPMD
    }

    // ═══════════════════════════════════════════════════════════
    // TEMPLATE REGISTRATION
    // ═══════════════════════════════════════════════════════════

    /**
     * Registriert die Standard-Quest-Vorlagen
     */
    private void registerDefaultTemplates() {
        // Lieferquests
        registerTemplate(QuestTemplate.builder("delivery_basic")
            .type(QuestType.DELIVERY)
            .title("Simple delivery")
            .description("Deliver a package to the recipient.")
            .difficulty(1)
            .baseReward(QuestReward.create().money(50).factionRep(Faction.TRADERS, 2))
            .build());

        registerTemplate(QuestTemplate.builder("delivery_urgent")
            .type(QuestType.DELIVERY)
            .title("Urgent delivery")
            .description("A time-critical delivery must be made quickly!")
            .difficulty(2)
            .timeLimit(1)
            .baseReward(QuestReward.create().money(150).factionRep(Faction.TRADERS, 5))
            .build());

        // Sammelquests
        registerTemplate(QuestTemplate.builder("collect_materials")
            .type(QuestType.COLLECTION)
            .title("Material collection")
            .description("Collect the required materials.")
            .difficulty(1)
            .baseReward(QuestReward.create().money(75).experience(50))
            .build());

        // Eskort-Quests
        registerTemplate(QuestTemplate.builder("escort_citizen")
            .type(QuestType.ESCORT)
            .title("Safe escort")
            .description("Escort the NPC safely to their destination.")
            .difficulty(3)
            .minFactionRep(10)
            .baseReward(QuestReward.create().money(200).factionRep(Faction.CITIZENS, 10))
            .build());

        // Eliminierungs-Quests
        registerTemplate(QuestTemplate.builder("eliminate_threat")
            .type(QuestType.ELIMINATION)
            .title("Eliminate the threat")
            .description("Eliminate the threat in the area.")
            .difficulty(3)
            .minFactionRep(20)
            .baseReward(QuestReward.create().money(300).factionRep(Faction.LAW, 15))
            .build());

        // Ermittlungs-Quests
        registerTemplate(QuestTemplate.builder("investigate_crime")
            .type(QuestType.INVESTIGATION)
            .title("Investigation")
            .description("Investigate the incident and find clues.")
            .difficulty(2)
            .minFactionRep(15)
            .baseReward(QuestReward.create().money(150).factionRep(Faction.LAW, 8))
            .build());

        // Verhandlungs-Quests
        registerTemplate(QuestTemplate.builder("negotiate_deal")
            .type(QuestType.NEGOTIATION)
            .title("Mediation")
            .description("Negotiate a deal between the parties.")
            .difficulty(4)
            .minFactionRep(25)
            .baseReward(QuestReward.create().money(250).factionRep(Faction.TRADERS, 12))
            .build());

        // Untergrund-Quests
        registerTemplate(QuestTemplate.builder("underground_delivery")
            .type(QuestType.DELIVERY)
            .title("Discreet delivery")
            .description("A delivery nobody should know about...")
            .difficulty(2)
            .faction(Faction.UNDERWORLD)
            .minFactionRep(10)
            .baseReward(QuestReward.create().money(200).factionRep(Faction.UNDERWORLD, 8))
            .build());
    }

    /**
     * Registriert eine Quest-Vorlage
     */
    public void registerTemplate(QuestTemplate template) {
        questTemplates.put(template.getId(), template);
    }

    // ═══════════════════════════════════════════════════════════
    // QUEST GENERATION
    // ═══════════════════════════════════════════════════════════

    /**
     * Generiert eine Quest basierend auf einer Vorlage
     */
    @Nullable
    public Quest generateQuest(String templateId, CustomNPCEntity questGiver, ServerPlayer player) {
        QuestTemplate template = questTemplates.get(templateId);
        if (template == null) return null;

        // Prüfe ob Spieler die Quest annehmen kann
        FactionManager factionManager = FactionManager.getInstance();
        if (factionManager != null && template.getFaction() != null) {
            int playerRep = factionManager.getReputation(player.getUUID(), template.getFaction());
            if (playerRep < template.getMinFactionRep()) {
                return null;
            }
        }

        // Einzigartige Quest-ID generieren
        String questId = templateId + "_" + (++questIdCounter);
        markDirty();

        // Quest erstellen
        Quest quest = new Quest(
            questId,
            template.getTitle(),
            template.getDescription(),
            template.getType(),
            questGiver.getNpcData().getNpcUUID(),
            template.getFaction()
        );

        // Eigenschaften setzen
        quest.setDifficulty(template.getDifficulty());
        quest.setTimeLimit(template.getTimeLimit());
        quest.setMinFactionRep(template.getMinFactionRep());
        quest.setRepeatable(template.isRepeatable());

        // Ziele generieren
        generateObjectives(quest, template, questGiver, player);

        // Belohnung setzen (skaliert nach Schwierigkeit)
        QuestReward reward = template.getBaseReward().scale(1.0f + (template.getDifficulty() - 1) * 0.25f);
        quest.setReward(reward);

        return quest;
    }

    /**
     * Generiert Ziele für eine Quest
     */
    private void generateObjectives(Quest quest, QuestTemplate template, CustomNPCEntity questGiver, ServerPlayer player) {
        switch (template.getType()) {
            case DELIVERY -> {
                // Lieferung: Item an einen anderen NPC
                // Use a contextual delivery item based on the NPC type
                net.minecraft.world.item.Item deliveryItem = getDeliveryItemForNPC(questGiver);
                // Find a different nearby NPC as delivery target, fall back to questGiver
                UUID deliveryTargetUUID = findNearbyDifferentNPC(questGiver, player);
                String deliveryText = deliveryTargetUUID != null ? "Deliver the package to the recipient" : "Deliver the package to the delivery point";
                quest.addObjective(QuestObjective.collectItems(
                    "collect_package",
                    deliveryItem,
                    1,
                    "Pick up the package"
                ));
                quest.addObjective(QuestObjective.deliverToNPC(
                    "deliver_package",
                    deliveryItem,
                    1,
                    deliveryTargetUUID != null ? deliveryTargetUUID : questGiver.getNpcData().getNpcUUID(),
                    deliveryText
                ));
            }

            case COLLECTION -> {
                // Sammlung: Bestimmte Anzahl Items basierend auf NPC-Typ
                int amount = 5 + template.getDifficulty() * 5;
                net.minecraft.world.item.Item collectionItem = getCollectionItemForNPC(questGiver);
                quest.addObjective(QuestObjective.collectItems(
                    "collect_materials",
                    collectionItem,
                    amount,
                    "Collect the materials"
                ));
            }

            case ESCORT -> {
                // Eskorte: NPC zu einem Ort bringen
                // Use NPC's home/work location if available, else use offset destination
                BlockPos destination = questGiver.getNpcData().getLocationData().getHomeLocation();
                if (destination == null || destination.distSqr(questGiver.blockPosition()) < 30 * 30) {
                    destination = questGiver.blockPosition().offset(50, 0, 50);
                }
                quest.addObjective(QuestObjective.escortNPC(
                    "escort_npc",
                    questGiver.getNpcData().getNpcUUID(),
                    destination,
                    "Escort the NPC safely to the destination"
                ));
            }

            case ELIMINATION -> {
                // Eliminierung: Feinde besiegen - use entity type fitting the context
                int kills = 3 + template.getDifficulty() * 2;
                String entityType = getEntityTypeForElimination(questGiver);
                quest.addObjective(QuestObjective.killEntities(
                    "eliminate_threats",
                    entityType,
                    kills,
                    "Eliminate the threats"
                ));
            }

            case INVESTIGATION -> {
                // Ermittlung: Zeugen befragen und Tatort untersuchen
                UUID witnessUUID = findNearbyDifferentNPC(questGiver, player);
                quest.addObjective(QuestObjective.talkToNPC(
                    "investigate_1",
                    witnessUUID != null ? witnessUUID : questGiver.getNpcData().getNpcUUID(),
                    "Question witnesses"
                ));
                quest.addObjective(QuestObjective.visitLocation(
                    "investigate_2",
                    questGiver.blockPosition().offset(20, 0, 20),
                    5,
                    "Examine the crime scene"
                ));
                quest.addObjective(QuestObjective.findInformation(
                    "investigate_3",
                    QuestEventHandler.INFO_RUMORS,
                    "Ask around for rumors"
                ));
            }

            case NEGOTIATION -> {
                // Verhandlung: Mit einer anderen Partei sprechen und Deal abschließen
                UUID partyUUID = findNearbyDifferentNPC(questGiver, player);
                quest.addObjective(QuestObjective.talkToNPC(
                    "negotiate_party1",
                    partyUUID != null ? partyUUID : questGiver.getNpcData().getNpcUUID(),
                    "Talk to the first party"
                ));
                quest.addObjective(QuestObjective.negotiateDeal(
                    "negotiate_deal",
                    questGiver.getNpcData().getNpcUUID(),
                    "Close the deal"
                ));
            }
            default -> {}
        }
    }

    /**
     * Returns a contextual delivery item based on the NPC type.
     */
    private net.minecraft.world.item.Item getDeliveryItemForNPC(CustomNPCEntity npc) {
        return switch (npc.getNpcType()) {
            case BANK, BANKER -> Items.GOLD_INGOT;
            case MERCHANT -> Items.PAPER;
            case POLICE -> Items.IRON_INGOT;
            default -> Items.PAPER;
        };
    }

    /**
     * Returns a contextual collection item based on the NPC type.
     */
    private net.minecraft.world.item.Item getCollectionItemForNPC(CustomNPCEntity npc) {
        return switch (npc.getNpcType()) {
            case MERCHANT -> Items.EMERALD;
            case BANK, BANKER -> Items.GOLD_NUGGET;
            case POLICE -> Items.IRON_NUGGET;
            default -> Items.COAL;
        };
    }

    /**
     * Returns an entity type string fitting the quest giver's context.
     */
    private String getEntityTypeForElimination(CustomNPCEntity _npc) {
        // Pick a threat appropriate to the context
        String[] hostileMobs = {"zombie", "skeleton", "spider", "pillager"};
        return hostileMobs[ThreadLocalRandom.current().nextInt(hostileMobs.length)];
    }

    /**
     * Finds a different NPC near the quest giver (within 50 blocks).
     * Returns null if no other NPC found.
     */
    @Nullable
    private UUID findNearbyDifferentNPC(CustomNPCEntity questGiver, ServerPlayer _player) {
        if (!(questGiver.level() instanceof ServerLevel level)) return null;
        UUID questGiverUUID = questGiver.getNpcData().getNpcUUID();
        return level.getEntitiesOfClass(CustomNPCEntity.class,
                new net.minecraft.world.phys.AABB(questGiver.blockPosition()).inflate(50))
            .stream()
            .filter(e -> !e.getNpcData().getNpcUUID().equals(questGiverUUID))
            .findFirst()
            .map(e -> e.getNpcData().getNpcUUID())
            .orElse(null);
    }

    /**
     * Generiert eine zufällige Quest für einen NPC
     */
    @Nullable
    public Quest generateRandomQuest(CustomNPCEntity npc, ServerPlayer player) {
        NPCType npcType = npc.getNpcType();

        // Passende Templates finden
        List<QuestTemplate> suitable = new ArrayList<>();
        for (QuestTemplate template : questTemplates.values()) {
            if (template.getType().canBeGivenBy(npcType)) {
                // Fraktions-Check
                if (template.getFaction() != null) {
                    Faction npcFaction = Faction.forNPCType(npcType);
                    if (template.getFaction() != npcFaction) continue;
                }
                suitable.add(template);
            }
        }

        if (suitable.isEmpty()) return null;

        // Zufällig auswählen
        QuestTemplate selected = suitable.get(ThreadLocalRandom.current().nextInt(suitable.size()));
        return generateQuest(selected.getId(), npc, player);
    }

    // ═══════════════════════════════════════════════════════════
    // PLAYER PROGRESS
    // ═══════════════════════════════════════════════════════════

    /**
     * Holt den Fortschritt eines Spielers
     */
    public QuestProgress getProgress(ServerPlayer player) {
        return playerProgress.computeIfAbsent(player.getUUID(), QuestProgress::new);
    }

    /**
     * Lässt einen Spieler eine Quest annehmen
     */
    public boolean acceptQuest(ServerPlayer player, Quest quest) {
        QuestProgress progress = getProgress(player);
        ServerLevel level = (ServerLevel) player.level();
        long currentDay = level.getDayTime() / 24000;

        boolean result = progress.acceptQuest(quest, currentDay);
        if (result) {
            grantStartItems(player, quest);
            markDirty();
        }
        return result;
    }

    /**
     * Gibt beim Annehmen die Items aus, die der Spieler fuer die Quest erhaelt
     * (z.B. das Paket einer Lieferquest). Das zugehoerige Sammelziel gilt damit als erfuellt.
     */
    private void grantStartItems(ServerPlayer player, Quest quest) {
        if (quest.getType() != QuestType.DELIVERY) return;
        for (QuestObjective obj : quest.getObjectives()) {
            if (obj.getType() == QuestObjective.ObjectiveType.COLLECT_ITEMS
                && "collect_package".equals(obj.getId()) && obj.getTargetItem() != null) {
                net.minecraft.world.item.ItemStack stack =
                    new net.minecraft.world.item.ItemStack(obj.getTargetItem(), obj.getRequiredProgress());
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
                // getObjectives() liefert eine Kopie der Liste, die Objekte sind aber dieselben
                obj.setProgress(obj.getRequiredProgress());
            }
        }
    }

    /**
     * Schließt eine Quest ab und gibt Belohnung
     */
    public boolean completeQuest(ServerPlayer player, String questId) {
        QuestProgress progress = getProgress(player);
        Quest quest = progress.getActiveQuest(questId);

        if (quest == null || !quest.isReadyToComplete()) {
            return false;
        }

        // Quest abschließen
        // Gesammelte Waren muessen noch da sein und werden abgegeben (sonst: fallen lassen und neu aufheben)
        for (QuestObjective obj : quest.getObjectives()) {
            if (QuestEventHandler.isCollectGoal(obj)
                && QuestEventHandler.countItem(player, obj.getTargetItem()) < obj.getRequiredProgress()) {
                player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§cYou need %s x %s in your inventory.",
                    obj.getRequiredProgress(), obj.getTargetItem().getDescription()));
                return false;
            }
        }

        if (!progress.completeQuest(questId)) {
            return false;
        }

        ServerLevel level = (ServerLevel) player.level();

        // Belohnung geben
        for (QuestObjective obj : quest.getObjectives()) {
            if (QuestEventHandler.isCollectGoal(obj)) {
                QuestEventHandler.takeItem(player, obj.getTargetItem(), obj.getRequiredProgress());
            }
        }
        quest.getReward().grant(player, level);

        // NPC-Reaktion
        CustomNPCEntity questGiver = findNPC(level, quest.getQuestGiverNPC());
        if (questGiver != null) {
            if (questGiver.getNpcData() != null) {
                de.rolandsw.schedulemc.npc.personality.NPCRelationshipManager.apply(
                        questGiver.getNpcData().getNpcUUID(), player.getUUID(),
                        de.rolandsw.schedulemc.npc.personality.NPCRelationship::onHelp);
            }
            NPCLifeData lifeData = questGiver.getLifeData();
            if (lifeData != null) {
                lifeData.getEmotions().trigger(EmotionState.HAPPY, 30.0f, 1200);
                lifeData.getMemory().addMemory(
                    player.getUUID(),
                    MemoryType.QUEST_COMPLETED,
                    "Quest completed: " + quest.getTitle(),
                    6
                );
                lifeData.getMemory().addPlayerTag(player.getUUID(), "QuestFulfiller");
            }
        }

        // Bei wiederholbarer Quest: Cooldown setzen
        if (quest.isRepeatable()) {
            long currentDay = level.getDayTime() / 24000;
            progress.setCooldown(QuestProgress.cooldownKey(quest), currentDay + NPCLifeConstants.Timing.QUEST_REPEAT_COOLDOWN_DAYS);
        }

        markDirty();
        return true;
    }

    /**
     * Aktualisiert alle Spieler-Fortschritte
     */
    public void tick(ServerLevel level) {
        long currentDay = level.getDayTime() / 24000;
        for (QuestProgress progress : playerProgress.values()) {
            progress.tick(currentDay);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // NPC QUEST OFFERS
    // ═══════════════════════════════════════════════════════════

    /**
     * Aktualisiert die Quest-Angebote eines NPCs.
     * Wählt 1-3 passende Template-IDs aus und cached sie pro NPC.
     */
    public void refreshNPCQuests(CustomNPCEntity npc) {
        UUID npcUUID = npc.getNpcData().getNpcUUID();
        NPCType npcType = npc.getNpcType();

        // Passende Templates für diesen NPC-Typ sammeln
        List<String> suitableTemplateIds = new ArrayList<>();
        for (QuestTemplate template : questTemplates.values()) {
            if (template.getType().canBeGivenBy(npcType)) {
                if (template.getFaction() != null) {
                    Faction npcFaction = Faction.forNPCType(npcType);
                    if (template.getFaction() != npcFaction) continue;
                }
                suitableTemplateIds.add(template.getId());
            }
        }

        List<String> offers;
        if (suitableTemplateIds.isEmpty()) {
            offers = new ArrayList<>();
            LOGGER.debug("No suitable quest templates for NPC {} (type={})", npcUUID, npcType);
        } else {
            // Zufällig 1-3 Templates auswählen
            int numQuests = Math.min(1 + ThreadLocalRandom.current().nextInt(3), suitableTemplateIds.size());
            Collections.shuffle(suitableTemplateIds, ThreadLocalRandom.current());
            offers = new ArrayList<>(suitableTemplateIds.subList(0, numQuests));
            LOGGER.debug("Assigned {} quest templates to NPC {}", numQuests, npcUUID);
        }

        npcQuestOffers.put(npcUUID, offers);
        markDirty();
    }

    /**
     * Gibt es fuer diesen Spieler bei diesem NPC etwas anzunehmen? Leichte Pruefung ohne Seiteneffekte
     * (erzeugt keine Quests): gecachte Angebote, keine aktive Quest dieses Gebers, Platz im Questlog, Ruf ausreichend.
     */
    public boolean hasAvailableOffer(CustomNPCEntity npc, ServerPlayer player) {
        UUID giver = npc.getNpcData().getNpcUUID();
        List<String> templateIds = npcQuestOffers.get(giver);
        if (templateIds == null || templateIds.isEmpty()) return false;
        QuestProgress progress = getProgress(player);
        if (progress.getActiveQuests().size() >= QuestProgress.MAX_ACTIVE_QUESTS) return false;
        for (Quest q : progress.getActiveQuests().values()) {
            if (q.getQuestGiverNPC().equals(giver)) return false;
        }
        FactionManager factionManager = FactionManager.getInstance();
        for (String id : templateIds) {
            QuestTemplate template = questTemplates.get(id);
            if (template == null) continue;
            if (factionManager != null && template.getFaction() != null
                    && factionManager.getReputation(player.getUUID(), template.getFaction()) < template.getMinFactionRep()) {
                continue;
            }
            return true;
        }
        return false;
    }

    /**
     * Holt die Quest-Angebote eines NPCs.
     * Nutzt gecachte Template-IDs aus refreshNPCQuests(), oder fällt auf dynamische Generierung zurück.
     */
    public List<Quest> getQuestOffers(CustomNPCEntity npc, ServerPlayer player) {
        UUID npcUUID = npc.getNpcData().getNpcUUID();
        List<String> templateIds = npcQuestOffers.get(npcUUID);

        List<Quest> quests = new ArrayList<>();

        if (templateIds != null && !templateIds.isEmpty()) {
            // Gecachte Template-IDs verwenden
            for (String templateId : templateIds) {
                Quest quest = generateQuest(templateId, npc, player);
                if (quest != null) {
                    quests.add(quest);
                }
            }
        } else {
            // Kein Cache vorhanden — refresh und einen zufälligen Quest als Fallback
            refreshNPCQuests(npc);
            Quest randomQuest = generateRandomQuest(npc, player);
            if (randomQuest != null) {
                quests.add(randomQuest);
            }
        }

        return quests;
    }

    // ═══════════════════════════════════════════════════════════
    // UTILITY
    // ═══════════════════════════════════════════════════════════

    /**
     * Findet einen NPC anhand seiner UUID
     */
    @Nullable
    private CustomNPCEntity findNPC(ServerLevel level, UUID npcUUID) {
        for (var entity : level.getAllEntities()) {
            if (entity instanceof CustomNPCEntity npc) {
                if (npc.getNpcData().getNpcUUID().equals(npcUUID)) {
                    return npc;
                }
            }
        }
        return null;
    }

    // ═══════════════════════════════════════════════════════════
    // ABSTRACT PERSISTENCE MANAGER IMPLEMENTATION
    // ═══════════════════════════════════════════════════════════

    @Override
    protected Type getDataType() {
        return new TypeToken<QuestManagerData>(){}.getType();
    }

    @Override
    protected void onDataLoaded(QuestManagerData data) {
        playerProgress.clear();
        npcQuestOffers.clear();

        int invalidCount = 0;
        int correctedCount = 0;

        // VALIDATE QUEST ID COUNTER
        if (data.questIdCounter < 0) {
            LOGGER.warn("Invalid quest ID counter {}, resetting to 0", data.questIdCounter);
            questIdCounter = 0;
            correctedCount++;
        } else {
            questIdCounter = data.questIdCounter;
        }

        // Validate and load playerProgress
        if (data.playerProgress != null) {
            // Check collection size
            if (data.playerProgress.size() > 10000) {
                LOGGER.warn("Player progress map size ({}) exceeds limit, potential corruption",
                    data.playerProgress.size());
                correctedCount++;
            }

            for (Map.Entry<UUID, QuestProgress> entry : data.playerProgress.entrySet()) {
                try {
                    UUID playerUUID = entry.getKey();
                    QuestProgress progress = entry.getValue();

                    // NULL CHECK
                    if (progress == null) {
                        LOGGER.warn("Null QuestProgress for player {}, skipping", playerUUID);
                        invalidCount++;
                        continue;
                    }

                    boolean progressCorrected = false;

                    // VALIDATE ACTIVE QUESTS SIZE
                    if (progress.getActiveQuests().size() > QuestProgress.MAX_ACTIVE_QUESTS) {
                        LOGGER.warn("Player {} has too many active quests ({}), will be limited",
                            playerUUID, progress.getActiveQuests().size());
                        progressCorrected = true;
                    }

                    // VALIDATE ACTIVE QUESTS - check for null quests
                    for (Map.Entry<String, Quest> questEntry : new HashMap<>(progress.getActiveQuests()).entrySet()) {
                        if (questEntry.getValue() == null) {
                            LOGGER.warn("Player {} has null quest with ID {}, removing",
                                playerUUID, questEntry.getKey());
                            progress.getActiveQuests().remove(questEntry.getKey());
                            invalidCount++;
                            progressCorrected = true;
                        }
                    }

                    // VALIDATE COMPLETED QUESTS SIZE
                    if (progress.getCompletedQuestIds().size() > QuestProgress.MAX_COMPLETED_HISTORY * 2) {
                        LOGGER.warn("Player {} has too many completed quests ({}), potential corruption",
                            playerUUID, progress.getCompletedQuestIds().size());
                        progressCorrected = true;
                    }

                    // VALIDATE QUEST STATISTICS (>= 0)
                    if (progress.getTotalQuestsCompleted() < 0) {
                        LOGGER.warn("Player {} has negative completed quests count {}, resetting to 0",
                            playerUUID, progress.getTotalQuestsCompleted());
                        progressCorrected = true;
                    }
                    if (progress.getTotalQuestsFailed() < 0) {
                        LOGGER.warn("Player {} has negative failed quests count {}, resetting to 0",
                            playerUUID, progress.getTotalQuestsFailed());
                        progressCorrected = true;
                    }
                    if (progress.getTotalQuestsAbandoned() < 0) {
                        LOGGER.warn("Player {} has negative abandoned quests count {}, resetting to 0",
                            playerUUID, progress.getTotalQuestsAbandoned());
                        progressCorrected = true;
                    }

                    // VALIDATE COOLDOWNS - check for null keys/values and negative values
                    for (Map.Entry<String, Long> cooldownEntry : new HashMap<>(progress.getQuestCooldowns()).entrySet()) {
                        if (cooldownEntry.getKey() == null || cooldownEntry.getValue() == null) {
                            LOGGER.warn("Player {} has null cooldown entry, removing", playerUUID);
                            progress.getQuestCooldowns().remove(cooldownEntry.getKey());
                            invalidCount++;
                            progressCorrected = true;
                        } else if (cooldownEntry.getValue() < 0) {
                            LOGGER.warn("Player {} has negative cooldown {} for quest {}, resetting to 0",
                                playerUUID, cooldownEntry.getValue(), cooldownEntry.getKey());
                            progress.getQuestCooldowns().put(cooldownEntry.getKey(), 0L);
                            progressCorrected = true;
                        }
                    }

                    if (progressCorrected) {
                        correctedCount++;
                    }

                    playerProgress.put(playerUUID, progress);
                } catch (Exception e) {
                    LOGGER.error("Error loading quest progress for player {}", entry.getKey(), e);
                    invalidCount++;
                }
            }
        }

        // Validate and load npcQuestOffers
        if (data.npcQuestOffers != null) {
            // Check collection size
            if (data.npcQuestOffers.size() > 10000) {
                LOGGER.warn("NPC quest offers map size ({}) exceeds limit, potential corruption",
                    data.npcQuestOffers.size());
                correctedCount++;
            }

            for (Map.Entry<UUID, List<String>> entry : data.npcQuestOffers.entrySet()) {
                try {
                    UUID npcUUID = entry.getKey();
                    List<String> offers = entry.getValue();

                    // NULL CHECK
                    if (offers == null) {
                        LOGGER.warn("Null quest offers list for NPC {}, skipping", npcUUID);
                        invalidCount++;
                        continue;
                    }

                    // VALIDATE LIST SIZE
                    if (offers.size() > 100) {
                        LOGGER.warn("NPC {} has too many quest offers ({}), truncating to 100",
                            npcUUID, offers.size());
                        offers = new ArrayList<>(offers.subList(0, 100));
                        correctedCount++;
                    }

                    // VALIDATE QUEST IDS - check for null or empty strings
                    List<String> validOffers = new ArrayList<>();
                    for (String questId : offers) {
                        if (questId == null || questId.isEmpty()) {
                            LOGGER.warn("NPC {} has null/empty quest ID in offers, skipping", npcUUID);
                            invalidCount++;
                            continue;
                        }
                        if (questId.length() > 200) {
                            LOGGER.warn("NPC {} has too long quest ID ({}), skipping", npcUUID, questId.length());
                            invalidCount++;
                            continue;
                        }
                        validOffers.add(questId);
                    }

                    if (validOffers.size() != offers.size()) {
                        correctedCount++;
                    }

                    npcQuestOffers.put(npcUUID, validOffers);
                } catch (Exception e) {
                    LOGGER.error("Error loading NPC quest offers for {}", entry.getKey(), e);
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
    protected QuestManagerData getCurrentData() {
        QuestManagerData data = new QuestManagerData();
        data.questIdCounter = questIdCounter;
        data.playerProgress = new HashMap<>(playerProgress);
        data.npcQuestOffers = new HashMap<>(npcQuestOffers);
        return data;
    }

    @Override
    protected String getComponentName() {
        return "QuestManager";
    }

    @Override
    protected String getHealthDetails() {
        return String.format("%d players, %d templates",
            playerProgress.size(), questTemplates.size());
    }

    @Override
    protected void onCriticalLoadFailure() {
        playerProgress.clear();
        npcQuestOffers.clear();
        questIdCounter = 0;
    }

    // ═══════════════════════════════════════════════════════════
    // DATA CLASS FOR JSON SERIALIZATION
    // ═══════════════════════════════════════════════════════════

    public static class QuestManagerData {
        public int questIdCounter;
        public Map<UUID, QuestProgress> playerProgress;
        public Map<UUID, List<String>> npcQuestOffers;
    }

    // ═══════════════════════════════════════════════════════════
    // INNER CLASS: QUEST TEMPLATE
    // ═══════════════════════════════════════════════════════════

    /**
     * Quest-Vorlage für dynamische Quest-Generierung
     */
    public static class QuestTemplate {
        private final String id;
        private final QuestType type;
        private final String title;
        private final String description;
        private final int difficulty;
        private final int timeLimit;
        private final Faction faction;
        private final int minFactionRep;
        private final boolean repeatable;
        private final QuestReward baseReward;

        private QuestTemplate(Builder builder) {
            this.id = builder.id;
            this.type = builder.type;
            this.title = builder.title;
            this.description = builder.description;
            this.difficulty = builder.difficulty;
            this.timeLimit = builder.timeLimit;
            this.faction = builder.faction;
            this.minFactionRep = builder.minFactionRep;
            this.repeatable = builder.repeatable;
            this.baseReward = builder.baseReward;
        }

        public static Builder builder(String id) {
            return new Builder(id);
        }

        // Getters
        public String getId() { return id; }
        public QuestType getType() { return type; }
        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public int getDifficulty() { return difficulty; }
        public int getTimeLimit() { return timeLimit; }
        public Faction getFaction() { return faction; }
        public int getMinFactionRep() { return minFactionRep; }
        public boolean isRepeatable() { return repeatable; }
        public QuestReward getBaseReward() { return baseReward; }

        public static class Builder {
            private final String id;
            private QuestType type = QuestType.DELIVERY;
            private String title = "Quest";
            private String description = "";
            private int difficulty = 1;
            private int timeLimit = 0;
            private Faction faction = null;
            private int minFactionRep = 0;
            private boolean repeatable = true;
            private QuestReward baseReward = QuestReward.create();

            public Builder(String id) {
                this.id = id;
            }

            public Builder type(QuestType type) { this.type = type; return this; }
            public Builder title(String title) { this.title = title; return this; }
            public Builder description(String desc) { this.description = desc; return this; }
            public Builder difficulty(int diff) { this.difficulty = diff; return this; }
            public Builder timeLimit(int days) { this.timeLimit = days; return this; }
            public Builder faction(Faction faction) { this.faction = faction; return this; }
            public Builder minFactionRep(int rep) { this.minFactionRep = rep; return this; }
            public Builder repeatable(boolean rep) { this.repeatable = rep; return this; }
            public Builder baseReward(QuestReward reward) { this.baseReward = reward; return this; }

            public QuestTemplate build() {
                return new QuestTemplate(this);
            }
        }
    }

    @Override
    public String toString() {
        return String.format("QuestManager{templates=%d, players=%d}",
            questTemplates.size(), playerProgress.size());
    }

    /** Drops the singleton so that the next world starts with fresh state and its own data files. */
    public static synchronized void resetInstance() {
        instance = null;
    }
}
