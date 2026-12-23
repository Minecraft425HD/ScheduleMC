package de.rolandsw.schedulemc.npc.life.companion;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CompanionPersistenceTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void savedCompanionWithInventoryLoadsAgain() {
        UUID owner = UUID.randomUUID();
        CompanionData companion = new CompanionData(UUID.randomUUID(), CompanionType.values()[0], "Buddy");
        companion.setOwnerUUID(owner);
        companion.getInventory().set(0, new ItemStack(Items.BREAD, 3));
        CompanionManager.CompanionManagerData data = new CompanionManager.CompanionManagerData();
        data.allCompanions = new HashMap<>(Map.of(owner, companion));
        data.playerCompanions = new HashMap<>(Map.of(owner, List.of(owner)));

        String json = CompanionManager.GSON.toJson(data);
        CompanionManager.CompanionManagerData loaded =
            CompanionManager.GSON.fromJson(json, CompanionManager.CompanionManagerData.class);

        CompanionData result = loaded.allCompanions.get(owner);
        assertThat(result.getOwnerUUID()).isEqualTo(owner);
        assertThat(result.getInventory().get(0).getItem()).isEqualTo(Items.BREAD);
        assertThat(result.getInventory().get(0).getCount()).isEqualTo(3);
        assertThat(result.save()).isEqualTo(companion.save());
        assertThat(loaded.playerCompanions).isEqualTo(data.playerCompanions);
    }
}
