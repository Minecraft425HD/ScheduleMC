package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.npc.crime.CrimeThrottle;
import de.rolandsw.schedulemc.npc.crime.prison.PrisonManager;
import de.rolandsw.schedulemc.npc.life.witness.CrimeReporter;
import de.rolandsw.schedulemc.npc.life.witness.CrimeType;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.region.PlotType;
import de.rolandsw.schedulemc.util.EventHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Hausfriedensbruch: Wer eine Sperrzone betritt (Gefaengnis-Plot oder nicht oeffentlicher Regierungs-Plot),
 * ohne Zugang zu haben, begeht TRESPASSING. Folge: sofort 5 Sterne (Schiessbefehl), ohne Zeugen.
 */
@Mod.EventBusSubscriber
public final class RestrictedZoneHandler {

    private static final CrimeThrottle THROTTLE = new CrimeThrottle();
    private static final long COOLDOWN_TICKS = 60 * 20L;
    private static final int CHECK_INTERVAL_TICKS = 20;

    private RestrictedZoneHandler() {
    }

    /** Sperrzone? (Gefaengnis immer, Regierungsgebaeude nur wenn nicht oeffentlich) */
    static boolean isRestricted(PlotRegion plot) {
        if (plot == null) return false;
        if (plot.getType() == PlotType.PRISON) return true;
        return plot.getType() == PlotType.GOVERNMENT && !plot.isPublic();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EventHelper.handlePlayerTickEnd(event, p -> {
            if (!(p instanceof ServerPlayer player)) return;
            if (player.tickCount % CHECK_INTERVAL_TICKS != 0) return;
            if (player.hasPermissions(2)) return;

            PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());
            if (!isRestricted(plot) || plot.hasAccess(player.getUUID())) return;
            if (PrisonManager.getInstance().isPrisoner(player.getUUID())) return;
            // Frisch Entlassene duerfen das Gelaende erst verlassen
            if (player.level().getGameTime() - player.getPersistentData().getLong(PrisonManager.RELEASED_AT)
                    < PrisonManager.LEAVE_GRACE_TICKS) return;
            if (!THROTTLE.tryAcquire("trespass:" + player.getUUID(), player.level().getGameTime(), COOLDOWN_TICKS)) return;

            // Sperrzone: sofort 5 Sterne, ohne Zeugen (Kameras, Wachen, Alarm)
            CrimeReporter.commitKnown(player, CrimeType.TRESPASSING, player.blockPosition(), null, 5);
        });
    }
}
