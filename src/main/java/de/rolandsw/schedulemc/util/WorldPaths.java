package de.rolandsw.schedulemc.util;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Central location of all world-bound ScheduleMC data.
 *
 * <p>Everything that belongs to a world (accounts, plots, gangs, NPC data ...) lives in
 * {@code <world>/schedulemc/}. Nothing world-bound may be written to the global {@code config/} folder,
 * otherwise a new world would inherit the data of the previous one.</p>
 *
 * <p>The directory is set when the server is about to start and cleared when it has stopped.
 * Access before that throws, there is deliberately no fallback to a global folder.</p>
 */
public final class WorldPaths {

    /** Name of the data folder inside the world folder. */
    public static final String DIR_NAME = "schedulemc";

    private static volatile Path dir;

    private WorldPaths() {
    }

    /** Sets the data directory for the world of the given server (creates it if necessary). */
    public static void init(MinecraftServer server) {
        initForRoot(server.getWorldPath(LevelResource.ROOT));
    }

    /** Sets the data directory below the given world root (also used by tests). */
    public static synchronized void initForRoot(Path worldRoot) {
        Path target = worldRoot.toAbsolutePath().normalize().resolve(DIR_NAME);
        try {
            Files.createDirectories(target);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create world data directory " + target, e);
        }
        dir = target;
    }

    /** Forgets the data directory (server stopped). */
    public static synchronized void clear() {
        dir = null;
    }

    public static boolean isInitialized() {
        return dir != null;
    }

    /** The data directory of the running world. */
    public static Path dir() {
        Path current = dir;
        if (current == null) {
            throw new IllegalStateException("World data directory is not available: no world is loaded");
        }
        return current;
    }

    /** Path of a data file inside the world data directory. */
    public static Path path(String fileName) {
        return dir().resolve(fileName);
    }

    /** File of a data file inside the world data directory. */
    public static File file(String fileName) {
        return path(fileName).toFile();
    }
}
