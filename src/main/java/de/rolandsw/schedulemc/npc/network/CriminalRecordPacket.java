package de.rolandsw.schedulemc.npc.network;

import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Eigene Akte fuer die Smartphone-App: offene Taten plus Strafvorschau bei Festnahme. */
public class CriminalRecordPacket {

    public static final int MAX_ENTRIES = 50;

    public record Entry(String typeName, long timestamp, double fine, int prisonDays) {
    }

    private static volatile CriminalRecordPacket latest = new CriminalRecordPacket(List.of(), false, 0, 0, 0);

    private final List<Entry> entries;
    private final boolean hasPreview;
    private final double fine;
    private final int jailSeconds;
    private final double bail;

    public CriminalRecordPacket(List<Entry> entries, boolean hasPreview, double fine, int jailSeconds, double bail) {
        this.entries = entries;
        this.hasPreview = hasPreview;
        this.fine = fine;
        this.jailSeconds = jailSeconds;
        this.bail = bail;
    }

    public static CriminalRecordPacket latest() {
        return latest;
    }

    public List<Entry> entries() {
        return entries;
    }

    public boolean hasPreview() {
        return hasPreview;
    }

    public double fine() {
        return fine;
    }

    public int jailSeconds() {
        return jailSeconds;
    }

    public double bail() {
        return bail;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entries.size());
        for (Entry e : entries) {
            buf.writeUtf(e.typeName(), 64);
            buf.writeLong(e.timestamp());
            buf.writeDouble(e.fine());
            buf.writeVarInt(e.prisonDays());
        }
        buf.writeBoolean(hasPreview);
        buf.writeDouble(fine);
        buf.writeVarInt(jailSeconds);
        buf.writeDouble(bail);
    }

    public static CriminalRecordPacket decode(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), MAX_ENTRIES);
        List<Entry> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new Entry(buf.readUtf(64), buf.readLong(), buf.readDouble(), buf.readVarInt()));
        }
        return new CriminalRecordPacket(list, buf.readBoolean(), buf.readDouble(), buf.readVarInt(), buf.readDouble());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleClientPacket(ctx, () -> latest = this);
    }
}
