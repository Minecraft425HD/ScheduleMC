package de.rolandsw.schedulemc.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldPathsTest {

    @AfterEach
    void forget() {
        WorldPaths.clear();
    }

    @Test
    void filesLiveInTheFolderOfTheLoadedWorld(@TempDir Path world) {
        WorldPaths.initForRoot(world);
        assertTrue(Files.isDirectory(world.resolve(WorldPaths.DIR_NAME)));
        assertEquals(world.resolve(WorldPaths.DIR_NAME).resolve("a.json"), WorldPaths.path("a.json"));
    }

    @Test
    void withoutAWorldThereIsNoFolder(@TempDir Path world) {
        WorldPaths.initForRoot(world);
        WorldPaths.clear();
        assertFalse(WorldPaths.isInitialized());
        assertThrows(IllegalStateException.class, () -> WorldPaths.path("a.json"));
    }
}
