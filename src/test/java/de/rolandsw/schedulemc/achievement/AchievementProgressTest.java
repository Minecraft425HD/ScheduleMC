package de.rolandsw.schedulemc.achievement;

import de.rolandsw.schedulemc.test.MinecraftTestBootstrap;
import de.rolandsw.schedulemc.util.WorldPaths;
import net.minecraft.server.MinecraftServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class AchievementProgressTest {

    @TempDir
    static Path world;

    @BeforeAll
    static void open() {
        MinecraftTestBootstrap.init();
        WorldPaths.initForRoot(world);
        AchievementManager.resetInstance();
        AchievementManager.initialize(mock(MinecraftServer.class));
    }

    @AfterAll
    static void close() {
        AchievementManager.resetInstance();
        WorldPaths.clear();
    }

    @Test
    void anAchievementUnlocksOnlyOnce() {
        AchievementManager manager = AchievementManager.getInstance();
        String id = manager.getAllAchievements().iterator().next().getId();
        UUID player = UUID.randomUUID();
        assertTrue(manager.unlockAchievement(player, id));
        assertFalse(manager.unlockAchievement(player, id));
        assertFalse(manager.unlockAchievement(player, "NOT_AN_ACHIEVEMENT"));
    }
}
