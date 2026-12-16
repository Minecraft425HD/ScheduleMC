package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.util.EventHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Festnahme-Randereignisse: Bewegungsmessung (Kapitulation endet bei Bewegung) und "Wasted" -
 * stirbt ein Gesuchter, sind die Sterne weg; fiel er durch Polizeischuesse, zieht die Polizei die Waffen ein.
 */
@Mod.EventBusSubscriber
public final class PoliceArrestEvents {

    private PoliceArrestEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EventHelper.handlePlayerTickEnd(event, p -> {
            if (!(p instanceof ServerPlayer player)) return;
            PoliceSurrender.trackMovement(player.getUUID(), player.getX(), player.getZ(),
                player.xxa != 0.0F || player.zza != 0.0F);
            long now = player.level().getGameTime();
            if (player.tickCount % 20 == 0 && PoliceSurrender.isSurrendered(player.getUUID(), now)) {
                de.rolandsw.schedulemc.npc.overhead.NPCOverhead.status(player, de.rolandsw.schedulemc.npc.overhead.OverheadStatus.SURRENDERING);
            }
            if (PoliceSurrender.isSurrendered(player.getUUID(), now)
                    && !ArrestRules.isStill(PoliceSurrender.speedOf(player.getUUID()), false)) {
                PoliceSurrender.cancel(player.getUUID());
                de.rolandsw.schedulemc.npc.overhead.NPCOverhead.clearStatus(player, de.rolandsw.schedulemc.npc.overhead.OverheadStatus.SURRENDERING);
                player.sendSystemMessage(Component.translatable("event.police.surrender_cancelled"));
            }
        });
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        EventHelper.handleEvent(() -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            var id = player.getUUID();
            int stars = CrimeManager.getWantedLevel(id);
            PoliceSurrender.cancel(id);
            PoliceCombat.clearResisting(id);
            if (stars <= 0) return;

            boolean byPolice = event.getSource().getEntity() instanceof CustomNPCEntity npc
                && npc.getNpcType() == NPCType.POLICE;
            CrimeManager.clearWantedLevel(id);
            CrimeManager.stopEscapeTimer(id);
            PoliceWarningSystem.clearWarning(id);
            PoliceBackupSystem.cleanup(id);
            PoliceOrders.clearTarget(id);
            player.sendSystemMessage(Component.translatable("event.police.wasted"));
            if (byPolice) {
                // Waffen zuerst einziehen, damit sie nicht als Todes-Drop auf dem Boden liegen
                if (PoliceConfiscation.confiscateWeapons(player) > 0) {
                    player.sendSystemMessage(Component.translatable("event.police.confiscated"));
                }
            }
        }, "PoliceArrestEvents.onPlayerDeath");
    }
}
