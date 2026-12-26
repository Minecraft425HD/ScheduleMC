package de.rolandsw.schedulemc.npc.life.quest;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Objectives must only be completed by their own trigger (no accidental shortcuts). */
class QuestObjectiveTriggerTest {

    @Test
    void escortIsNotCompletedByVisitingTheDestination() {
        BlockPos dest = new BlockPos(100, 64, 100);
        QuestObjective escort = QuestObjective.escortNPC("e", UUID.randomUUID(), dest, "escort");
        assertFalse(escort.checkLocationProgress(dest));
        assertFalse(escort.isCompleted());
    }

    @Test
    void visitLocationStillWorks() {
        BlockPos dest = new BlockPos(10, 64, 10);
        QuestObjective visit = QuestObjective.visitLocation("v", dest, 5, "visit");
        assertFalse(visit.checkLocationProgress(new BlockPos(100, 64, 100)));
        assertTrue(visit.checkLocationProgress(new BlockPos(12, 64, 10)));
        assertTrue(visit.isCompleted());
    }

    @Test
    void negotiationNeedsARealDealNotJustTalking() {
        UUID npc = UUID.randomUUID();
        QuestObjective deal = QuestObjective.negotiateDeal("n", npc, "deal");
        assertFalse(deal.checkNPCInteraction(npc));
        assertFalse(deal.isCompleted());
        deal.addProgress(1); // what reportSuccessfulNegotiation does
        assertTrue(deal.isCompleted());
    }

    @Test
    void talkingStillCompletesTalkObjectives() {
        UUID npc = UUID.randomUUID();
        QuestObjective talk = QuestObjective.talkToNPC("t", npc, "talk");
        assertFalse(talk.checkNPCInteraction(UUID.randomUUID()));
        assertTrue(talk.checkNPCInteraction(npc));
        assertTrue(talk.isCompleted());
    }

    @Test
    void informationObjectiveIsKeyedAndCompletesOnReport() {
        QuestObjective info = QuestObjective.findInformation("i", QuestEventHandler.INFO_RUMORS, "ask around");
        assertEquals(QuestEventHandler.INFO_RUMORS, info.getTargetEntityType());
        assertFalse(info.isCompleted());
        info.addProgress(1);
        assertTrue(info.isCompleted());
    }
}
