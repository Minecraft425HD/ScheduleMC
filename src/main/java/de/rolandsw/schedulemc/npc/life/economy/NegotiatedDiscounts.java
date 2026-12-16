package de.rolandsw.schedulemc.npc.life.economy;

import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import de.rolandsw.schedulemc.util.WorldPaths;
import net.minecraft.server.MinecraftServer;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Zeitlich begrenzte Rabatte, die ein Spieler bei einem bestimmten NPC ausgehandelt hat
 * (Dialog-Verhandlung / {@code giveTempDiscount}). Wird beim Kauf in
 * {@code PurchaseItemPacket} angewendet und erst nach erfolgreicher Zahlung verbraucht.
 * Der Zustand wird im Weltordner gespeichert und überlebt Neustarts (Ablauf in Echtzeit).
 */
public final class NegotiatedDiscounts extends AbstractPersistenceManager<NegotiatedDiscounts.DiscountData> {

    /** Rabatt-Obergrenze (identisch zu NegotiationSystem.MAX_DISCOUNT). */
    public static final float MAX_DISCOUNT = NegotiationSystem.MAX_DISCOUNT;
    /** Standard-Gültigkeit in Minuten. */
    public static final int DEFAULT_MINUTES = 10;

    /** Persistierter Eintrag. */
    public static class Entry {
        public float discount;
        public long expiresAtMs;

        public Entry() {}

        Entry(float discount, long expiresAtMs) {
            this.discount = discount;
            this.expiresAtMs = expiresAtMs;
        }
    }

    public static class DiscountData {
        public Map<String, Entry> discounts = new HashMap<>();
    }

    private static volatile NegotiatedDiscounts instance;

    private final Map<String, Entry> discounts = new ConcurrentHashMap<>();

    private NegotiatedDiscounts() {
        super(() -> WorldPaths.file("npc_life_discounts.json"), GsonHelper.get());
    }

    public static NegotiatedDiscounts getInstance() {
        NegotiatedDiscounts result = instance;
        if (result == null) {
            synchronized (NegotiatedDiscounts.class) {
                result = instance;
                if (result == null) {
                    instance = result = new NegotiatedDiscounts();
                }
            }
        }
        return result;
    }

    /** Loads the persisted discounts of the current world. */
    public static NegotiatedDiscounts initialize(MinecraftServer server) {
        NegotiatedDiscounts manager = getInstance();
        manager.load();
        return manager;
    }

    /** Drops the singleton so the next world starts with its own data. */
    public static synchronized void resetInstance() {
        instance = null;
    }

    /** Kept for the world lifecycle: forgets everything of the previous world. */
    public static void resetForNewWorld() {
        resetInstance();
    }

    private static String key(UUID npc, UUID player) {
        return npc + ":" + player;
    }

    public static void set(UUID npc, UUID player, float discount, int minutes) {
        getInstance().put(npc, player, discount, minutes, System.currentTimeMillis());
    }

    void put(UUID npc, UUID player, float discount, int minutes, long nowMs) {
        float d = Math.max(0f, Math.min(MAX_DISCOUNT, discount));
        if (d <= 0f) {
            discounts.remove(key(npc, player));
        } else {
            discounts.put(key(npc, player), new Entry(d, nowMs + Math.max(1, minutes) * 60_000L));
        }
        markDirty();
    }

    /** Aktiver Rabatt (0..MAX_DISCOUNT) ohne ihn zu verbrauchen. */
    public static float peek(UUID npc, UUID player) {
        return getInstance().peekAt(npc, player, System.currentTimeMillis());
    }

    float peekAt(UUID npc, UUID player, long nowMs) {
        String k = key(npc, player);
        Entry e = discounts.get(k);
        if (e == null) return 0f;
        if (e.expiresAtMs < nowMs) {
            discounts.remove(k);
            markDirty();
            return 0f;
        }
        return e.discount;
    }

    /** Verbraucht den Rabatt (nach erfolgreichem Kauf). */
    public static void consume(UUID npc, UUID player) {
        NegotiatedDiscounts m = getInstance();
        if (m.discounts.remove(key(npc, player)) != null) {
            m.markDirty();
        }
    }

    // ── Persistence ──

    @Override
    protected Type getDataType() {
        return new TypeToken<DiscountData>() {}.getType();
    }

    @Override
    protected void onDataLoaded(DiscountData data) {
        discounts.clear();
        if (data == null || data.discounts == null) return;
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Entry> e : data.discounts.entrySet()) {
            Entry v = e.getValue();
            if (v != null && v.discount > 0f && v.expiresAtMs > now) {
                discounts.put(e.getKey(), new Entry(Math.min(MAX_DISCOUNT, v.discount), v.expiresAtMs));
            }
        }
    }

    @Override
    protected DiscountData getCurrentData() {
        DiscountData data = new DiscountData();
        long now = System.currentTimeMillis();
        discounts.forEach((k, v) -> {
            if (v.expiresAtMs > now) data.discounts.put(k, v);
        });
        return data;
    }

    @Override
    protected String getComponentName() {
        return "NegotiatedDiscounts";
    }

    @Override
    protected String getHealthDetails() {
        return discounts.size() + " active discounts";
    }

    @Override
    protected void onCriticalLoadFailure() {
        discounts.clear();
    }
}
