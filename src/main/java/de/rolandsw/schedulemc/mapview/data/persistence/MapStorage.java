package de.rolandsw.schedulemc.mapview.data.persistence;

import de.rolandsw.schedulemc.mapview.MapViewConstants;
import de.rolandsw.schedulemc.mapview.util.TextUtils;
import net.minecraft.world.level.storage.LevelResource;

import java.io.File;

/**
 * Resolves where map data is stored. Never global:
 * - Singleplayer: inside the save folder ({@code saves/<world>/schedulemc_map}).
 * - Multiplayer: per server on this client ({@code <gameDir>/schedulemc_map/servers/<address>}).
 */
public final class MapStorage {
    private MapStorage() {}

    public static File resolveRoot(String worldName) {
        File dir = MapViewConstants.getIntegratedServer()
                .map(server -> new File(server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toFile(), "schedulemc_map"))
                .orElseGet(() -> new File(MapViewConstants.getMinecraft().gameDirectory,
                        "schedulemc_map/servers/" + TextUtils.scrubNameFile(worldName)));
        return dir;
    }
}
