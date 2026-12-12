package de.rolandsw.schedulemc.npc.life.dialogue;

import de.rolandsw.schedulemc.mission.MissionStatus;
import de.rolandsw.schedulemc.mission.PlayerMissionManager;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.core.EmotionState;
import de.rolandsw.schedulemc.npc.life.core.NPCLifeData;
import de.rolandsw.schedulemc.npc.life.social.Faction;
import de.rolandsw.schedulemc.npc.life.social.FactionManager;
import de.rolandsw.schedulemc.npc.life.social.FactionRelation;
import net.minecraft.server.level.ServerLevel;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiPredicate;

/**
 * DialogueCondition - Bedingungen für Dialogoptionen
 *
 * Bestimmt ob eine Dialogoption verfügbar/sichtbar ist.
 */
public class DialogueCondition {

    private final String id;
    private final String description;
    private final BiPredicate<DialogueContext, CustomNPCEntity> predicate;

    public DialogueCondition(String id, String description,
                             BiPredicate<DialogueContext, CustomNPCEntity> predicate) {
        this.id = id;
        this.description = description;
        this.predicate = predicate;
    }

    public String getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public boolean test(DialogueContext context, CustomNPCEntity npc) {
        return predicate.test(context, npc);
    }

    // ═══════════════════════════════════════════════════════════
    // STANDARD CONDITIONS - EMOTIONS
    // ═══════════════════════════════════════════════════════════

