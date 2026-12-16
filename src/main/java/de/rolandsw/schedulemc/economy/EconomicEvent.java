package de.rolandsw.schedulemc.economy;

import net.minecraft.world.item.Item;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wirtschafts-Event das Preise beeinflusst
 *
 * Beispiele:
 * - "Große Dürre": Nahrung 2.5x teurer
 * - "Eisenerz-Entdeckung": Eisen 0.6x günstiger
 * - "Händlerfestival": Alle Items 0.8x günstiger
 */
public class EconomicEvent {
    private final String name;
    private final Map<Item, Float> itemMultipliers = new ConcurrentHashMap<>();
    /** First game day on which the event is over (game days, so it pauses with the server and survives restarts). */
    private final long expiryDay;

    /**
     * @param name Event-Name
     * @param multipliers Item → Multiplikator Map
     * @param durationDays Dauer in Minecraft-Tagen
     * @param currentDay aktueller Minecraft-Tag (Weltzeit / 24000)
     */
    public EconomicEvent(String name, Map<Item, Float> multipliers, int durationDays, long currentDay) {
        this(name, multipliers, currentDay + Math.max(1, durationDays));
    }

    /** Restores an event with a known expiry day (loading from disk). */
    public EconomicEvent(String name, Map<Item, Float> multipliers, long expiryDay) {
        this.name = name;
        this.itemMultipliers.putAll(multipliers);
        this.expiryDay = expiryDay;
    }

    public String getName() {
        return name;
    }

    public Map<Item, Float> getMultipliers() {
        return Map.copyOf(itemMultipliers);
    }

    public long getExpiryDay() {
        return expiryDay;
    }

    public boolean affectsItem(Item item) {
        return itemMultipliers.containsKey(item);
    }

    public float getMultiplier(Item item) {
        return itemMultipliers.getOrDefault(item, 1.0f);
    }

    public boolean isExpired(long currentDay) {
        return currentDay >= expiryDay;
    }

    public int getRemainingDays(long currentDay) {
        return (int) Math.max(0, expiryDay - currentDay);
    }

    @Override
    public String toString() {
        return String.format("%s (until day %d)", name, expiryDay);
    }
}
