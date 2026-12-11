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
        NegotiatedDiscounts.set(npc, player, 0.9f, 10, 1_000L);
        assertEquals(NegotiatedDiscounts.MAX_DISCOUNT, NegotiatedDiscounts.peek(npc, player, 2_000L));
        assertEquals(0f, NegotiatedDiscounts.peek(npc, player, 1_000L + 10 * 60_000L + 1));
        assertEquals(0f, NegotiatedDiscounts.peek(npc, player, 2_000L), "expired entry is removed");
    }

    @Test
    void consumeAndIsolation() {
        NegotiatedDiscounts.set(npc, player, 0.1f, 5, 0L);
        assertEquals(0f, NegotiatedDiscounts.peek(npc, UUID.randomUUID(), 1L));
        assertEquals(0f, NegotiatedDiscounts.peek(UUID.randomUUID(), player, 1L));
        assertEquals(0.1f, NegotiatedDiscounts.peek(npc, player, 1L));
        NegotiatedDiscounts.consume(npc, player);
        assertEquals(0f, NegotiatedDiscounts.peek(npc, player, 1L));
    }
}