    public static DialogueCondition npcIsHappy() {
        return new DialogueCondition("npc_happy", "NPC is happy",
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                return life != null && life.getEmotions().getCurrentEmotion() == EmotionState.HAPPY;
            });
    }

    public static DialogueCondition npcIsAngry() {
        return new DialogueCondition("npc_angry", "NPC is upset",
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                return life != null && life.getEmotions().getCurrentEmotion() == EmotionState.ANGRY;
            });
    }

    public static DialogueCondition npcIsFearful() {
        return new DialogueCondition("npc_fearful", "NPC hat Angst",
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                return life != null && life.getEmotions().getCurrentEmotion() == EmotionState.FEARFUL;
            });
    }

    public static DialogueCondition npcIsSuspicious() {
        return new DialogueCondition("npc_suspicious", "NPC is suspicious",
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                return life != null && life.getEmotions().getCurrentEmotion() == EmotionState.SUSPICIOUS;
            });
    }

    // ═══════════════════════════════════════════════════════════
    // STANDARD CONDITIONS - REPUTATION
    // ═══════════════════════════════════════════════════════════

    public static DialogueCondition playerHasTag(String tag) {
        return new DialogueCondition("player_tag_" + tag, "Player has tag: " + tag,
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                return life != null && life.getMemory().playerHasTag(ctx.getPlayer().getUUID(), tag);
            });
    }

    public static DialogueCondition playerDoesNotHaveTag(String tag) {
        return new DialogueCondition("player_no_tag_" + tag, "Player does not have tag: " + tag,
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                return life == null || !life.getMemory().playerHasTag(ctx.getPlayer().getUUID(), tag);
            });
    }

    /**
     * Alias für playerHasTag - Prüft ob Spieler einen Tag hat
     */
    public static DialogueCondition hasPlayerTag(String tag) {
        return playerHasTag(tag);
    }

    /**
     * Prüft Fraktions-Reputation (einfache Version mit int)
     */
    public static DialogueCondition factionStanding(Faction faction, int minRep) {
        return factionReputationAtLeast(faction, minRep);
    }

    /**
     * Prüft ob NPC-Trait über einem Wert liegt
     */
    public static DialogueCondition npcTraitAbove(String trait, int minValue) {
        return new DialogueCondition("npc_trait_" + trait + "_above_" + minValue,
            "NPC " + trait + " >= " + minValue,
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                if (life == null) return false;
                return switch (trait.toLowerCase(Locale.ROOT)) {
                    case "greed" -> life.getTraits().getGreed() >= minValue;
                    case "courage" -> life.getTraits().getCourage() >= minValue;
                    case "honesty" -> life.getTraits().getHonesty() >= minValue;
                    case "sociability" -> life.getTraits().getSociability() >= minValue;
                    default -> false;
                };
            });
    }

    /**
     * Prüft ob NPC-Trait unter einem Wert liegt
     */
    public static DialogueCondition npcTraitBelow(String trait, int maxValue) {
        return new DialogueCondition("npc_trait_" + trait + "_below_" + maxValue,
            "NPC " + trait + " < " + maxValue,
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                if (life == null) return true;
                return switch (trait.toLowerCase(Locale.ROOT)) {
                    case "greed" -> life.getTraits().getGreed() < maxValue;
                    case "courage" -> life.getTraits().getCourage() < maxValue;
                    case "honesty" -> life.getTraits().getHonesty() < maxValue;
                    case "sociability" -> life.getTraits().getSociability() < maxValue;
                    default -> true;
                };
            });
    }

    /**
     * Prüft NPC-Emotion mit Intensität
     */
    public static DialogueCondition npcEmotion(EmotionState emotion, int minIntensity) {
        return new DialogueCondition("npc_emotion_" + emotion.name() + "_" + minIntensity,
            "NPC feels " + emotion.getDisplayName() + " >= " + minIntensity,
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                if (life == null) return false;
                return life.getEmotions().getCurrentEmotion() == emotion &&
                       life.getEmotions().getCurrentIntensity() >= minIntensity;
            });
    }

    /**
     * Zufällige Bedingung mit Chance
     */
    public static DialogueCondition random(float chance) {
        return new DialogueCondition("random_" + (int)(chance * 100),
            "Random " + (int)(chance * 100) + "%",
            (ctx, npc) -> ThreadLocalRandom.current().nextDouble() < chance);
    }

    public static DialogueCondition factionReputationAtLeast(Faction faction, int minRep) {
        return new DialogueCondition("faction_rep_" + faction.name() + "_" + minRep,
            "Mindestens " + minRep + " Reputation bei " + faction.getDisplayName(),
            (ctx, npc) -> {
                if (!(npc.level() instanceof ServerLevel level)) return false;
                FactionRelation rel = FactionManager.getManager(level)
                    .getRelation(ctx.getPlayer().getUUID(), faction);
                return rel.getReputation() >= minRep;
            });
    }

    public static DialogueCondition factionStandingAtLeast(Faction faction, FactionRelation.FactionStanding minStanding) {
        return new DialogueCondition("faction_standing_" + faction.name() + "_" + minStanding.name(),
            "Mindestens " + minStanding.getDisplayName() + " bei " + faction.getDisplayName(),
            (ctx, npc) -> {
                if (!(npc.level() instanceof ServerLevel level)) return false;
                FactionRelation rel = FactionManager.getManager(level)
                    .getRelation(ctx.getPlayer().getUUID(), faction);
                return rel.getStanding().ordinal() >= minStanding.ordinal();
            });
    }

    // ═══════════════════════════════════════════════════════════
    // STANDARD CONDITIONS - TRAITS
    // ═══════════════════════════════════════════════════════════

    public static DialogueCondition npcCourageAtLeast(int minCourage) {
        return new DialogueCondition("npc_courage_" + minCourage, "NPC Mut >= " + minCourage,
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                return life != null && life.getTraits().getCourage() >= minCourage;
            });
    }

    public static DialogueCondition npcHonestyAtLeast(int minHonesty) {
        return new DialogueCondition("npc_honesty_" + minHonesty, "NPC Ehrlichkeit >= " + minHonesty,
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                return life != null && life.getTraits().getHonesty() >= minHonesty;
            });
    }

    public static DialogueCondition npcGreedAtLeast(int minGreed) {
        return new DialogueCondition("npc_greed_" + minGreed, "NPC Gier >= " + minGreed,
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                return life != null && life.getTraits().getGreed() >= minGreed;
            });
    }

    // ═══════════════════════════════════════════════════════════
    // STANDARD CONDITIONS - PLAYER STATE
    // ═══════════════════════════════════════════════════════════

    public static DialogueCondition playerHasItem(String itemId) {
        return new DialogueCondition("player_has_" + itemId, "Player has item: " + itemId,
            (ctx, npc) -> {
                for (var stack : ctx.getPlayer().getInventory().items) {
                    if (stack.getItem().getDescriptionId().contains(itemId)) {
                        return true;
                    }
                }
                return false;
            });
    }

    /** The player has finished quests that can be handed in at this NPC. */
    public static DialogueCondition questReadyToTurnIn() {
        return new DialogueCondition("quest_ready", "Quest ready to turn in",
            (ctx, npc) -> ctx.getPlayer() != null && npc.getNpcData() != null
                && !de.rolandsw.schedulemc.npc.life.quest.QuestEventHandler.getCompletableQuests(ctx.getPlayer(), npc).isEmpty());
    }

    /** The player has an unfinished quest from this NPC. */
    public static DialogueCondition hasActiveQuestFromNpc() {
        return new DialogueCondition("quest_active", "Active quest from this NPC",
            (ctx, npc) -> {
                var player = ctx.getPlayer();
                if (player == null || npc.getNpcData() == null
                    || !(player.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
                java.util.UUID giver = npc.getNpcData().getNpcUUID();
                return de.rolandsw.schedulemc.npc.life.quest.QuestManager.getManager(level).getProgress(player)
                    .getActiveQuests().values().stream().anyMatch(q -> q.getQuestGiverNPC().equals(giver));
            });
    }

    /** Player can start or continue a redemption quest with this NPC's faction. */
    public static DialogueCondition redemptionAvailable() {
        return new DialogueCondition("redemption_available", "Redemption quest available",
            (ctx, npc) -> ctx.getPlayer() != null && de.rolandsw.schedulemc.npc.life.quest.RedemptionQuestManager
                .getInstance().isAvailableAt(ctx.getPlayer().getUUID(), Faction.forNPCType(npc.getNpcType())));
    }

    public static DialogueCondition playerHasMoney(int amount) {
        return new DialogueCondition("player_money_" + amount, "Player has at least " + amount + " Geld",
            (ctx, npc) -> {
                // Echte Geldprüfung mit WalletManager und EconomyManager
                var player = ctx.getPlayer();
                if (player == null) return false;

                // 1. Prüfe Wallet (Bargeld)
                double walletBalance = de.rolandsw.schedulemc.economy.WalletManager.getBalance(player.getUUID());

                // 2. Prüfe Bankkonto
                double bankBalance = de.rolandsw.schedulemc.economy.EconomyManager.getBalance(player.getUUID());

                // Gesamtvermögen (Bargeld + Bank)
                double totalMoney = walletBalance + bankBalance;

                return totalMoney >= amount;
            });
    }

    // ═══════════════════════════════════════════════════════════
    // STANDARD CONDITIONS - CONTEXT
    // ═══════════════════════════════════════════════════════════

    public static DialogueCondition hasVisitedNode(String nodeId) {
        return new DialogueCondition("visited_" + nodeId, "Node besucht: " + nodeId,
            (ctx, npc) -> ctx.hasVisitedNode(nodeId));
    }

    public static DialogueCondition hasNotVisitedNode(String nodeId) {
        return new DialogueCondition("not_visited_" + nodeId, "Node not visited: " + nodeId,
            (ctx, npc) -> !ctx.hasVisitedNode(nodeId));
    }

    public static DialogueCondition isFirstConversation() {
        return new DialogueCondition("first_conversation", "First conversation",
            (ctx, npc) -> {
                NPCLifeData life = npc.getLifeData();
                return life == null || life.getMemory().getPlayerProfile(ctx.getPlayer().getUUID())
                    .getTotalTransactions() == 0;
            });
    }

    public static DialogueCondition contextFlagSet(String flag) {
        return new DialogueCondition("flag_" + flag, "Flag set: " + flag,
            (ctx, npc) -> ctx.hasFlag(flag));
    }

    // ═══════════════════════════════════════════════════════════
    // COMBINATORS
    // ═══════════════════════════════════════════════════════════

    public static DialogueCondition and(DialogueCondition... conditions) {
        return new DialogueCondition("and", "All conditions fulfilled",
            (ctx, npc) -> {
                for (DialogueCondition c : conditions) {
                    if (!c.test(ctx, npc)) return false;
                }
                return true;
            });
    }

    public static DialogueCondition or(DialogueCondition... conditions) {
        return new DialogueCondition("or", "One condition fulfilled",
            (ctx, npc) -> {
                for (DialogueCondition c : conditions) {
                    if (c.test(ctx, npc)) return true;
                }
                return false;
            });
    }

    public static DialogueCondition not(DialogueCondition condition) {
        return new DialogueCondition("not_" + condition.id, "Nicht: " + condition.description,
            (ctx, npc) -> !condition.test(ctx, npc));
    }

    // ═══════════════════════════════════════════════════════════
    // ALWAYS/NEVER
    // ═══════════════════════════════════════════════════════════

    public static DialogueCondition always() {
        return new DialogueCondition("always", "Immer",
            (ctx, npc) -> true);
    }

    public static DialogueCondition never() {
        return new DialogueCondition("never", "Nie",
            (ctx, npc) -> false);
    }

    // ═══════════════════════════════════════════════════════════
    // MISSION CONDITIONS
    // ═══════════════════════════════════════════════════════════

    /**
     * Prüft ob der Spieler eine Mission mit einem bestimmten Status hat.
     * @param definitionId ID der MissionDefinition
     * @param status z.B. MissionStatus.ACTIVE, MissionStatus.COMPLETED
     */
    public static DialogueCondition hasMissionStatus(String definitionId, MissionStatus status) {
        return new DialogueCondition(
            "mission_status_" + definitionId + "_" + status.name(),
            "Mission '" + definitionId + "' hat Status " + status.name(),
            (ctx, npc) -> {
                PlayerMissionManager mgr = PlayerMissionManager.getInstance();
                if (mgr == null) return false;
                return mgr.getPlayerMissions(ctx.getPlayer().getUUID()).stream()
                    .anyMatch(m -> m.getDefinitionId().equals(definitionId)
                               && m.getStatus() == status);
            }
        );
    }

    /**
     * Prüft ob der NPC diese Mission anbietet (in NPCData.missionIds).
     */
    public static DialogueCondition npcHasMission(String definitionId) {
        return new DialogueCondition(
            "npc_has_mission_" + definitionId,
            "NPC hat Mission: " + definitionId,
            (ctx, npc) -> npc.getNpcData() != null
                && npc.getNpcData().getMissionIds().contains(definitionId)
        );
    }

    /**
     * Prüft ob der Spieler KEINE aktive oder abgeschlossene Mission mit dieser ID hat.
     * Nützlich um den "Mission anbieten"-Ast anzuzeigen.
     */
    public static DialogueCondition hasNoActiveMission(String definitionId) {
        return new DialogueCondition(
            "no_active_mission_" + definitionId,
            "No active/completed mission: " + definitionId,
            (ctx, npc) -> {
                PlayerMissionManager mgr = PlayerMissionManager.getInstance();
                if (mgr == null) return true;
                return mgr.getPlayerMissions(ctx.getPlayer().getUUID()).stream()
                    .noneMatch(m -> m.getDefinitionId().equals(definitionId)
                        && (m.getStatus() == MissionStatus.ACTIVE
                            || m.getStatus() == MissionStatus.COMPLETED));
            }
        );
    }
}
