package de.rolandsw.schedulemc.npc.overhead;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.util.EventHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Statusanzeigen aus Verhalten und Emotionen der NPCs, einmal je Sekunde fuer jeden Spieler in der Naehe
 * (Regeln: {@link NPCStatusRules}). Jeder Spieler bekommt seine eigene Anzeige, dadurch keine doppelten Sendungen.
 */
@Mod.EventBusSubscriber
public final class NPCStatusHandler {

    private static final int INTERVAL_TICKS = 20;

    private NPCStatusHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EventHelper.handlePlayerTickEnd(event, p -> {
            if (!(p instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
            if (player.tickCount % INTERVAL_TICKS != 0 || !ModConfigHandler.COMMON.OVERHEAD_ENABLED.get()) return;

            double r = ModConfigHandler.COMMON.OVERHEAD_MAX_DISTANCE.get();
            for (CustomNPCEntity npc : level.getEntitiesOfClass(CustomNPCEntity.class, new AABB(player.blockPosition()).inflate(r))) {
                if (npc.getNpcData() == null || npc.getPersistentData().getBoolean("IsKnockedOut")) continue;
                OverheadStatus status = null;
                var engine = npc.getBehaviorEngine();
                if (engine != null) status = NPCStatusRules.forBehavior(engine.getCurrentState());
                var life = npc.getLifeData();
                if (status == null && life != null) {
                    var emotions = life.getEmotions();
                    status = NPCStatusRules.forEmotion(emotions.getCurrentEmotion(), emotions.hasActiveEmotion(),
                        npc.distanceTo(player));
                }
                if (status != null) NPCOverhead.statusTo(player, npc, status);
            }
        });
    }
}
