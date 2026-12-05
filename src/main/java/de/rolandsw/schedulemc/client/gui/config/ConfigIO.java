package de.rolandsw.schedulemc.client.gui.config;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.io.WritingMode;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.achievement.network.AchievementNetworkHandler;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.config.network.SaveConfigValuesPacket;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Single access point of the config screens to the (per-world) server config.
 *
 * <ul>
 *   <li><b>Inside a world</b> (singleplayer or multiplayer): values are read from the loaded server config; changes
 *       are sent to the server, which checks the permission, validates and saves them in the world's
 *       {@code serverconfig} folder.</li>
 *   <li><b>In the main menu</b> (no world): the screens edit the <i>template for new worlds</i>,
 *       {@code defaultconfigs/schedulemc-server.toml}, which Forge copies into every newly created world.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ConfigIO {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** File name of the server config (also the name of the template in {@code defaultconfigs}). */
    public static final String SERVER_CONFIG_FILE = "schedulemc-server.toml";

    /** Ticks without further changes before pending edits are sent to the server (0.5 s). */
    private static final int SEND_DELAY_TICKS = 10;

    /** Values changed in this session, shown immediately (a remote client only receives server values at login). */
    private static final Map<String, Object> displayOverrides = new LinkedHashMap<>();
    /** Changes not yet sent to the server. */
    private static final Map<String, Object> pending = new LinkedHashMap<>();
    private static int ticksSinceChange = 0;
    private static boolean wasInWorld = false;

    private static CommentedFileConfig template;

    private ConfigIO() {
    }

    /** True while connected to a world (integrated or remote server). */
    public static boolean isInWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.getConnection() != null;
    }

    /** True if the screens currently edit the template for new worlds instead of a running world. */
    public static boolean isTemplateMode() {
        return !isInWorld();
    }

    public static Path templatePath() {
        return FMLPaths.GAMEDIR.get().resolve("defaultconfigs").resolve(SERVER_CONFIG_FILE);
    }

    private static String key(ForgeConfigSpec.ConfigValue<?> value) {
        return String.join(".", value.getPath());
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(ForgeConfigSpec.ConfigValue<T> value) {
        if (isInWorld()) {
            Object override = displayOverrides.get(key(value));
            return override != null ? (T) override : value.get();
        }
        Object raw = template().get(value.getPath());
        return raw != null ? (T) raw : value.getDefault();
    }

    public static <T> void set(ForgeConfigSpec.ConfigValue<T> value, T newValue) {
        if (isInWorld()) {
            if (!SaveConfigValuesPacket.supports(newValue)) {
                LOGGER.warn("Config value {} has an unsupported type and was not sent", key(value));
                return;
            }
            displayOverrides.put(key(value), newValue);
            pending.put(key(value), newValue);
            ticksSinceChange = 0;
        } else {
            template().set(value.getPath(), newValue);
        }
    }

    /** Persists template edits; world edits are sent automatically shortly after the last change. */
    public static void flush() {
        if (isTemplateMode() && template != null) {
            template.save();
        }
    }

    /** Loads (or creates) the template file; missing keys are filled with defaults and comments. */
    private static synchronized CommentedFileConfig template() {
        if (template == null) {
            Path path = templatePath();
            try {
                Files.createDirectories(path.getParent());
            } catch (java.io.IOException e) {
                LOGGER.error("Cannot create defaultconfigs folder", e);
            }
            CommentedFileConfig config = CommentedFileConfig.builder(path)
                    .sync()
                    .preserveInsertionOrder()
                    .writingMode(WritingMode.REPLACE)
                    .build();
            config.load();
            ModConfigHandler.SPEC.correct(config);
            config.save();
            template = config;
        }
        return template;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        boolean inWorld = isInWorld();
        if (wasInWorld && !inWorld) {
            // left the world: forget everything that belonged to it
            displayOverrides.clear();
            pending.clear();
        }
        if (inWorld && !wasInWorld && template != null) {
            template.close();
            template = null;
        }
        wasInWorld = inWorld;

        if (inWorld && !pending.isEmpty() && ++ticksSinceChange >= SEND_DELAY_TICKS) {
            AchievementNetworkHandler.sendToServer(new SaveConfigValuesPacket(new LinkedHashMap<>(pending)));
            pending.clear();
        }
    }
}
