package de.rolandsw.schedulemc.npc.goals;

import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.quest.Quest;
import de.rolandsw.schedulemc.npc.life.quest.QuestEventHandler;
import de.rolandsw.schedulemc.npc.life.quest.QuestObjective;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;
import java.util.Map;

/**
 * Goal: Der NPC begleitet einen Spieler, der eine Eskort-Quest fuer ihn aktiv hat.
 * Erreicht der NPC das Ziel, wird die Ankunft an das Quest-System gemeldet.
 * Ohne aktive Eskort-Quest ist das Goal nie aktiv.
 */
public class QuestEscortGoal extends Goal {

    private static final int CHECK_INTERVAL = 20;
    private static final double FOLLOW_DISTANCE_SQR = 4.0 * 4.0;
    private static final double GIVE_UP_DISTANCE_SQR = 40.0 * 40.0;

    private final CustomNPCEntity npc;
    private ServerPlayer escortedPlayer;
    private QuestObjective objective;
    private int tickCounter = 0;

    public QuestEscortGoal(CustomNPCEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        // Nur sporadisch pruefen, die Suche geht ueber alle Spieler des Levels
        if (npc.tickCount % CHECK_INTERVAL != 0) return false;
        if (!(npc.level() instanceof ServerLevel level)) return false;
        if (npc.getNpcData() == null) return false;

        for (Map.Entry<ServerPlayer, QuestObjective> e : QuestEventHandler.getActiveEscorts(level, npc).entrySet()) {
            if (e.getKey().distanceToSqr(npc) <= GIVE_UP_DISTANCE_SQR) {
                escortedPlayer = e.getKey();
                objective = e.getValue();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return escortedPlayer != null && escortedPlayer.isAlive() && !escortedPlayer.hasDisconnected()
            && objective != null && !objective.isCompleted()
            && escortedPlayer.level() == npc.level()
            && escortedPlayer.distanceToSqr(npc) <= GIVE_UP_DISTANCE_SQR;
    }

    @Override
    public void tick() {
        if (escortedPlayer == null) return;
        npc.getLookControl().setLookAt(escortedPlayer, 30.0F, 30.0F);

        if (npc.distanceToSqr(escortedPlayer) > FOLLOW_DISTANCE_SQR && !npc.getNavigation().isInProgress()) {
            npc.getNavigation().moveTo(escortedPlayer, 1.0D);
        } else if (npc.distanceToSqr(escortedPlayer) <= 2.0 * 2.0) {
            npc.getNavigation().stop();
        }

        tickCounter++;
        if (tickCounter % CHECK_INTERVAL == 0 && objective.getTargetLocation() != null) {
            BlockPos here = npc.blockPosition();
            QuestEventHandler.reportEscortArrival(escortedPlayer, npc, here);
            if (objective.isCompleted()) {
                escortedPlayer.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c(
                    "§aYou reached the destination - %s is safe.", npc.getNpcName()));
                finishQuestStatus();
            }
        }
    }

    private void finishQuestStatus() {
        if (!(npc.level() instanceof ServerLevel level)) return;
        long day = level.getDayTime() / 24000;
        for (Quest q : de.rolandsw.schedulemc.npc.life.quest.QuestManager.getManager(level)
                .getProgress(escortedPlayer).getActiveQuests().values()) {
            q.updateStatus(day);
            if (q.isReadyToComplete()) {
                escortedPlayer.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c(
                    "§6Quest objectives done: §e%s §6- report back to the quest giver.", de.rolandsw.schedulemc.util.Tx.p(escortedPlayer.getUUID(), q.getTitle())));
            }
        }
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
        escortedPlayer = null;
        objective = null;
    }
}
