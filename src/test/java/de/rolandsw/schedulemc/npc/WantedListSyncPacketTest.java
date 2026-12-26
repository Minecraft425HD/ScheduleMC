package de.rolandsw.schedulemc.npc;

import de.rolandsw.schedulemc.npc.network.WantedListSyncPacket;
import de.rolandsw.schedulemc.npc.network.WantedListSyncPacket.WantedListClientCache;
import de.rolandsw.schedulemc.npc.network.WantedListSyncPacket.WantedPlayerInfo;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Round-trip test of the wanted list packet and its client cache. */
class WantedListSyncPacketTest {

    @Test
    void encodeDecodeRoundTrip() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        Map<UUID, WantedPlayerInfo> in = Map.of(
                a, new WantedPlayerInfo("Alice", 4, 8000.0),
                b, new WantedPlayerInfo("Bob", 1, 0.0));

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        new WantedListSyncPacket(in).encode(buf);
        WantedListSyncPacket out = WantedListSyncPacket.decode(buf);

        assertThat(out.getWantedPlayers()).isEqualTo(in);

        WantedListClientCache.updateCache(out.getWantedPlayers());
        assertThat(WantedListClientCache.getWantedCount()).isEqualTo(2);
        assertThat(WantedListClientCache.getCache().get(a).playerName()).isEqualTo("Alice");
        WantedListClientCache.updateCache(Map.of());
        assertThat(buf.readableBytes()).isZero();
    }

    @Test
    void recordEqualityDrivesChangeDetection() {
        assertThat(new WantedPlayerInfo("A", 3, 100.0)).isEqualTo(new WantedPlayerInfo("A", 3, 100.0));
        assertThat(new WantedPlayerInfo("A", 3, 100.0)).isNotEqualTo(new WantedPlayerInfo("A", 4, 100.0));
    }
}
