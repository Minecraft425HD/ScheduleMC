package de.rolandsw.schedulemc.economy;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Items cannot be created without a bootstrapped game (and a failed attempt poisons the class for the whole
 * test JVM), so these tests cover the expiry rules and the saved format; the item <-> registry-id mapping
 * is exercised by the game itself.
 */
class PriceEventPersistenceTest {

    @Test
    void eventsRunOnGameDaysAndExpireWithTheWorldClock() {
        EconomicEvent event = new EconomicEvent("Drought", Map.of(), 3, 10);
        assertEquals(13, event.getExpiryDay());
        assertFalse(event.isExpired(10));
        assertFalse(event.isExpired(12));
        assertTrue(event.isExpired(13));
        assertEquals(3, event.getRemainingDays(10));
        assertEquals(0, event.getRemainingDays(20));
        // a zero-day duration still lasts one day
        assertEquals(11, new EconomicEvent("Short", Map.of(), 0, 10).getExpiryDay());
    }

    @Test
    void savedFormatKeepsNameExpiryDayAndMultipliers() {
        PriceManager.EventData data = new PriceManager.EventData();
        data.name = "Festival";
        data.expiryDay = 105;
        data.multipliers.put("mod:apple", 1.5f);
        data.multipliers.put("mod:bread", 0.8f);

        String json = new Gson().toJson(List.of(data));
        List<PriceManager.EventData> loaded = new Gson().fromJson(json, new TypeToken<List<PriceManager.EventData>>(){}.getType());

        assertEquals(1, loaded.size());
        assertEquals("Festival", loaded.get(0).name);
        assertEquals(105, loaded.get(0).expiryDay);
        assertEquals(1.5f, loaded.get(0).multipliers.get("mod:apple"));
        assertEquals(0.8f, loaded.get(0).multipliers.get("mod:bread"));
    }

    @Test
    void unknownItemsAndBrokenEntriesAreSkippedOnLoad() {
        PriceManager.EventData onlyUnknown = new PriceManager.EventData();
        onlyUnknown.name = "Gone";
        onlyUnknown.multipliers.put("mod:removed_item", 3.0f);
        PriceManager.EventData noName = new PriceManager.EventData();
        noName.multipliers.put("mod:apple", 2.0f);

        assertTrue(PriceManager.fromData(Arrays.asList(onlyUnknown, noName, null), id -> null).isEmpty());
        assertTrue(PriceManager.fromData(null, id -> null).isEmpty());
    }
}
