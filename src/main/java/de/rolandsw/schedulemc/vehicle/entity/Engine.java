package de.rolandsw.schedulemc.vehicle.entity;

import de.rolandsw.schedulemc.vehicle.sounds.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.RegistryObject;

/** Klang je Motorstufe. */
public enum Engine {
    NORMAL(ModSounds.ENGINE_STOP, ModSounds.ENGINE_FAIL, ModSounds.ENGINE_START, ModSounds.ENGINE_STARTING,
            ModSounds.ENGINE_IDLE, ModSounds.ENGINE_HIGH),
    PERFORMANCE(ModSounds.SPORT_ENGINE_STOP, ModSounds.SPORT_ENGINE_FAIL, ModSounds.SPORT_ENGINE_START,
            ModSounds.SPORT_ENGINE_STARTING, ModSounds.SPORT_ENGINE_IDLE, ModSounds.SPORT_ENGINE_HIGH),
    PERFORMANCE_2(ModSounds.TRUCK_ENGINE_STOP, ModSounds.TRUCK_ENGINE_FAIL, ModSounds.TRUCK_ENGINE_START,
            ModSounds.TRUCK_ENGINE_STARTING, ModSounds.TRUCK_ENGINE_IDLE, ModSounds.TRUCK_ENGINE_HIGH);

    private final RegistryObject<SoundEvent> stop, fail, start, starting, idle, high;

    Engine(RegistryObject<SoundEvent> stop, RegistryObject<SoundEvent> fail, RegistryObject<SoundEvent> start,
           RegistryObject<SoundEvent> starting, RegistryObject<SoundEvent> idle, RegistryObject<SoundEvent> high) {
        this.stop = stop;
        this.fail = fail;
        this.start = start;
        this.starting = starting;
        this.idle = idle;
        this.high = high;
    }

    public static Engine of(int motorLevel) {
        return values()[Math.max(1, Math.min(3, motorLevel)) - 1];
    }

    public SoundEvent stop() { return stop.get(); }
    public SoundEvent fail() { return fail.get(); }
    public SoundEvent start() { return start.get(); }
    public SoundEvent starting() { return starting.get(); }
    public SoundEvent idle() { return idle.get(); }
    public SoundEvent high() { return high.get(); }
}
