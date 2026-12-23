package de.rolandsw.schedulemc.npc.life.quest;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class QuestPersistenceTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void savedProgressWithItemRewardLoadsAgain() {
        UUID player = UUID.randomUUID();
        Quest quest = new Quest("quest_1", "Title", "Description", QuestType.values()[0], UUID.randomUUID());
        quest.setReward(new QuestReward().addItem(Items.BREAD, 3));

        // QuestProgress offers no way to add a quest without a server player, so build it from NBT
        CompoundTag tag = new QuestProgress(player).save();
        ListTag active = new ListTag();
        active.add(quest.save());
        tag.put("activeQuests", active);

        QuestManager.QuestManagerData data = new QuestManager.QuestManagerData();
        data.questIdCounter = 7;
        data.playerProgress = new HashMap<>(Map.of(player, QuestProgress.load(tag)));
        data.npcQuestOffers = new HashMap<>(Map.of(player, List.of("quest_1")));

        String json = QuestManager.GSON.toJson(data);
        QuestManager.QuestManagerData loaded = QuestManager.GSON.fromJson(json, QuestManager.QuestManagerData.class);

        assertThat(loaded.questIdCounter).isEqualTo(7);
        assertThat(loaded.npcQuestOffers).isEqualTo(data.npcQuestOffers);
        assertThat(loaded.playerProgress.get(player).save()).isEqualTo(data.playerProgress.get(player).save());
    }
}
