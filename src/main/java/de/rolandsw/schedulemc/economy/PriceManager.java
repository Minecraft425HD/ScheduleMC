package de.rolandsw.schedulemc.economy;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.cannabis.items.CannabisItems;
import de.rolandsw.schedulemc.coca.items.CocaItems;
import de.rolandsw.schedulemc.lsd.items.LSDItems;
import de.rolandsw.schedulemc.mdma.items.MDMAItems;
import de.rolandsw.schedulemc.meth.items.MethItems;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.io.File;
import java.lang.reflect.Type;
import java.util.function.Function;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Verwaltet dynamische Preise für Shop-Items
 *
 * System: Multiplikatoren auf Shop-GUI-Preise
 * - Zeitbasierte Wellen (±15%)
 * - Event-System (Dürre, etc.)
 * - Finale Preis = Shop-GUI-Preis × Multiplikator
 * SICHERHEIT: Thread-safe List für concurrent access
 */
public class PriceManager {

    private static final Logger LOGGER = LogUtils.getLogger();

    // MEMORY LEAK PREVENTION: Size limit for active events
    /**
     * Maximum active events (20 concurrent events)
     * Prevents unbounded growth - reasonable limit for simultaneous economic events
     */
    private static final int MAX_ACTIVE_EVENTS = 20;

    // SICHERHEIT: CopyOnWriteArrayList für Thread-safe Iteration ohne ConcurrentModificationException
    private static final List<EconomicEvent> activeEvents = new CopyOnWriteArrayList<>();

    /** World time in ticks (server overworld day time); events and the price wave run on game time. */
    private static volatile long worldTime = 0;

