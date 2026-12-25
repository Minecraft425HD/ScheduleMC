package de.rolandsw.schedulemc.vehicle.selftest;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.vehicle.Main;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.Locale;

/** Nur für die Entwicklung: führt am Client aus, was der Server-Test per Chat verlangt ("[VT] ..."). */
@Mod.EventBusSubscriber(modid = Main.MODID, value = Dist.CLIENT)
public final class VehicleRemoteClient {
    private static final boolean ON = System.getProperty("schedulemc.selftest", "").equals("remote");
    private static final Logger LOG = LogUtils.getLogger();
    private static String server;
    private static int reconnectIn = -1;
    private static int releaseStarterIn = -1;

    private VehicleRemoteClient() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (!ON || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        mc.options.pauseOnLostFocus = false;
        if (releaseStarterIn >= 0 && releaseStarterIn-- == 0) set(Main.START_KEY, false);
        if (reconnectIn >= 0 && reconnectIn-- == 0 && server != null) {
            ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(server),
                    new ServerData("test", server, false), false);
        }
    }

    private static void set(KeyMapping mapping, boolean down) {
        KeyMapping.set(mapping.getKey(), down);
    }

    @SubscribeEvent
    public static void chat(ClientChatReceivedEvent event) {
        String text = event.getMessage().getString();
        if (!ON || !text.startsWith("[VT] ")) return;
        event.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        String[] p = text.substring(5).split(" ");
        try {
            run(mc, p);
        } catch (Exception e) {
            LOG.error("remote test command failed: {}", text, e);
        }
    }

    private static void run(Minecraft mc, String[] p) {
        var options = mc.options;
        switch (p[0]) {
            case "engine" -> {
                set(Main.START_KEY, true);
                releaseStarterIn = 70;
            }
            case "key" -> {
                KeyMapping mapping = switch (p[1]) {
                    case "up" -> options.keyUp;
                    case "down" -> options.keyDown;
                    case "left" -> options.keyLeft;
                    case "right" -> options.keyRight;
                    case "jump" -> options.keyJump;
                    case "sprint" -> options.keySprint;
                    case "shift" -> options.keyShift;
                    default -> null;
                };
                if (mapping != null) set(mapping, p[2].equals("1"));
            }
            case "release" -> {
                for (KeyMapping mapping : options.keyMappings) mapping.setDown(false);
            }
            case "interact" -> {
                if (mc.hitResult instanceof EntityHitResult hit) mc.gameMode.interact(mc.player, hit.getEntity(), InteractionHand.MAIN_HAND);
            }
            case "shot" -> Screenshot.grab(mc.gameDirectory, "server_" + mc.getUser().getName() + "_" + p[1] + ".png", mc.getMainRenderTarget(), t -> {});
            case "report" -> {
                String state = mc.player.getVehicle() instanceof VehicleEntity v
                        ? String.format(Locale.ROOT, "%.2f %.2f %.2f %.3f %d", v.getX(), v.getY(), v.getZ(), v.speed(), v.getPassengers().size())
                        : "none";
                mc.player.connection.sendChat("VTR " + p[1] + " " + state);
            }
            case "quit" -> mc.stop();
            case "reconnect" -> {
                server = mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "127.0.0.1:25566";
                mc.level.disconnect();
                mc.clearLevel();
                mc.setScreen(new TitleScreen());
                reconnectIn = 100;
            }
            default -> LOG.warn("unknown remote command {}", p[0]);
        }
    }
}
