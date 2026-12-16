package de.rolandsw.schedulemc.npc.network;

import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.crime.CrimeRecord;
import de.rolandsw.schedulemc.npc.events.PoliceSentencing;
import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/** Client bittet um die eigene Akte (offene Taten und Strafvorschau); Antwort: {@link CriminalRecordPacket}. */
public class RequestCriminalRecordPacket {

    public void encode(FriendlyByteBuf buf) {
        // keine Nutzdaten
    }

    public static RequestCriminalRecordPacket decode(FriendlyByteBuf buf) {
        return new RequestCriminalRecordPacket();
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, player -> {
            List<CrimeRecord> open = CrimeManager.getCrimeHistory(player.getUUID()).stream()
                .filter(r -> !r.isServed())
                .sorted(Comparator.comparingLong(CrimeRecord::getTimestamp).reversed())
                .limit(CriminalRecordPacket.MAX_ENTRIES)
                .toList();
            int stars = CrimeManager.getWantedLevel(player.getUUID());
            var sentence = (stars > 0 || !open.isEmpty())
                ? PoliceSentencing.compute(player.getUUID(), Math.max(1, stars)) : null;
            List<CriminalRecordPacket.Entry> entries = open.stream()
                .map(r -> new CriminalRecordPacket.Entry(r.getType().name(), r.getTimestamp(), r.getFineAmount(), r.getPrisonDays()))
                .toList();
            NPCNetworkHandler.sendToPlayer(new CriminalRecordPacket(entries,
                sentence != null, sentence == null ? 0 : sentence.fine(),
                sentence == null ? 0 : sentence.jailSeconds(), sentence == null ? 0 : sentence.bail()), player);
        });
    }
}
