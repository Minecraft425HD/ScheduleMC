package de.rolandsw.schedulemc.economy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Friert die Spielregeln ein, solange niemand online ist, und stellt danach genau die Werte wieder her, die
 * vorher galten. Das Mob-Spawnen ist nicht dabei: es ist in ScheduleMC immer aus (NaturalSpawnBlocker).
 * Die gemerkten Werte liegen in der Welt, damit sie auch einen Neustart überstehen.
 */
final class WorldFreezeData extends SavedData {

    private static final String NAME = "schedulemc_world_freeze";

    private boolean frozen;
    /** Nothing remembered yet: the world may still be frozen by a version that did not keep the values. */
    private boolean unknown = true;
    private boolean daylight = true;
    private boolean weather = true;
    private int randomTickSpeed = 3;

    static WorldFreezeData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
            .computeIfAbsent(WorldFreezeData::load, WorldFreezeData::new, NAME);
    }

    void freeze(ServerLevel level) {
        GameRules rules = level.getGameRules();
        if (!frozen) {
            daylight = rules.getBoolean(GameRules.RULE_DAYLIGHT);
            weather = rules.getBoolean(GameRules.RULE_WEATHER_CYCLE);
            randomTickSpeed = rules.getInt(GameRules.RULE_RANDOMTICKING);
            frozen = true;
            unknown = false;
            setDirty();
        }
        apply(level, false, false, 0);
    }

    void unfreeze(ServerLevel level) {
        if (!frozen && !(unknown && isAllStopped(level.getGameRules()))) {
            return;
        }
        apply(level, daylight, weather, randomTickSpeed);
        frozen = false;
        unknown = false;
        setDirty();
    }

    private static boolean isAllStopped(GameRules rules) {
        return !rules.getBoolean(GameRules.RULE_DAYLIGHT)
            && !rules.getBoolean(GameRules.RULE_WEATHER_CYCLE) && rules.getInt(GameRules.RULE_RANDOMTICKING) == 0;
    }

    private static void apply(ServerLevel level, boolean daylight, boolean weather, int randomTickSpeed) {
        GameRules rules = level.getGameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(daylight, level.getServer());
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(weather, level.getServer());
        rules.getRule(GameRules.RULE_RANDOMTICKING).set(randomTickSpeed, level.getServer());
    }

    private static WorldFreezeData load(CompoundTag tag) {
        WorldFreezeData data = new WorldFreezeData();
        data.frozen = tag.getBoolean("Frozen");
        data.unknown = false;
        data.daylight = tag.getBoolean("Daylight");
        data.weather = tag.getBoolean("Weather");
        data.randomTickSpeed = tag.getInt("RandomTickSpeed");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Frozen", frozen);
        tag.putBoolean("Daylight", daylight);
        tag.putBoolean("Weather", weather);
        tag.putInt("RandomTickSpeed", randomTickSpeed);
        return tag;
    }
}
