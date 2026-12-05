package de.rolandsw.schedulemc.client;

import de.rolandsw.schedulemc.achievement.network.AchievementNetworkHandler;
import de.rolandsw.schedulemc.config.network.ClientLanguagePacket;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Reports the client language to the server at login and whenever it changes. */
@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientLanguageSync {

    private static String lastSent = null;
    private static int ticks = 0;

    private ClientLanguageSync() {
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        lastSent = null;
        send();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++ticks < 100) {
            return;
        }
        ticks = 0;
        if (Minecraft.getInstance().getConnection() != null) {
            send();
        }
    }

    private static void send() {
        String code = Minecraft.getInstance().options.languageCode;
        if (code != null && !code.equals(lastSent) && Minecraft.getInstance().getConnection() != null) {
            lastSent = code;
            AchievementNetworkHandler.sendToServer(new ClientLanguagePacket(code));
        }
    }
}
