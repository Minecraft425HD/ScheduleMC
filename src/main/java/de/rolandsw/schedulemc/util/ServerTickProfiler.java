package de.rolandsw.schedulemc.util;

import de.rolandsw.schedulemc.ScheduleMC;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Feeds the duration of every server tick into the {@link PerformanceMonitor} ("server_tick").
 * Shown by {@code /perf}. Costs two {@code nanoTime()} calls per tick.
 */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerTickProfiler {

    public static final String OPERATION = "server_tick";

    private static long tickStart;

    private ServerTickProfiler() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (!PerformanceMonitor.isEnabled()) {
            return;
        }
        if (event.phase == TickEvent.Phase.START) {
            tickStart = System.nanoTime();
        } else if (tickStart != 0L) {
            PerformanceMonitor.recordOperation(OPERATION, System.nanoTime() - tickStart);
            tickStart = 0L;
        }
    }
}
