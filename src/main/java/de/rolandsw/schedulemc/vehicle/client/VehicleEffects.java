package de.rolandsw.schedulemc.vehicle.client;

import de.rolandsw.schedulemc.vehicle.VehicleDimensions;
import de.rolandsw.schedulemc.vehicle.entity.Engine;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/** Motorklang, Auspuff- und Schadensrauch, auf jedem Client aus dem Zustand des Fahrzeugs. */
public final class VehicleEffects {
    private static final float STANDING = 0.02F;
    private static final Map<VehicleEntity, State> STATES = new WeakHashMap<>();

    private VehicleEffects() {}

    private static final class State {
        boolean engineWasOn;
        boolean known;
        float lastWay;
        SoundInstance start, idle, high, starter;
    }

    public static void tick(VehicleEntity vehicle) {
        State state = STATES.computeIfAbsent(vehicle, v -> new State());
        boolean on = vehicle.isEngineOn();
        float way = Math.abs(vehicle.travelPerTick());
        sounds(vehicle, state, on, way);
        exhaust(vehicle, state, on, way);
        damageSmoke(vehicle, on);
        state.engineWasOn = on;
        state.known = true;
        state.lastWay = way;
    }

    private static boolean active(SoundInstance sound) {
        return sound != null && Minecraft.getInstance().getSoundManager().isActive(sound);
    }

    private static SoundInstance play(SoundInstance sound) {
        Minecraft.getInstance().getSoundManager().play(sound);
        return sound;
    }

    private static void sounds(VehicleEntity vehicle, State state, boolean on, float way) {
        Engine engine = Engine.of(vehicle.getMotorLevel());
        if (on) {
            if (state.known && !state.engineWasOn) {
                state.start = play(new VehicleSoundLoop(vehicle, engine.start(), false, vehicle::isEngineOn, () -> 1F));
            }
            if (way < STANDING) {
                if (!active(state.start) && !active(state.idle)) {
                    state.idle = play(new VehicleSoundLoop(vehicle, engine.idle(), true,
                            () -> vehicle.isEngineOn() && Math.abs(vehicle.travelPerTick()) < STANDING, () -> 1F));
                }
            } else if (!active(state.high)) {
                state.high = play(new VehicleSoundLoop(vehicle, engine.high(), true,
                        () -> vehicle.isEngineOn() && Math.abs(vehicle.travelPerTick()) >= STANDING,
                        () -> enginePitch(vehicle)));
            }
        } else if (vehicle.isStarting() && !active(state.starter)) {
            state.starter = play(new VehicleSoundLoop(vehicle, engine.starting(), true,
                    () -> vehicle.isStarting() && !vehicle.isEngineOn(),
                    () -> 0.7F + 0.3F * vehicle.getBattery() / VehicleEntity.MAX_BATTERY));
        }
    }

    private static float enginePitch(VehicleEntity vehicle) {
        float share = Math.min(1.2F, Math.abs(vehicle.travelPerTick()) / vehicle.type.topSpeedPerTick(vehicle.getMotorLevel()));
        return vehicle.getMotorLevel() == 3 ? 1F + 0.35F * share : 0.5F + share * 0.8F;
    }

    /** Rauch bei laufendem Motor: im Stand wenig, beim Beschleunigen mehr. */
    private static void exhaust(VehicleEntity vehicle, State state, boolean on, float way) {
        VehicleDimensions d = vehicle.type.dimensions;
        if (!on || d.exhaust() == null || vehicle.isInWater()) return;
        float faster = way - state.lastWay;
        int every = faster > 0.004F ? 1 : way > 0.05F ? 3 : 5;
        if (vehicle.tickCount % every != 0) return;
        Vec3 p = vehicle.onVehicle(d.exhaust());
        Vec3 back = Vec3.directionFromRotation(0, vehicle.getYRot()).scale(-0.04);
        var random = vehicle.level().random;
        for (int i = 0; i < (faster > 0.004F ? 2 : 1); i++)
            vehicle.level().addParticle(faster > 0.02F ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, p.x, p.y, p.z,
                    back.x + random.nextGaussian() * 0.01, 0.015, back.z + random.nextGaussian() * 0.01);
    }

    private static void damageSmoke(VehicleEntity vehicle, boolean on) {
        float damage = vehicle.getDamage();
        if (damage < 50 || !on && damage < 99) return;
        var random = vehicle.level().random;
        if (damage < 70 && random.nextInt(10) != 0 || damage < 80 && random.nextInt(5) != 0) return;
        int amount = damage >= 90 ? 3 : damage >= 80 ? 2 : 1;
        VehicleDimensions d = vehicle.type.dimensions;
        for (int i = 0; i < amount; i++) {
            vehicle.level().addParticle(ParticleTypes.LARGE_SMOKE,
                    vehicle.getX() + (random.nextDouble() - 0.5) * d.width() * 0.6,
                    vehicle.getY() + random.nextDouble() * d.height(),
                    vehicle.getZ() + (random.nextDouble() - 0.5) * d.width() * 0.6, 0, 0, 0);
        }
    }
}
