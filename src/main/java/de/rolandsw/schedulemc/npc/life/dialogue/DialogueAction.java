package de.rolandsw.schedulemc.npc.life.dialogue;

import de.rolandsw.schedulemc.mission.MissionEventBridge;
import de.rolandsw.schedulemc.mission.MissionStatus;
import de.rolandsw.schedulemc.mission.PlayerMissionManager;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.core.EmotionState;
import de.rolandsw.schedulemc.npc.life.core.MemoryType;
import de.rolandsw.schedulemc.npc.life.core.NPCLifeData;
import de.rolandsw.schedulemc.npc.life.social.Faction;
import de.rolandsw.schedulemc.npc.life.social.FactionManager;
import de.rolandsw.schedulemc.npc.life.social.RumorNetwork;
import de.rolandsw.schedulemc.npc.life.social.RumorType;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.server.level.ServerLevel;

import java.util.function.BiConsumer;

/**
 * DialogueAction - Aktionen die durch Dialogentscheidungen ausgelöst werden
 *
 * Aktionen können den NPC-Zustand, Spieler-Reputation oder die Spielwelt beeinflussen.
 */
public class DialogueAction {

    private final String id;
    private final String description;
    private final BiConsumer<DialogueContext, CustomNPCEntity> action;

    public DialogueAction(String id, String description,
                         BiConsumer<DialogueContext, CustomNPCEntity> action) {
        this.id = id;
        this.description = description;
        this.action = action;
    }

    public String getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public void execute(DialogueContext context, CustomNPCEntity npc) {
        action.accept(context, npc);
    }

    // ═══════════════════════════════════════════════════════════
    // EMOTION ACTIONS
    // ═══════════════════════════════════════════════════════════

