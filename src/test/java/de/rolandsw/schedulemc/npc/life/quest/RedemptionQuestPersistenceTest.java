package de.rolandsw.schedulemc.npc.life.quest;

import de.rolandsw.schedulemc.npc.life.quest.RedemptionQuestManager.RedemptionQuest;
import de.rolandsw.schedulemc.npc.life.quest.RedemptionQuestManager.RedemptionQuestType;
import de.rolandsw.schedulemc.npc.life.social.Faction;
import de.rolandsw.schedulemc.util.WorldPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RedemptionQuestPersistenceTest {

    @Test
    void activeQuestSurvivesSaveAndLoad(@TempDir Path dir) {
        WorldPaths.initForRoot(dir);
        try {
            UUID player = UUID.randomUUID();
            UUID npc = UUID.randomUUID();
            RedemptionQuestManager.resetInstance();
            RedemptionQuestManager manager = RedemptionQuestManager.getInstance();
            RedemptionQuest quest = new RedemptionQuest(player, Faction.LAW, RedemptionQuestType.COMMUNITY_SERVICE);
            quest.markServed(npc);
            quest.incrementProgress();
            manager.putQuestForTest(quest);
            manager.save();

            RedemptionQuestManager.resetInstance();
            RedemptionQuestManager reloaded = RedemptionQuestManager.getInstance();
            reloaded.load();

            RedemptionQuest restored = reloaded.getActiveQuest(player);
            assertNotNull(restored);
            assertEquals(Faction.LAW, restored.getTargetFaction());
            assertEquals(RedemptionQuestType.COMMUNITY_SERVICE, restored.getType());
            assertEquals(1, restored.getProgress());
            assertFalse(restored.markServed(npc), "already served NPC must stay served");
            assertEquals(quest.getStartTimeMs(), restored.getStartTimeMs());
        } finally {
            RedemptionQuestManager.resetInstance();
            WorldPaths.clear();
        }
    }
}
