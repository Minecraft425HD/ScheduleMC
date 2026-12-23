package de.rolandsw.schedulemc.npc.network;

import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.events.PoliceCombat;
import de.rolandsw.schedulemc.npc.events.PoliceSurrender;
import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Taste "Haende hoch": der Spieler ergibt sich der Polizei (nur mit Fahndungsstufe und nicht im Gefaengnis). */
public class SurrenderPacket {

    public SurrenderPacket() {
    }

    public void encode(FriendlyByteBuf buf) {
        // keine Nutzdaten
    }

    public static SurrenderPacket decode(FriendlyByteBuf buf) {
        return new SurrenderPacket();
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, player -> {
            long now = player.level().getGameTime();
            if (CrimeManager.getWantedLevel(player.getUUID()) <= 0
                    || player.getPersistentData().getLong("JailReleaseTime") > 0
                    || de.rolandsw.schedulemc.npc.crime.prison.PrisonManager.getInstance().isPrisoner(player.getUUID())) {
                player.sendSystemMessage(Component.translatable("event.police.surrender_not_wanted"));
                return;
            }
            if (PoliceSurrender.isSurrendered(player.getUUID(), now)) return;
            PoliceSurrender.surrender(player.getUUID(), now);
            // Surrendering ends a running warning, otherwise it would end as "complied, fine only" before the arrest
            de.rolandsw.schedulemc.npc.events.PoliceWarningSystem.clearWarning(player.getUUID());
            PoliceCombat.clearResisting(player.getUUID());
            player.sendSystemMessage(Component.translatable("event.police.surrender"));
            de.rolandsw.schedulemc.npc.overhead.NPCOverhead.status(player, de.rolandsw.schedulemc.npc.overhead.OverheadStatus.SURRENDERING);
        });
    }
}