    public static DialogueAction triggerEmotion(EmotionState emotion, float intensity) {
        return new DialogueAction(
            "emotion_" + emotion.name(),
            "Trigger: " + emotion.getDisplayName(),
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                if (life != null) {
                    life.getEmotions().trigger(emotion, intensity);
                }
            }
        );
    }

    public static DialogueAction makeHappy(float intensity) {
        return triggerEmotion(EmotionState.HAPPY, intensity);
    }

    public static DialogueAction makeAngry(float intensity) {
        return triggerEmotion(EmotionState.ANGRY, intensity);
    }

    public static DialogueAction makeSuspicious(float intensity) {
        return triggerEmotion(EmotionState.SUSPICIOUS, intensity);
    }

    public static DialogueAction makeFearful(float intensity) {
        return triggerEmotion(EmotionState.FEARFUL, intensity);
    }

    // ═══════════════════════════════════════════════════════════
    // MEMORY/TAG ACTIONS
    // ═══════════════════════════════════════════════════════════

    public static DialogueAction addPlayerTag(String tag) {
        return new DialogueAction(
            "add_tag_" + tag,
            "Add tag: " + tag,
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                if (life != null) {
                    life.getMemory().addPlayerTag(ctx.getPlayer().getUUID(), tag);
                }
            }
        );
    }

    public static DialogueAction removePlayerTag(String tag) {
        return new DialogueAction(
            "remove_tag_" + tag,
            "Tag entfernen: " + tag,
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                if (life != null) {
                    life.getMemory().removePlayerTag(ctx.getPlayer().getUUID(), tag);
                }
            }
        );
    }

    public static DialogueAction addMemory(MemoryType type, String description, int importance) {
        return new DialogueAction(
            "add_memory_" + type.name(),
            "Erinnerung: " + description,
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                if (life != null) {
                    life.getMemory().addMemory(
                        ctx.getPlayer().getUUID(),
                        type,
                        description,
                        importance
                    );
                }
            }
        );
    }

    // ═══════════════════════════════════════════════════════════
    // FACTION ACTIONS
    // ═══════════════════════════════════════════════════════════

    public static DialogueAction modifyFactionReputation(Faction faction, int amount) {
        return new DialogueAction(
            "faction_rep_" + faction.name() + "_" + amount,
            "Reputation " + (amount > 0 ? "+" : "") + amount + " bei " + faction.getDisplayName(),
            (ctx, npc) -> {
                if (npc.level() instanceof ServerLevel level) {
                    FactionManager.getManager(level).modifyReputation(
                        ctx.getPlayer().getUUID(), faction, amount
                    );
                }
            }
        );
    }

    public static DialogueAction modifyNPCFactionReputation(int amount) {
        return new DialogueAction(
            "npc_faction_rep_" + amount,
            "Reputation " + (amount > 0 ? "+" : "") + amount + " bei NPC-Fraktion",
            (ctx, npc) -> {
                if (npc.level() instanceof ServerLevel level) {
                    Faction npcFaction = Faction.forNPCType(npc.getNpcType());
                    FactionManager.getManager(level).modifyReputation(
                        ctx.getPlayer().getUUID(), npcFaction, amount
                    );
                }
            }
        );
    }

    // ═══════════════════════════════════════════════════════════
    // RUMOR ACTIONS
    // ═══════════════════════════════════════════════════════════

    public static DialogueAction spreadRumor(RumorType type, String details) {
        return new DialogueAction(
            "rumor_" + type.name(),
            "Spread rumor: " + type.getDisplayName(),
            (ctx, npc) -> {
                if (npc.level() instanceof ServerLevel level) {
                    RumorNetwork.getNetwork(level).createRumor(
                        ctx.getPlayer().getUUID(),
                        type,
                        details,
                        level.getDayTime() / 24000,
                        npc.getNpcData().getNpcUUID()
                    );
                }
            }
        );
    }

    // ═══════════════════════════════════════════════════════════
    // CONTEXT ACTIONS
    // ═══════════════════════════════════════════════════════════

    public static DialogueAction setFlag(String flag) {
        return new DialogueAction(
            "set_flag_" + flag,
            "Flag setzen: " + flag,
            (ctx, npc) -> ctx.setFlag(flag)
        );
    }

    public static DialogueAction clearFlag(String flag) {
        return new DialogueAction(
            "clear_flag_" + flag,
            "Clear flag: " + flag,
            (ctx, npc) -> ctx.clearFlag(flag)
        );
    }

    public static DialogueAction setVariable(String key, Object value) {
        return new DialogueAction(
            "set_var_" + key,
            "Variable: " + key + " = " + value,
            (ctx, npc) -> ctx.setVariable(key, value)
        );
    }

    // ═══════════════════════════════════════════════════════════
    // TRADE ACTIONS
    // ═══════════════════════════════════════════════════════════

    public static DialogueAction openTradeMenu() {
        return new DialogueAction(
            "open_trade",
            "Open trade menu",
            (ctx, npc) -> {
                ctx.setFlag("open_trade_menu");
                ctx.endDialogue();
            }
        );
    }

    /**
     * Alias für openTradeMenu - Öffnet den Handel
     */
    public static DialogueAction openTrade() {
        return openTradeMenu();
    }

    /**
     * Teilt Gerüchte mit dem Spieler
     */
    public static DialogueAction shareRumors() {
        return new DialogueAction(
            "share_rumors",
            "Share rumors",
            (ctx, npc) -> {
                if (npc.level() instanceof ServerLevel level) {
                    RumorNetwork network = RumorNetwork.getNetwork(level);  // NOPMD
                    // Gebe dem NPC bekannte Gerüchte an den Spieler weiter
                    ctx.setFlag("rumors_shared");
                    // Die tatsächliche Anzeige der Gerüchte wird vom Dialogue-System behandelt
                }
            }
        );
    }

    private static final String NEGOTIATION_SESSION = "negotiation_session";
    /** Reference price used for the negotiation; only the resulting percentage is applied to real prices. */
    private static final int NEGOTIATION_REFERENCE_PRICE = 1000;

    /**
     * Startet eine Preisverhandlung (legt die Session im Dialogkontext ab).
     * Setzt "negotiation_started" oder "negotiation_refused" (NPC verhandelt nicht).
     */
    public static DialogueAction startNegotiation() {
        return new DialogueAction(
            "start_negotiation",
            "Verhandlung starten",
            (ctx, npc) -> {
                if (ctx.getVariable(NEGOTIATION_SESSION) != null) {
                    return;
                }
                var session = de.rolandsw.schedulemc.npc.life.economy.NegotiationSystem
                    .startNegotiation(npc, ctx.getPlayer(), NEGOTIATION_REFERENCE_PRICE, true);
                if (session == null) {
                    ctx.setFlag("negotiation_refused");
                    ctx.setFlag("negotiation_finished");
                } else {
                    ctx.setVariable(NEGOTIATION_SESSION, session);
                    ctx.setFlag("negotiation_started");
                }
            }
        );
    }

    /**
     * Eine Verhandlungsrunde mit der gegebenen Taktik. Der bisher erreichte Rabatt wird sofort als
     * zeitlich begrenzter Rabatt beim NPC hinterlegt (greift beim nächsten Kauf).
     */
    public static DialogueAction negotiate(de.rolandsw.schedulemc.npc.life.economy.NegotiationSystem.NegotiationTactic tactic) {
        return new DialogueAction(
            "negotiate_" + tactic.name().toLowerCase(java.util.Locale.ROOT),
            "Verhandeln: " + tactic.getDisplayName(),
            (ctx, npc) -> {
                if (!(ctx.getVariable(NEGOTIATION_SESSION)
                        instanceof de.rolandsw.schedulemc.npc.life.economy.NegotiationSystem.NegotiationSession session)
                        || npc.getNpcData() == null) {
                    return;
                }
                var result = de.rolandsw.schedulemc.npc.life.economy.NegotiationSystem.negotiate(session, tactic);
                var player = ctx.getPlayer();
                float total = Math.min(session.getTotalDiscount(),
                    de.rolandsw.schedulemc.npc.life.economy.NegotiatedDiscounts.MAX_DISCOUNT);
                if (total > 0f && player != null) {
                    de.rolandsw.schedulemc.npc.life.economy.NegotiatedDiscounts.set(
                        npc.getNpcData().getNpcUUID(), player.getUUID(), total,
                        de.rolandsw.schedulemc.npc.life.economy.NegotiatedDiscounts.DEFAULT_MINUTES);
                }
                if (session.isFinished()) {
                    ctx.setFlag("negotiation_finished");
                }
                if (player != null) {
                    switch (result.type()) {
                        case SUCCESS -> player.sendSystemMessage(Tx.c("The merchant gives in: %s%% discount in total.",
                            Math.round(total * 100)));
                        case NPC_REFUSED -> player.sendSystemMessage(Tx.c("The merchant has lost patience and ends the negotiation."));
                        case FAILED -> player.sendSystemMessage(Tx.c(session.isFinished()
                            ? "The merchant will not budge any further."
                            : "The merchant shakes their head. Try something else."));
                        default -> { }
                    }
                }
            }
        );
    }

    /** Beendet die Verhandlung und merkt sich den ausgehandelten Rabatt (inkl. Erinnerung des NPCs). */
    public static DialogueAction acceptNegotiatedPrice() {
        return new DialogueAction(
            "accept_negotiated_price",
            "Verhandelten Preis akzeptieren",
            (ctx, npc) -> {
                if (ctx.getVariable(NEGOTIATION_SESSION)
                        instanceof de.rolandsw.schedulemc.npc.life.economy.NegotiationSystem.NegotiationSession session) {
                    de.rolandsw.schedulemc.npc.life.economy.NegotiationSystem.acceptPrice(session);
                    ctx.clearVariable(NEGOTIATION_SESSION);
                    ctx.setFlag("negotiation_finished");
                    var player = ctx.getPlayer();
                    if (player != null && session.getTotalDiscount() > 0f) {
                        player.sendSystemMessage(Tx.c("Deal! Your next purchase here is %s%% cheaper.",
                            Math.round(Math.min(session.getTotalDiscount(),
                                de.rolandsw.schedulemc.npc.life.economy.NegotiatedDiscounts.MAX_DISCOUNT) * 100)));
                    }
                }
            }
        );
    }

    /** Bricht die Verhandlung ab (bereits ausgehandelter Rabatt bleibt bestehen). */
    public static DialogueAction cancelNegotiation() {
        return new DialogueAction(
            "cancel_negotiation",
            "Verhandlung abbrechen",
            (ctx, npc) -> {
                if (ctx.getVariable(NEGOTIATION_SESSION)
                        instanceof de.rolandsw.schedulemc.npc.life.economy.NegotiationSystem.NegotiationSession session) {
                    de.rolandsw.schedulemc.npc.life.economy.NegotiationSystem.cancelNegotiation(session);
                    ctx.clearVariable(NEGOTIATION_SESSION);
                }
                ctx.clearFlag("negotiation_started");
                ctx.clearFlag("negotiation_finished");
                ctx.clearFlag("negotiation_refused");
            }
        );
    }

    /**
     * Modifiziert die Fraktions-Reputation (einfacher Alias)
     */
    public static DialogueAction modifyFaction(Faction faction, int amount) {
        return modifyFactionReputation(faction, amount);
    }

    /**
     * Alarmiert NPCs in der Nähe
     */
    public static DialogueAction alertNearbyNPCs(String reason) {
        return new DialogueAction(
            "alert_npcs_" + reason,
            "NPCs alarmieren: " + reason,
            (ctx, npc) -> {
                if (npc.level() instanceof ServerLevel level) {
                    // Finde NPCs im Umkreis von 32 Blöcken
                    var nearbyNPCs = level.getEntitiesOfClass(
                        de.rolandsw.schedulemc.npc.entity.CustomNPCEntity.class,
                        npc.getBoundingBox().inflate(32)
                    );

                    for (var nearbyNPC : nearbyNPCs) {
                        if (nearbyNPC != npc && nearbyNPC.getLifeData() != null) {
                            // Setze Emotions-Trigger basierend auf Grund
                            switch (reason) {
                                case "criminal" -> nearbyNPC.getLifeData().getEmotions()
                                    .trigger(EmotionState.SUSPICIOUS, 0.5f);
                                case "dangerous" -> nearbyNPC.getLifeData().getEmotions()
                                    .trigger(EmotionState.FEARFUL, 0.7f);
                                default -> nearbyNPC.getLifeData().getEmotions()
                                    .trigger(EmotionState.SUSPICIOUS, 0.3f);
                            }
                        }
                    }
                }
            }
        );
    }

    /** Findet den Zeugenbericht, den dieser NPC unterdrücken könnte (Zeuge selbst, sonst bei Polizei das schwerste Verbrechen). */
    @javax.annotation.Nullable
    private static de.rolandsw.schedulemc.npc.life.witness.WitnessReport findBribableReport(
            DialogueContext ctx, CustomNPCEntity npc) {
        var player = ctx.getPlayer();
        if (player == null || npc.getNpcData() == null || !(player.level() instanceof ServerLevel level)) {
            return null;
        }
        var manager = de.rolandsw.schedulemc.npc.life.witness.WitnessManager.getManager(level);
        var report = manager.getReportByWitness(player.getUUID(), npc.getNpcData().getNpcUUID());
        if (report == null && npc.getNpcType() == de.rolandsw.schedulemc.npc.data.NPCType.POLICE) {
            report = manager.getMostSevereCrime(player.getUUID());
        }
        return report;
    }

    /** Bedingung: Es gibt etwas, das dieser NPC für Geld "vergessen" könnte. */
    public static DialogueCondition hasBribableReport() {
        return new DialogueCondition("has_bribable_report", "NPC could be bribed about a crime",
            (ctx, npc) -> findBribableReport(ctx, npc) != null);
    }

    /**
     * Startet einen Bestechungsversuch: ermittelt den relevanten Bericht und einen Richtwert für
     * den Preis (Variable "bribe_amount"). Setzt "bribery_started" bzw. "bribery_nothing_to_hide".
     */
    public static DialogueAction startBribery() {
        return new DialogueAction(
            "start_bribery",
            "Bestechung starten",
            (ctx, npc) -> {
                if (ctx.hasFlag("bribery_accepted")) {
                    return;
                }
                var report = findBribableReport(ctx, npc);
                if (report == null) {
                    ctx.setFlag("bribery_nothing_to_hide");
                    return;
                }
                ctx.setFlag("bribery_started");
                ctx.setVariable("bribe_amount",
                    de.rolandsw.schedulemc.npc.life.witness.BriberySystem.calculateMinimumBribe(npc, report));
                var player = ctx.getPlayer();
                if (player != null) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        de.rolandsw.schedulemc.npc.life.witness.BriberySystem.getBribeHint(npc, report)));
                }
            }
        );
    }

    /**
     * Bietet dem NPC Geld an. Das Geld wird vorab aus dem Wallet genommen und bei allem außer
     * einer akzeptierten Bestechung zurückerstattet. Bei Ablehnung durch die Polizei wird
     * zusätzlich "Bribery" als Verbrechen registriert.
     */
    public static DialogueAction attemptBribe(int amount) {
        return new DialogueAction(
            "attempt_bribe_" + amount,
            "Bestechen: " + amount,
            (ctx, npc) -> {
                var player = ctx.getPlayer();
                var report = findBribableReport(ctx, npc);
                if (player == null || !(player.level() instanceof ServerLevel level)) {
                    return;
                }
                if (report == null) {
                    ctx.setFlag("bribery_nothing_to_hide");
                    return;
                }
                if (de.rolandsw.schedulemc.economy.WalletManager.getBalance(player.getUUID()) < amount) {
                    ctx.setFlag("payment_failed");
                    player.sendSystemMessage(Tx.c("You do not have enough cash on you."));
                    return;
                }
                de.rolandsw.schedulemc.economy.WalletManager.removeMoney(player.getUUID(), amount);
                var result = de.rolandsw.schedulemc.npc.life.witness.BriberySystem.attemptBribe(player, npc, report, amount);
                ctx.clearFlag("bribery_accepted");
                ctx.clearFlag("bribery_wants_more");
                ctx.clearFlag("bribery_refused");
                if (result.isSuccess()) {
                    ctx.setFlag("bribery_accepted");
                    player.sendSystemMessage(Tx.c("The money disappears into a pocket. Nobody saw anything."));
                    return;
                }
                // Not accepted: the money comes back
                de.rolandsw.schedulemc.economy.WalletManager.addMoney(player.getUUID(), amount);
                switch (result) {
                    case WANTS_MORE -> {
                        ctx.setFlag("bribery_wants_more");
                        player.sendSystemMessage(Tx.c("\"That is not enough.\""));
                    }
                    case UNBRIBEABLE -> {
                        ctx.setFlag("bribery_refused");
                        player.sendSystemMessage(Tx.c("This person cannot be bought."));
                    }
                    case REFUSED_AND_REPORTED -> {
                        ctx.setFlag("bribery_refused");
                        player.sendSystemMessage(Tx.c("The officer rejects your offer and reports the bribery attempt!"));
                        de.rolandsw.schedulemc.npc.life.witness.WitnessManager.getManager(level).registerCrime(
                            player, de.rolandsw.schedulemc.npc.life.witness.CrimeType.BRIBERY,
                            player.blockPosition(), level, null);
                    }
                    default -> {
                        ctx.setFlag("bribery_refused");
                        player.sendSystemMessage(Tx.c("Your offer is rejected."));
                    }
                }
            }
        );
    }

    /** Redemption quest step with an NPC of the quest's faction (start quest or perform its task). */
    public static DialogueAction redemptionStep() {
        return new DialogueAction(
            "redemption_step",
            "Wiedergutmachung",
            (ctx, npc) -> {
                var player = ctx.getPlayer();
                if (player == null || npc.getNpcData() == null) return;
                var faction = Faction.forNPCType(npc.getNpcType());
                de.rolandsw.schedulemc.npc.life.quest.RedemptionQuestManager.getInstance()
                    .interact(player, npc.getNpcData().getNpcUUID(), faction);
            }
        );
    }

    /**
     * Prüft ob NPC eine Quest hat
     */
    public static DialogueAction checkForQuest() {
        return new DialogueAction(
            "check_quest",
            "Check quest",
            (ctx, npc) -> {
                // Setze Flag wenn Quest verfügbar
                // Die tatsächliche Quest-Logik wird vom Quest-System behandelt
                ctx.setFlag("quest_available");
            }
        );
    }

    /**
     * Bietet eine Quest an
     */
    public static DialogueAction offerQuest() {
        return new DialogueAction(
            "offer_quest",
            "Quest anbieten",
            (ctx, npc) -> {
                ctx.setFlag("quest_offered");
                // Die Quest-Daten werden vom Quest-System bereitgestellt
            }
        );
    }

    /**
     * Öffnet illegalen Handel
     */
    public static DialogueAction openIllegalTrade() {
        return new DialogueAction(
            "open_illegal_trade",
            "Open illegal trade",
            (ctx, npc) -> {
                ctx.setFlag("open_illegal_trade_menu");
                ctx.endDialogue();
            }
        );
    }

    /**
     * Zahlt Geld
     */
    public static DialogueAction payMoney(int amount) {
        return new DialogueAction(
            "pay_money_" + amount,
            "Bezahlen: " + amount + " coins",
            (ctx, npc) -> {
                var player = ctx.getPlayer();
                if (player != null) {
                    // Geld vom Spieler abziehen
                    double balance = de.rolandsw.schedulemc.economy.WalletManager.getBalance(player.getUUID());
                    if (balance >= amount) {
                        de.rolandsw.schedulemc.economy.WalletManager.removeMoney(player.getUUID(), amount);
                        ctx.setFlag("payment_successful");
                    } else {
                        ctx.setFlag("payment_failed");
                    }
                }
            }
        );
    }

    /**
     * Alias für setVariable mit String-Wert
     */
    public static DialogueAction setVariable(String key, String value) {
        return new DialogueAction(
            "set_var_" + key,
            "Variable: " + key + " = " + value,
            (ctx, npc) -> ctx.setVariable(key, value)
        );
    }

    /** Gewährt dem Spieler einen zeitlich begrenzten Rabatt bei diesem NPC (greift beim nächsten Kauf). */
    public static DialogueAction giveTempDiscount(float discount, int durationMinutes) {
        return new DialogueAction(
            "temp_discount_" + (int)(discount * 100),
            "Temporary discount: " + (int)(discount * 100) + "%",
            (ctx, npc) -> {
                var player = ctx.getPlayer();
                if (player == null || npc.getNpcData() == null) {
                    return;
                }
                de.rolandsw.schedulemc.npc.life.economy.NegotiatedDiscounts.set(
                    npc.getNpcData().getNpcUUID(), player.getUUID(), discount, durationMinutes);
                player.sendSystemMessage(Tx.c("You get %s%% off your next purchase here (%s min).",
                    Math.round(discount * 100), durationMinutes));
            }
        );
    }

    // ═══════════════════════════════════════════════════════════
    // DIALOGUE FLOW ACTIONS
    // ═══════════════════════════════════════════════════════════

    public static DialogueAction endDialogue() {
        return new DialogueAction(
            "end_dialogue",
            "Dialog beenden",
            (ctx, npc) -> ctx.endDialogue()
        );
    }

    public static DialogueAction jumpToNode(String nodeId) {
        return new DialogueAction(
            "jump_to_" + nodeId,
            "Jump to: " + nodeId,
            (ctx, npc) -> ctx.setNextNodeId(nodeId)
        );
    }

    // ═══════════════════════════════════════════════════════════
    // QUEST ACTIONS
    // ═══════════════════════════════════════════════════════════

    public static DialogueAction startQuest(String questId) {
        return new DialogueAction(
            "start_quest_" + questId,
            "Quest starten: " + questId,
            (ctx, npc) -> {
                ctx.setFlag("quest_started_" + questId);
                ctx.setVariable("active_quest", questId);
            }
        );
    }

    public static DialogueAction completeQuest(String questId) {
        return new DialogueAction(
            "complete_quest_" + questId,
            "Complete quest: " + questId,
            (ctx, npc) -> {
                ctx.setFlag("quest_completed_" + questId);
                ctx.clearFlag("quest_started_" + questId);
            }
        );
    }

    // ═══════════════════════════════════════════════════════════
    // COMBINATORS
    // ═══════════════════════════════════════════════════════════

    public static DialogueAction sequence(DialogueAction... actions) {
        return new DialogueAction(
            "sequence",
            "Sequence of actions",
            (ctx, npc) -> {
                for (DialogueAction action : actions) {
                    action.execute(ctx, npc);
                }
            }
        );
    }

    public static DialogueAction conditional(DialogueCondition condition,
                                            DialogueAction ifTrue,
                                            DialogueAction ifFalse) {
        return new DialogueAction(
            "conditional",
            "Bedingte Aktion",
            (ctx, npc) -> {
                if (condition.test(ctx, npc)) {
                    ifTrue.execute(ctx, npc);
                } else if (ifFalse != null) {
                    ifFalse.execute(ctx, npc);
                }
            }
        );
    }

    // ═══════════════════════════════════════════════════════════
    // MISSION ACTIONS
    // ═══════════════════════════════════════════════════════════

    /**
     * Gibt dem Spieler eine Mission (akzeptiert sie automatisch).
     * @param definitionId ID der MissionDefinition aus MissionRegistry
     */
    public static DialogueAction giveMission(String definitionId) {
        return new DialogueAction(
            "give_mission_" + definitionId,
            "Mission vergeben: " + definitionId,
            (ctx, npc) -> {
                PlayerMissionManager mgr = PlayerMissionManager.getInstance();
                if (mgr != null) {
                    mgr.acceptMission(ctx.getPlayer(), definitionId);
                }
            }
        );
    }

    /**
     * Zahlt die Belohnung einer abgeschlossenen Mission aus (COMPLETED → CLAIMED).
     * @param definitionId ID der MissionDefinition
     */
    public static DialogueAction claimMissionReward(String definitionId) {
        return new DialogueAction(
            "claim_mission_" + definitionId,
            "Missionsbelohnung auszahlen: " + definitionId,
            (ctx, npc) -> {
                PlayerMissionManager mgr = PlayerMissionManager.getInstance();
                if (mgr == null) return;
                mgr.getPlayerMissions(ctx.getPlayer().getUUID()).stream()
                    .filter(m -> m.getDefinitionId().equals(definitionId)
                              && m.getStatus() == MissionStatus.COMPLETED)
                    .findFirst()
                    .ifPresent(m -> mgr.claimMission(ctx.getPlayer(), m.getMissionId()));
            }
        );
    }

    /**
     * Feuert ein Missions-Tracking-Event.
     * @param trackingKey Schlüssel, z.B. "package_delivered", "npc_talked"
     */
    public static DialogueAction trackMissionEvent(String trackingKey) {
        return new DialogueAction(
            "track_event_" + trackingKey,
            "Event tracken: " + trackingKey,
            (ctx, npc) -> MissionEventBridge.fireTransactionCompleted(ctx.getPlayer())
        );
    }

    // ═══════════════════════════════════════════════════════════
    // NO-OP
    // ═══════════════════════════════════════════════════════════

    public static DialogueAction none() {
        return new DialogueAction("none", "No action", (ctx, npc) -> {});
    }
}
