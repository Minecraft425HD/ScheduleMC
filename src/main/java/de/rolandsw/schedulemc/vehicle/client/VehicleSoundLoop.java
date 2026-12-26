package de.rolandsw.schedulemc.vehicle.client;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Motorgeräusch, das am Fahrzeug hängt und endet, sobald die Bedingung nicht mehr gilt. */
class VehicleSoundLoop extends AbstractTickableSoundInstance {
    private final VehicleEntity vehicle;
    private final BooleanSupplier playing;
    private final Supplier<Float> pitchSupplier;

    VehicleSoundLoop(VehicleEntity vehicle, SoundEvent sound, boolean loop, BooleanSupplier playing, Supplier<Float> pitch) {
        super(sound, SoundSource.MASTER, SoundInstance.createUnseededRandom());
        this.vehicle = vehicle;
        this.playing = playing;
        this.pitchSupplier = pitch;
        this.looping = loop;
        this.delay = 0;
        this.volume = ModConfigHandler.VEHICLE_CLIENT.vehicleVolume.get().floatValue();
        this.attenuation = Attenuation.LINEAR;
        follow();
    }

    private void follow() {
        x = vehicle.getX();
        y = vehicle.getY();
        z = vehicle.getZ();
        pitch = pitchSupplier.get();
    }

    @Override
    public void tick() {
        if (vehicle.isRemoved() || !playing.getAsBoolean()) {
            stop();
            return;
        }
        follow();
    }
}
