package de.rolandsw.schedulemc.npc.life.economy;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Zeitlich begrenzte Rabatte, die ein Spieler bei einem bestimmten NPC ausgehandelt hat
 * (Dialog-Verhandlung / {@code giveTempDiscount}). Wird beim Kauf in
 * {@code PurchaseItemPacket} angewendet und erst nach erfolgreicher Zahlung verbraucht.
 */
public final class NegotiatedDiscounts {

    /** Rabatt-Obergrenze (identisch zu NegotiationSystem.MAX_DISCOUNT). */
    public static final float MAX_DISCOUNT = NegotiationSystem.MAX_DISCOUNT;
    /** Standard-Gültigkeit in Minuten. */
    public static final int DEFAULT_MINUTES = 10;

    private record Entry(float discount, long expiresAtMs) {}
    private record Key(UUID npc, UUID player) {}

    private static final Map<Key, Entry> DISCOUNTS = new ConcurrentHashMap<>();

    private NegotiatedDiscounts() {}

    public static void set(UUID npc, UUID player, float discount, int minutes) {
        set(npc, player, discount, minutes, System.currentTimeMillis());
    }

    static void set(UUID npc, UUID player, float discount, int minutes, long nowMs) {
        float d = Math.max(0f, Math.min(MAX_DISCOUNT, discount));
        if (d <= 0f) {
            DISCOUNTS.remove(new Key(npc, player));
            return;
        }
        DISCOUNTS.put(new Key(npc, player), new Entry(d, nowMs + Math.max(1, minutes) * 60_000L));
    }

    /** Aktiver Rabatt (0..MAX_DISCOUNT) ohne ihn zu verbrauchen. */
    public static float peek(UUID npc, UUID player) {
        return peek(npc, player, System.currentTimeMillis());
    }

    static float peek(UUID npc, UUID player, long nowMs) {
        Key key = new Key(npc, player);
        Entry e = DISCOUNTS.get(key);
        if (e == null) return 0f;
        if (e.expiresAtMs() < nowMs) {
            DISCOUNTS.remove(key);
            return 0f;
        }
        return e.discount();
    }

    /** Verbraucht den Rabatt (nach erfolgreichem Kauf). */
    public static void consume(UUID npc, UUID player) {
        DISCOUNTS.remove(new Key(npc, player));
    }

    public static void resetForNewWorld() {
        DISCOUNTS.clear();
    }
}