    private static final PriceEventPersistence persistence =
        new PriceEventPersistence(() -> de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_price_events.json"), GsonHelper.get());

    /** Called every server tick with the overworld day time. */
    public static void setWorldTime(long ticks) {
        worldTime = ticks;
    }

    public static long getCurrentDay() {
        return worldTime / 24000L;
    }

    /**
     * Gibt Preis-MULTIPLIKATOR zurück (nicht absoluten Preis!)
     *
     * 1.0 = Normalpreis
     * 0.85 = 15% günstiger
     * 1.15 = 15% teurer
     */
    public static float getPriceMultiplier(Item item) {
        // 1. Zeitbasierte Welle (±15%)
        long time = worldTime / 20; // Spielsekunden
        double wave = Math.sin(time * 0.0001); // Sehr langsame Welle
        double baseMultiplier = 1.0 + (wave * 0.15); // 0.85 - 1.15

        // 2. Event-Multiplikatoren
        float eventMultiplier = 1.0f;
        for (EconomicEvent event : activeEvents) {
            if (event.affectsItem(item)) {
                eventMultiplier *= event.getMultiplier(item);
            }
        }

        return (float)(baseMultiplier * eventMultiplier);
    }

    /**
     * Berechnet finalen Verkaufspreis
     * @param basePrice Preis aus Shop-GUI
     * @param item Das Item
     * @return Finaler Preis
     */
    public static int getFinalPrice(int basePrice, Item item) {
        float multiplier = getPriceMultiplier(item);
        return Math.max(1, Math.round(basePrice * multiplier)); // Mindestens 1€
    }

    /**
     * Gibt aktuellen Multiplikator als Prozentsatz zurück
     * z.B. 0.85 → "-15%", 1.15 → "+15%"
     */
    public static String getMultiplierAsPercentage(Item item) {
        float multiplier = getPriceMultiplier(item);
        int percentage = Math.round((multiplier - 1.0f) * 100);
        if (percentage > 0) {
            return "+" + percentage + "%";
        } else if (percentage < 0) {
            return percentage + "%";
        } else {
            return "±0%";
        }
    }

    // ═══════════════════════════════════════════════════════════
    // EVENT-SYSTEM
    // ═══════════════════════════════════════════════════════════

    /**
     * Fügt Wirtschafts-Event hinzu
     * MEMORY LEAK PREVENTION: Enforces size limit, removes oldest event if limit reached
     */
    public static void addEvent(EconomicEvent event) {
        // SIZE CHECK before adding
        if (activeEvents.size() >= MAX_ACTIVE_EVENTS) {
            // Remove oldest expired event, or oldest event if none are expired
            boolean removedExpired = activeEvents.removeIf(e -> e.isExpired(getCurrentDay()));

            if (!removedExpired && activeEvents.size() >= MAX_ACTIVE_EVENTS) {
                // No expired events, remove the oldest one
                EconomicEvent oldest = activeEvents.get(0);
                activeEvents.remove(0);
                LOGGER.warn("Active events limit reached ({}), removed oldest event: {}",
                    MAX_ACTIVE_EVENTS, oldest.getName());
            }
        }
        activeEvents.add(event);
        persistence.markDirty();
    }

    /**
     * Entfernt Event
     */
    public static void removeEvent(EconomicEvent event) {
        activeEvents.remove(event);
        persistence.markDirty();
    }

    /**
     * Entfernt abgelaufene Events
     */
    public static void removeExpiredEvents() {
        if (activeEvents.removeIf(e -> e.isExpired(getCurrentDay()))) {
            persistence.markDirty();
        }
    }

    /**
     * Gibt alle aktiven Events zurück
     */
    public static List<EconomicEvent> getActiveEvents() {
        return new ArrayList<>(activeEvents);
    }

    /**
     * Prüft tägliche Events (10% Chance)
     */
    public static void checkDailyEvents() {
        // Entferne abgelaufene Events
        removeExpiredEvents();

        // 10% Chance auf neues Event
        if (ThreadLocalRandom.current().nextDouble() < 0.1) {
            triggerRandomEvent();
        }
    }

    /**
     * Triggert zufälliges Event aus dem Event-Pool
     */
    private static void triggerRandomEvent() {
        int eventType = ThreadLocalRandom.current().nextInt(12);

        EconomicEvent event = switch (eventType) {
            // ═══════════════════════════════════════════════════════════
            // PREIS-BOOM EVENTS (Preise steigen)
            // ═══════════════════════════════════════════════════════════
            case 0 -> createEvent("Police raid: Cannabis",
                    "Cannabis is scarce - prices rise!",
                    getCannabisItems(), 1.5f, 3);

            case 1 -> createEvent("Police raid: Cocaine",
                    "Cocaine is scarce - prices rise!",
                    getCocaItems(), 1.6f, 3);

            case 2 -> createEvent("Festival season",
                    "Party drugs are in high demand!",
                    getPartyDrugs(), 1.4f, 5);

            case 3 -> createEvent("Chemical shortage",
                    "Synthetic drugs are more expensive!",
                    getSyntheticDrugs(), 1.45f, 4);

            case 4 -> createEvent("Drought",
                    "Plant-based products are scarce!",
                    getPlantBasedDrugs(), 1.35f, 4);

            // ═══════════════════════════════════════════════════════════
            // PREIS-CRASH EVENTS (Preise fallen)
            // ═══════════════════════════════════════════════════════════
            case 5 -> createEvent("Overproduction: Cannabis",
                    "Market flooded - prices falling!",
                    getCannabisItems(), 0.7f, 3);

            case 6 -> createEvent("Overproduction: Meth",
                    "Too much meth on the market!",
                    getMethItems(), 0.65f, 3);

            case 7 -> createEvent("New competition",
                    "All prices are under pressure!",
                    getAllDrugs(), 0.8f, 2);

            // ═══════════════════════════════════════════════════════════
            // SPEZIAL-EVENTS
            // ═══════════════════════════════════════════════════════════
            case 8 -> createEvent("VIP demand",
                    "Rich customers pay more for cocaine!",
                    getCocaItems(), 1.8f, 2);

            case 9 -> createEvent("University exams",
                    "Students need stimulants!",
                    getStimulants(), 1.3f, 3);

            case 10 -> createEvent("Techno festival",
                    "MDMA & LSD are in extremely high demand!",
                    List.of(
                            MDMAItems.ECSTASY_PILL.get(),
                            MDMAItems.MDMA_CRYSTAL.get(),
                            LSDItems.BLOTTER.get()
                    ), 1.7f, 2);

            case 11 -> createEvent("Border controls",
                    "Imports are difficult - local goods cost more!",
                    getAllDrugs(), 1.25f, 5);

            default -> null;
        };

        if (event != null) {
            addEvent(event);
        }
    }

    /**
     * Erstellt ein Event mit einheitlichem Multiplikator für alle Items
     */
    private static EconomicEvent createEvent(String name, String _description, List<Item> items, float multiplier, int days) {
        Map<Item, Float> multipliers = new HashMap<>();  // NOPMD
        for (Item item : items) {
            if (item != null) {
                multipliers.put(item, multiplier);
            }
        }
        return new EconomicEvent(name, multipliers, days, getCurrentDay());
    }

    // ═══════════════════════════════════════════════════════════
    // ITEM-GRUPPEN
    // ═══════════════════════════════════════════════════════════

    private static List<Item> getCannabisItems() {
        return List.of(
                CannabisItems.CURED_BUD.get(),
                CannabisItems.HASH.get(),
                CannabisItems.CANNABIS_OIL.get(),
                CannabisItems.DRIED_BUD.get()
        );
    }

    private static List<Item> getCocaItems() {
        return List.of(
                CocaItems.COCAINE.get(),
                CocaItems.CRACK_ROCK.get(),
                CocaItems.COCA_PASTE_BOLIVIAN.get(),
                CocaItems.COCA_PASTE_COLOMBIAN.get(),
                CocaItems.COCA_PASTE_PERUVIAN.get()
        );
    }

    private static List<Item> getMethItems() {
        return List.of(
                MethItems.METH.get(),
                MethItems.CRYSTAL_METH.get()
        );
    }

    private static List<Item> getPartyDrugs() {
        List<Item> items = new ArrayList<>();
        items.add(MDMAItems.ECSTASY_PILL.get());
        items.add(MDMAItems.MDMA_CRYSTAL.get());
        items.add(LSDItems.BLOTTER.get());
        items.add(CocaItems.COCAINE.get());
        items.addAll(getCannabisItems());
        return items;
    }

    private static List<Item> getSyntheticDrugs() {
        List<Item> items = new ArrayList<>();
        items.addAll(getMethItems());
        items.add(MDMAItems.ECSTASY_PILL.get());
        items.add(MDMAItems.MDMA_CRYSTAL.get());
        items.add(LSDItems.BLOTTER.get());
        items.add(LSDItems.LSD_SOLUTION.get());
        return items;
    }

    private static List<Item> getPlantBasedDrugs() {
        List<Item> items = new ArrayList<>();
        items.addAll(getCannabisItems());
        items.addAll(getCocaItems());
        return items;
    }

    private static List<Item> getStimulants() {
        List<Item> items = new ArrayList<>();
        items.addAll(getMethItems());
        items.addAll(getCocaItems());
        return items;
    }

    private static List<Item> getAllDrugs() {
        List<Item> items = new ArrayList<>();
        items.addAll(getCannabisItems());
        items.addAll(getCocaItems());
        items.addAll(getMethItems());
        items.add(MDMAItems.ECSTASY_PILL.get());
        items.add(MDMAItems.MDMA_CRYSTAL.get());
        items.add(LSDItems.BLOTTER.get());
        return items;
    }

    /**
     * Manuell ein Event triggern (für Admin-Commands)
     */
    public static void triggerEventManually() {
        triggerRandomEvent();
    }

    /**
     * Clears all active events. Called on server shutdown.
     * MEMORY LEAK PREVENTION: Ensures no events persist across sessions.
     */
    public static void clearAllEvents() {
        int count = activeEvents.size();
        activeEvents.clear();
        persistence.markDirty();
        if (count > 0) {
            LOGGER.info("Cleared {} active economic events", count);
        }
    }

    /**
     * Gets the current size of active events (for monitoring)
     */
    public static int getActiveEventCount() {
        return activeEvents.size();
    }

    // ═══════════════════════════════════════════════════════════
    // PERSISTENZ
    // ═══════════════════════════════════════════════════════════

    public static void load() {
        persistence.load();
    }

    public static void save() {
        persistence.save();
    }

    public static void saveIfNeeded() {
        persistence.saveIfNeeded();
    }

    /** Clears the in-memory state so the next world does not inherit events of the previous one. */
    public static void resetForNewWorld() {
        activeEvents.clear();
        worldTime = 0;
        persistence.resetPersistenceState();
    }

    /** Saved form of an event: item registry ids instead of items. */
    static class EventData {
        String name;
        long expiryDay;
        Map<String, Float> multipliers = new HashMap<>();
    }

    static List<EventData> toData(Collection<EconomicEvent> events, Function<Item, String> idOf) {
        List<EventData> result = new ArrayList<>();
        for (EconomicEvent event : events) {
            EventData data = new EventData();
            data.name = event.getName();
            data.expiryDay = event.getExpiryDay();
            event.getMultipliers().forEach((item, mult) -> {
                String id = idOf.apply(item);
                if (id != null) data.multipliers.put(id, mult);
            });
            result.add(data);
        }
        return result;
    }

    static List<EconomicEvent> fromData(List<EventData> data, Function<String, Item> lookup) {
        List<EconomicEvent> result = new ArrayList<>();
        if (data == null) return result;
        for (EventData d : data) {
            if (d == null || d.name == null || d.multipliers == null) continue;
            Map<Item, Float> multipliers = new HashMap<>();
            d.multipliers.forEach((id, mult) -> {
                Item item = id == null || mult == null || !Float.isFinite(mult) ? null : lookup.apply(id);
                if (item != null) multipliers.put(item, mult);
            });
            if (multipliers.isEmpty()) continue;
            result.add(new EconomicEvent(d.name, multipliers, d.expiryDay));
        }
        return result;
    }

    private static class PriceEventPersistence extends AbstractPersistenceManager<List<EventData>> {

        PriceEventPersistence(java.util.function.Supplier<File> file, Gson gson) {
            super(file, gson);
        }

        @Override
        protected Type getDataType() {
            return new TypeToken<List<EventData>>(){}.getType();
        }

        @Override
        protected void onDataLoaded(List<EventData> data) {
            activeEvents.clear();
            List<EconomicEvent> restored = fromData(data, id -> {
                ResourceLocation key = ResourceLocation.tryParse(id);
                return key == null ? null : ForgeRegistries.ITEMS.getValue(key);
            });
            for (EconomicEvent event : restored) {
                if (activeEvents.size() < MAX_ACTIVE_EVENTS) activeEvents.add(event);
            }
            LOGGER.info("Loaded {} price events", activeEvents.size());
        }

        @Override
        protected List<EventData> getCurrentData() {
            return toData(activeEvents, item -> {
                ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
                return key == null ? null : key.toString();
            });
        }

        @Override
        protected String getComponentName() {
            return "Price Events";
        }

        @Override
        protected String getHealthDetails() {
            return activeEvents.size() + " active events";
        }

        @Override
        protected void onCriticalLoadFailure() {
            activeEvents.clear();
        }
    }
}
