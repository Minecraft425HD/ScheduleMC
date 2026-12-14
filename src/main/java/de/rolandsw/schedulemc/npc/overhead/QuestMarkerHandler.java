package de.rolandsw.schedulemc.npc.overhead;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.NPCLifeSystemIntegration;
import de.rolandsw.schedulemc.util.EventHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Quest-Marker: "!" ueber NPCs mit einem Auftrag fuer den Spieler, "?" wenn eine Quest abgegeben werden kann.
 * Nur der betroffene Spieler sieht sie. Alle 2 s fuer NPCs in Reichweite; die Anzeige lebt 2,5 s.
 */
@Mod.EventBusSubscriber
public final class QuestMarkerHandler {

    private static final int INTERVAL_TICKS = 40;

    private QuestMarkerHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EventHelper.handlePlayerTickEnd(event, p -> {
            if (!(p instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
            if (player.tickCount % INTERVAL_TICKS != 0 || !ModConfigHandler.COMMON.OVERHEAD_ENABLED.get()) return;

            var questManager = NPCLifeSystemIntegration.get(level).getQuestManager();
            var progress = questManager.getProgress(player);
            double r = ModConfigHandler.COMMON.OVERHEAD_MAX_DISTANCE.get();
            for (CustomNPCEntity npc : level.getEntitiesOfClass(CustomNPCEntity.class, new AABB(player.blockPosition()).inflate(r))) {
                if (npc.getNpcData() == null || npc.getPersistentData().getBoolean("IsKnockedOut")) continue;
                if (!QuestMarkerRules.hasQuestDialogue(npc.getNpcType())) continue;
                boolean ready = !progress.getQuestsReadyToCompleteAt(npc.getNpcData().getNpcUUID()).isEmpty();
                boolean offer = !ready && questManager.hasAvailableOffer(npc, player);
                OverheadStatus marker = QuestMarkerRules.marker(npc.getNpcType(), ready, offer);
                if (marker != null) NPCOverhead.statusTo(player, npc, marker);
            }
        });
    }
}
