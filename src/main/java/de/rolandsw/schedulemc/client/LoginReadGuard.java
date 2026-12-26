package de.rolandsw.schedulemc.client;

import de.rolandsw.schedulemc.ScheduleMC;
import io.netty.channel.Channel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.network.Connection;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;

/**
 * Faengt die "Zeitueberschreitung" beim Verbinden ab.
 * <p>
 * Beim Wechsel des Protokolls schaltet Minecraft 1.20.1 das Lesen kurz ab und wieder an, aus zwei
 * verschiedenen Threads. Netty kann das Abschalten erst nach dem Wiedereinschalten ausfuehren: dann
 * wartet der Client auf nichts mehr, die Daten des Servers bleiben im Socket liegen und die Anmeldung
 * bricht nach 30 Sekunden ab. Ein erneutes {@code read()} stellt den Zustand wieder her; ist alles in
 * Ordnung, bewirkt es nichts.
 */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID, value = Dist.CLIENT)
public final class LoginReadGuard {

    private static final int INTERVAL_TICKS = 20;
    private static int ticks;

    private LoginReadGuard() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(Minecraft.getInstance().screen instanceof ConnectScreen screen)) {
            ticks = 0;
            return;
        }
        if (++ticks % INTERVAL_TICKS != 0) return;
        Connection connection = connectionOf(screen);
        Channel channel = connection == null ? null : connection.channel();
        if (channel == null) return;
        channel.eventLoop().execute(() -> {
            if (channel.isActive() && channel.config().isAutoRead()) {
                channel.read();
            }
        });
    }

    /** Ueber den Typ gesucht: der Feldname ist im fertigen Spiel ein anderer als in der Entwicklung. */
    private static Connection connectionOf(ConnectScreen screen) {
        for (Field field : ConnectScreen.class.getDeclaredFields()) {
            if (field.getType() != Connection.class) continue;
            try {
                field.setAccessible(true);
                return (Connection) field.get(screen);
            } catch (ReflectiveOperationException | SecurityException e) {
                ScheduleMC.LOGGER.debug("Connection of the connect screen is not accessible", e);
                return null;
            }
        }
        return null;
    }
}
