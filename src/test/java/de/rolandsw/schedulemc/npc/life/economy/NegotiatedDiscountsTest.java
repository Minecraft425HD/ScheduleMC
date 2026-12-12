package de.rolandsw.schedulemc.npc.life.economy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NegotiatedDiscountsTest {

    private final UUID npc = UUID.randomUUID();
    private final UUID player = UUID.randomUUID();

    @AfterEach
    void cleanup() {
        NegotiatedDiscounts.resetForNewWorld();
    }

    @Test
    void discountIsCappedAndExpires() {
        NegotiatedDiscounts.getInstance().put(npc, player, 0.9f, 10, 1_000L);
        assertEquals(NegotiatedDiscounts.MAX_DISCOUNT, NegotiatedDiscounts.getInstance().peekAt(npc, player, 2_000L));
        assertEquals(0f, NegotiatedDiscounts.getInstance().peekAt(npc, player, 1_000L + 10 * 60_000L + 1));
        assertEquals(0f, NegotiatedDiscounts.getInstance().peekAt(npc, player, 2_000L), "expired entry is removed");
    }

    @Test
    void consumeAndIsolation() {
        NegotiatedDiscounts.getInstance().put(npc, player, 0.1f, 5, 0L);
        assertEquals(0f, NegotiatedDiscounts.getInstance().peekAt(npc, UUID.randomUUID(), 1L));
        assertEquals(0f, NegotiatedDiscounts.getInstance().peekAt(UUID.randomUUID(), player, 1L));
        assertEquals(0.1f, NegotiatedDiscounts.getInstance().peekAt(npc, player, 1L));
        NegotiatedDiscounts.consume(npc, player);
        assertEquals(0f, NegotiatedDiscounts.getInstance().peekAt(npc, player, 1L));
    }

    @Test
    void survivesSaveAndLoad(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) {
        de.rolandsw.schedulemc.util.WorldPaths.initForRoot(dir);
        try {
            NegotiatedDiscounts.set(npc, player, 0.2f, 10);
            NegotiatedDiscounts.getInstance().save();

            NegotiatedDiscounts.resetInstance();
            NegotiatedDiscounts.getInstance().load();

            assertEquals(0.2f, NegotiatedDiscounts.peek(npc, player));
        } finally {
            de.rolandsw.schedulemc.util.WorldPaths.clear();
        }
    }
}
