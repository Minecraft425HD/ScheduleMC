package de.rolandsw.schedulemc.vehicle.vehicle;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Wie viele Fahrzeuge je Händler und Modell heute und in dieser Woche verkauft wurden.
 * Tag und Woche sind Minecraft-Tage (1 Tag = 20 Minuten, Woche = 7 Tage).
 */
public class VehicleSalesLimits extends SavedData {
    private static final String DATA_NAME = "vehicle_sales";

    private static final class Count {
        long day;
        int today;
        long week;
        int thisWeek;
    }

    private final Map<String, Count> counts = new HashMap<>();

    public static VehicleSalesLimits get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(VehicleSalesLimits::load, VehicleSalesLimits::new, DATA_NAME);
    }

    private static long day(ServerLevel level) {
        return level.getServer().overworld().getDayTime() / 24000L;
    }

    private Count count(UUID dealer, VehicleType type, long day) {
        Count c = counts.computeIfAbsent(dealer + "/" + type.id, k -> new Count());
        if (c.day != day) {
            c.day = day;
            c.today = 0;
        }
        long week = day / 7;
        if (c.week != week) {
            c.week = week;
            c.thisWeek = 0;
        }
        return c;
    }

    public int remainingToday(ServerLevel level, UUID dealer, VehicleType type) {
        return Math.max(0, ModConfigHandler.VEHICLE_SERVER.salesPerDay(type) - count(dealer, type, day(level)).today);
    }

    public int remainingThisWeek(ServerLevel level, UUID dealer, VehicleType type) {
        return Math.max(0, ModConfigHandler.VEHICLE_SERVER.salesPerWeek(type) - count(dealer, type, day(level)).thisWeek);
    }

    /** Wie viele jetzt noch verkauft werden dürfen. */
    public int remaining(ServerLevel level, UUID dealer, VehicleType type) {
        return Math.min(remainingToday(level, dealer, type), remainingThisWeek(level, dealer, type));
    }

    public void record(ServerLevel level, UUID dealer, VehicleType type) {
        Count c = count(dealer, type, day(level));
        c.today++;
        c.thisWeek++;
        setDirty();
    }

    private static VehicleSalesLimits load(CompoundTag tag) {
        VehicleSalesLimits data = new VehicleSalesLimits();
        for (String key : tag.getAllKeys()) {
            CompoundTag entry = tag.getCompound(key);
            Count c = new Count();
            c.day = entry.getLong("Day");
            c.today = entry.getInt("Today");
            c.week = entry.getLong("Week");
            c.thisWeek = entry.getInt("ThisWeek");
            data.counts.put(key, c);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        counts.forEach((key, c) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Day", c.day);
            entry.putInt("Today", c.today);
            entry.putLong("Week", c.week);
            entry.putInt("ThisWeek", c.thisWeek);
            tag.put(key, entry);
        });
        return tag;
    }
}
