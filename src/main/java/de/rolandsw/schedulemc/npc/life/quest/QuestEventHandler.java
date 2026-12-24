package de.rolandsw.schedulemc.npc.life.quest;

import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * QuestEventHandler - Verarbeitet Events für das Quest-System
 *
 * Hört auf Minecraft-Events und aktualisiert Quest-Fortschritt entsprechend.
 */
@Mod.EventBusSubscriber(modid = "schedulemc", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class QuestEventHandler {

    /** Information key for "asked around for rumors" (investigation quests). */
    public static final String INFO_RUMORS = "rumors";

    // ═══════════════════════════════════════════════════════════
    // ITEM EVENTS
    // ═══════════════════════════════════════════════════════════

    /**
     * Verarbeitet Item-Pickup für Sammelquests
     */
    @SubscribeEvent
    public static void onItemPickup(EntityItemPickupEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;

        ItemStack stack = event.getItem().getItem();

        // Quest-Fortschritt aktualisieren
        QuestManager manager = QuestManager.getManager(level);
        QuestProgress progress = manager.getProgress(player);
        progress.reportItemProgress(stack);
    }

    // ═══════════════════════════════════════════════════════════
    // KILL EVENTS
    // ═══════════════════════════════════════════════════════════

    /**
     * Verarbeitet Kills für Eliminierungs-Quests
     */
    @SubscribeEvent
    public static void onEntityKill(LivingDeathEvent event) {
        Entity killer = event.getSource().getEntity();
        if (!(killer instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;

        LivingEntity victim = event.getEntity();
        String entityType = getEntityTypeName(victim);

        // Quest-Fortschritt aktualisieren
        QuestManager manager = QuestManager.getManager(level);
        QuestProgress progress = manager.getProgress(player);
        progress.reportKill(entityType);
    }

    /**
     * Ermittelt den Entity-Typ-Namen
     */
    private static String getEntityTypeName(Entity entity) {
        return entity.getType().getDescriptionId()
            .replace("entity.minecraft.", "")
            .replace("entity.schedulemc.", "");
    }

    // ═══════════════════════════════════════════════════════════
    // INTERACTION EVENTS
    // ═══════════════════════════════════════════════════════════

    /**
     * Verarbeitet NPC-Interaktionen für Dialog-/Verhandlungs-Quests
     */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getTarget() instanceof CustomNPCEntity npc)) return;
        if (!(player.level() instanceof ServerLevel level)) return;

        // Quest-Fortschritt für NPC-Gespräche
        QuestManager manager = QuestManager.getManager(level);
        QuestProgress progress = manager.getProgress(player);
        progress.reportNPCInteraction(npc.getNpcData().getNpcUUID());

        // Lieferungen: mitgefuehrte Items an den Ziel-NPC uebergeben
        refreshCollectGoals(player, progress, level);
        handInDeliveries(player, npc);
    }

    /** Sammelziel, dessen Waren beim Abschluss abgegeben werden (das Startpaket einer Lieferung nicht). */
    static boolean isCollectGoal(QuestObjective obj) {
        return obj.getType() == QuestObjective.ObjectiveType.COLLECT_ITEMS
            && obj.getTargetItem() != null && !"collect_package".equals(obj.getId());
    }

    static int countItem(ServerPlayer player, net.minecraft.world.item.Item item) {
        int count = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() == item) count += inv.getItem(i).getCount();
        }
        return count;
    }

    static void takeItem(ServerPlayer player, net.minecraft.world.item.Item item, int amount) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && amount > 0; i++) {
            ItemStack slot = inv.getItem(i);
            if (slot.getItem() == item) {
                int take = Math.min(slot.getCount(), amount);
                slot.shrink(take);
                amount -= take;
            }
        }
    }

    /** Was schon im Inventar liegt, zaehlt beim Ansprechen eines NPC. */
    private static void refreshCollectGoals(ServerPlayer player, QuestProgress progress, ServerLevel level) {
        for (Quest quest : progress.getActiveQuests().values()) {
            for (QuestObjective obj : quest.getObjectives()) {
                if (isCollectGoal(obj) && !obj.isCompleted()) {
                    obj.setProgress(countItem(player, obj.getTargetItem()));
                    quest.updateStatus(level.getDayTime() / 24000);
                }
            }
        }
    }

    /**
     * Uebergibt die benoetigten Items aus dem Inventar an den NPC, sofern der Spieler eine
     * aktive Lieferquest mit diesem NPC als Ziel hat. Die Items werden verbraucht.
     *
     * @return Anzahl uebergebener Items
     */
    public static int handInDeliveries(ServerPlayer player, CustomNPCEntity npc) {
        if (!(player.level() instanceof ServerLevel level)) return 0;
        QuestProgress progress = QuestManager.getManager(level).getProgress(player);
        java.util.UUID npcId = npc.getNpcData().getNpcUUID();
        int total = 0;
        for (Quest quest : progress.getActiveQuests().values()) {
            for (QuestObjective obj : quest.getObjectives()) {
                if (obj.getType() != QuestObjective.ObjectiveType.DELIVER_TO_NPC
                    || obj.isCompleted() || obj.getTargetItem() == null
                    || !npcId.equals(obj.getTargetNPC())) {
                    continue;
                }
                int needed = obj.getRequiredProgress() - obj.getCurrentProgress();
                int taken = 0;
                var inv = player.getInventory();
                for (int i = 0; i < inv.getContainerSize() && taken < needed; i++) {
                    ItemStack slot = inv.getItem(i);
                    if (slot.getItem() == obj.getTargetItem()) {
                        int take = Math.min(slot.getCount(), needed - taken);
                        slot.shrink(take);
                        taken += take;
                    }
                }
                if (taken > 0) {
                    reportDelivery(player, npc, new ItemStack(obj.getTargetItem(), taken));
                    de.rolandsw.schedulemc.mission.MissionEventBridge.firePackageDelivered(player);
                    total += taken;
                    player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c(
                        "§aDelivered: %s x%s", obj.getTargetItem().getDescription(), taken));
                    quest.updateStatus(level.getDayTime() / 24000);
                    if (quest.isReadyToComplete()) {
                        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c(
                            "§6Quest objectives done: §e%s §6- report back to the quest giver.", de.rolandsw.schedulemc.util.Tx.p(player.getUUID(), quest.getTitle())));
                    }
                }
            }
        }
        return total;
    }

    /**
     * Aktive, noch nicht erfuellte Eskort-Ziele fuer den gegebenen NPC (Spieler -> Ziel).
     */
    public static java.util.Map<ServerPlayer, QuestObjective> getActiveEscorts(ServerLevel level, CustomNPCEntity npc) {
        java.util.Map<ServerPlayer, QuestObjective> result = new java.util.HashMap<>();
        java.util.UUID npcId = npc.getNpcData().getNpcUUID();
        QuestManager manager = QuestManager.getManager(level);
        for (ServerPlayer player : level.players()) {
            for (Quest quest : manager.getProgress(player).getActiveQuests().values()) {
                for (QuestObjective obj : quest.getObjectives()) {
                    if (obj.getType() == QuestObjective.ObjectiveType.ESCORT_NPC
                        && !obj.isCompleted() && npcId.equals(obj.getTargetNPC())) {
                        result.put(player, obj);
                    }
                }
            }
        }
        return result;
    }

    // ═══════════════════════════════════════════════════════════
    // LOCATION TRACKING
    // ═══════════════════════════════════════════════════════════

    /**
     * Muss regelmäßig aufgerufen werden um Positions-Ziele zu tracken
     * (z.B. alle 20 Ticks pro Spieler)
     */
    public static void tickPlayerLocation(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;

        BlockPos pos = player.blockPosition();

        QuestManager manager = QuestManager.getManager(level);
        QuestProgress progress = manager.getProgress(player);
        progress.reportLocationProgress(pos);
    }

    // ═══════════════════════════════════════════════════════════
    // MANUAL PROGRESS UPDATES
    // ═══════════════════════════════════════════════════════════

    /**
     * Meldet, dass ein Spieler Items an einen NPC geliefert hat
     */
    public static void reportDelivery(ServerPlayer player, CustomNPCEntity npc, ItemStack deliveredItem) {
        if (!(player.level() instanceof ServerLevel level)) return;

        QuestManager manager = QuestManager.getManager(level);
        QuestProgress progress = manager.getProgress(player);

        // Suche nach Liefer-Objectives
        for (Quest quest : progress.getActiveQuests().values()) {
            for (QuestObjective obj : quest.getObjectives()) {
                if (obj.getType() == QuestObjective.ObjectiveType.DELIVER_TO_NPC) {
                    if (obj.getTargetNPC() != null &&
                        obj.getTargetNPC().equals(npc.getNpcData().getNpcUUID())) {

                        if (obj.getTargetItem() != null &&
                            obj.getTargetItem() == deliveredItem.getItem()) {

                            obj.addProgress(deliveredItem.getCount());
                        }
                    }
                }
            }
        }
    }

    /**
     * Meldet erfolgreiche Verhandlung
     */
    public static void reportSuccessfulNegotiation(ServerPlayer player, CustomNPCEntity npc) {
        if (!(player.level() instanceof ServerLevel level)) return;

        QuestManager manager = QuestManager.getManager(level);
        QuestProgress progress = manager.getProgress(player);

        // Suche nach Verhandlungs-Objectives
        for (Quest quest : progress.getActiveQuests().values()) {
            for (QuestObjective obj : quest.getObjectives()) {
                if (obj.getType() == QuestObjective.ObjectiveType.NEGOTIATE_DEAL) {
                    if (obj.getTargetNPC() != null &&
                        obj.getTargetNPC().equals(npc.getNpcData().getNpcUUID())) {

                        obj.addProgress(1);
                    }
                }
            }
        }
    }

    /**
     * Meldet gefundene Information (für Ermittlungs-Quests)
     */
    public static void reportInformationFound(ServerPlayer player, String informationKey) {
        if (!(player.level() instanceof ServerLevel level)) return;

        QuestManager manager = QuestManager.getManager(level);
        QuestProgress progress = manager.getProgress(player);

        // Suche nach Informations-Objectives
        for (Quest quest : progress.getActiveQuests().values()) {
            for (QuestObjective obj : quest.getObjectives()) {
                if (obj.getType() == QuestObjective.ObjectiveType.FIND_INFORMATION) {
                    if (obj.getTargetEntityType() != null &&
                        obj.getTargetEntityType().equals(informationKey)) {

                        obj.addProgress(1);
                    }
                }
            }
        }
    }

    /**
     * Meldet, dass Eskorte-Ziel erreicht wurde
     */
    public static void reportEscortArrival(ServerPlayer player, CustomNPCEntity escortedNPC, BlockPos destination) {
        if (!(player.level() instanceof ServerLevel level)) return;

        QuestManager manager = QuestManager.getManager(level);
        QuestProgress progress = manager.getProgress(player);

        // Suche nach Eskorte-Objectives
        for (Quest quest : progress.getActiveQuests().values()) {
            for (QuestObjective obj : quest.getObjectives()) {
                if (obj.getType() == QuestObjective.ObjectiveType.ESCORT_NPC) {
                    if (obj.getTargetNPC() != null &&
                        obj.getTargetNPC().equals(escortedNPC.getNpcData().getNpcUUID())) {

                        // Prüfe ob Ziel erreicht
                        if (obj.getTargetLocation() != null) {
                            double distance = Math.sqrt(destination.distSqr(obj.getTargetLocation()));
                            if (distance <= obj.getLocationRadius()) {
                                obj.addProgress(1);
                            }
                        }
                    }
                }
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // QUEST COMPLETION
    // ═══════════════════════════════════════════════════════════

    /**
     * Prüft ob ein Spieler Quests bei einem NPC abschließen kann
     */
    public static java.util.List<Quest> getCompletableQuests(ServerPlayer player, CustomNPCEntity npc) {
        if (!(player.level() instanceof ServerLevel level)) {
            return java.util.Collections.emptyList();
        }

        QuestManager manager = QuestManager.getManager(level);
        QuestProgress progress = manager.getProgress(player);

        return progress.getQuestsReadyToCompleteAt(npc.getNpcData().getNpcUUID());
    }

    /**
     * Schließt eine Quest beim Quest-Geber ab
     */
    public static boolean turnInQuest(ServerPlayer player, String questId) {
        if (!(player.level() instanceof ServerLevel level)) return false;

        QuestManager manager = QuestManager.getManager(level);
        return manager.completeQuest(player, questId);
    }
}
