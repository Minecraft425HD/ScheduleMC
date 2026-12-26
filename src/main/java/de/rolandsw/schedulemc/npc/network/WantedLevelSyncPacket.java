package de.rolandsw.schedulemc.npc.network;

import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Synchronisiert Wanted-Level, Suchstatus und Suchkreis vom Server zum Client.
 */
public class WantedLevelSyncPacket {
    private final int wantedLevel;
    private final long escapeTimeRemaining; // in Ticks bis die Mindestzeit außer Sicht erreicht ist
    private final boolean searching;
    private final int searchX;
    private final int searchZ;
    private final int searchRadius;
    private final int eligibleTotalTicks; // Mindestzeit außer Sicht dieser Stufe (für den HUD-Balken)
    private final int surrenderTicks;     // verbleibende Kapitulationszeit (0 = keine)

    public WantedLevelSyncPacket(int wantedLevel, long escapeTimeRemaining,
                                 boolean searching, int searchX, int searchZ, int searchRadius,
                                 int eligibleTotalTicks, int surrenderTicks) {
        this.wantedLevel = wantedLevel;
        this.escapeTimeRemaining = escapeTimeRemaining;
        this.searching = searching;
        this.searchX = searchX;
        this.searchZ = searchZ;
        this.searchRadius = searchRadius;
        this.eligibleTotalTicks = eligibleTotalTicks;
        this.surrenderTicks = surrenderTicks;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(wantedLevel);
        buf.writeLong(escapeTimeRemaining);
        buf.writeBoolean(searching);
        buf.writeInt(searchX);
        buf.writeInt(searchZ);
        buf.writeInt(searchRadius);
        buf.writeInt(eligibleTotalTicks);
        buf.writeInt(surrenderTicks);
    }

    public static WantedLevelSyncPacket decode(FriendlyByteBuf buf) {
        return new WantedLevelSyncPacket(
            buf.readInt(),
            buf.readLong(),
            buf.readBoolean(),
            buf.readInt(),
            buf.readInt(),
            buf.readInt(),
            buf.readInt(),
            buf.readInt()
        );
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleClientPacket(ctx, () -> {
            CrimeManager.setClientWantedLevel(wantedLevel);
            CrimeManager.setClientEscapeTime(escapeTimeRemaining);
            CrimeManager.setClientSearch(searching, searchX, searchZ, searchRadius, eligibleTotalTicks);
            CrimeManager.setClientSurrender(surrenderTicks);
        });
    }
}
