package de.rolandsw.schedulemc.vehicle.entity;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.vehicle.Main;
import de.rolandsw.schedulemc.vehicle.VehicleConstants;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.sounds.ModSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

import java.util.HashSet;
import java.util.Set;

/** Zustand eines Fahrzeugs, den der Server führt: Motor, Batterie, Sprit, Öl, Temperatur, Schaden, Kilometer. */
public class VehicleCondition {
    private static final float OIL_MAX = 100.0F;
    private static final float OIL_LOW = 20.0F;
    private static final float OIL_CONSUMPTION_PER_SECOND = 0.01F;
    private static final float OIL_EMPTY_DAMAGE_PER_SECOND = 0.1F;
    private static final ResourceKey<DamageType> HIT_BY_VEHICLE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Main.MODID, "hit_vehicle"));

    private final VehicleEntity vehicle;
    private Vec3 lastPosition;
    private double odometerRest;
    private float lastMoved;
    private double fuelRest;
    private long odometer;

    private int startingTicks;
    private int ticksToStart;
    private boolean startedSinceStarting;
    private boolean stoppedByStarter;

    VehicleCondition(VehicleEntity vehicle) {
        this.vehicle = vehicle;
    }

    // ---------- Takt ----------

    void serverTick() {
        Vec3 now = vehicle.position();
        double moved = lastPosition == null ? 0 : Math.hypot(now.x - lastPosition.x, now.z - lastPosition.z);
        lastPosition = now;
        if (moved > 3) moved = 0; // Versetzen (Abschleppen, Befehle) ist keine Fahrt
        lastMoved = (float) moved;

        if (vehicle.isInLava()) addDamage(1);
        if (vehicle.isEngineOn() && !canEngineStayOn()) stopEngine(true);

        boolean driven = vehicle.getControllingPassenger() instanceof Player;
        if (driven && moved > 0.01) {
            addOdometer(moved);
            if (vehicle.isEngineOn() && !vehicle.isOnTowingYard()) consumeByDistance(moved);
        } else if (vehicle.isEngineOn() && !vehicle.isOnTowingYard()
                && vehicle.tickCount % ModConfigHandler.VEHICLE_SERVER.idleFuelConsumptionInterval.get() == 0) {
            removeFuel(1);
        }

        tickStarter((float) moved, driven);

        if (vehicle.tickCount % ModConfigHandler.VEHICLE_SERVER.temperatureUpdateInterval.get() == 0) updateTemperature(moved);
        if (vehicle.tickCount % 20 == 0) updateOil();

        if (driven && moved > VehicleConstants.MIN_DAMAGE_SPEED && ModConfigHandler.VEHICLE_SERVER.damageEntities.get()) {
            hitEntities(now, moved);
        }
    }

    // ---------- Motor und Anlasser ----------

    /** Taste gedrückt: Anlasser drehen oder laufenden Motor abstellen. */
    public void pressStarter() {
        if (vehicle.getBattery() <= 0) return;
        if (vehicle.isEngineOn()) {
            stopEngine(true);
            stoppedByStarter = true;
            return;
        }
        vehicle.setStarting(true);
    }

    /** Taste losgelassen: Ist der Motor noch nicht an, klingt der Fehlstart. */
    public void releaseStarter() {
        if (startedSinceStarting || stoppedByStarter) {
            startedSinceStarting = false;
            stoppedByStarter = false;
        } else if (vehicle.isStarting() && vehicle.getBattery() > 0) {
            playSound(Engine.of(vehicle.getMotorLevel()).fail(), 1.0F);
        }
        vehicle.setStarting(false);
    }

    private void tickStarter(float speed, boolean driven) {
        if (vehicle.isStarting()) {
            if (vehicle.tickCount % 2 == 0) vehicle.setBattery(vehicle.getBattery() - batteryUsage());
            startingTicks++;
            if (vehicle.getBattery() <= 0) vehicle.setStarting(false);
        } else {
            startingTicks = 0;
            ticksToStart = 0;
        }
        if (startingTicks > 0) {
            if (ticksToStart <= 0) ticksToStart = timeToStart();
            if (startingTicks > ticksToStart) {
                startEngine();
                ticksToStart = 0;
            }
        }
        if (vehicle.isEngineOn()) {
            if (vehicle.isStarting()) {
                vehicle.setStarting(false);
                startedSinceStarting = true;
            }
            recharge(speed, driven);
        }
    }

    /** Motor starten, wenn ein Fahrer am Steuer sitzt und nichts dagegen spricht. */
    public void startEngine() {
        if (!(vehicle.getControllingPassenger() instanceof Player) || !canStartEngine()) return;
        vehicle.setEngineOn(true);
        if (vehicle.isOnTowingYard()) vehicle.leaveTowingYard();
        removeFuel(ModConfigHandler.VEHICLE_SERVER.engineStartFuelConsumption.get());
    }

    public void stopEngine(boolean playSound) {
        if (playSound && vehicle.isEngineOn()) playSound(Engine.of(vehicle.getMotorLevel()).stop(), 1.0F);
        vehicle.setEngineOn(false);
    }

    public boolean canStartEngine() {
        // Auf dem Abschlepphof geht der Motor immer an, dort wird nichts verbraucht
        if (vehicle.isOnTowingYard()) return true;
        if (vehicle.isInLava() || vehicle.type.kind != VehicleType.Kind.WATER && vehicle.isInWater()) return false;
        return vehicle.getFuel() > 0 && vehicle.getDamage() < VehicleConstants.MAX_DAMAGE;
    }

    private boolean canEngineStayOn() {
        if (vehicle.isOnTowingYard()) return true;
        if (vehicle.type.kind != VehicleType.Kind.WATER && vehicle.isInWater()) {
            addDamage(25);
            return false;
        }
        return !vehicle.isInLava() && vehicle.getFuel() > 0 && vehicle.getDamage() < VehicleConstants.MAX_DAMAGE;
    }

    private int timeToStart() {
        int time = vehicle.random().nextInt(10) + 5;
        float temperature = vehicle.getTemperature();
        if (temperature < 0) time += 40;
        else if (temperature < 10) time += 35;
        else if (temperature < 30) time += 10;
        else if (temperature < 60) time += 5;
        float battery = (float) vehicle.getBattery() / VehicleEntity.MAX_BATTERY;
        if (battery < 0.5F) time += 20 + vehicle.random().nextInt(10);
        else if (battery < 0.75F) time += 10 + vehicle.random().nextInt(10);
        return time;
    }

    private int batteryUsage() {
        if (!ModConfigHandler.VEHICLE_SERVER.useBattery.get()) return 0;
        float temperature = biomeTemperature();
        return temperature < 0 ? 4 : temperature < 15 ? 3 : 2;
    }

    private void recharge(float speed, boolean driven) {
        int base = ModConfigHandler.VEHICLE_SERVER.idleBatteryRechargeRate.get();
        if (base <= 0) return;
        int amount = driven && speed > 0.01F
                ? (int) Math.ceil(base * speed * ModConfigHandler.VEHICLE_SERVER.drivingBatteryRechargeMultiplier.get())
                : base;
        vehicle.setBattery(vehicle.getBattery() + amount);
    }

    // ---------- Sprit ----------

    private void consumeByDistance(double blocks) {
        double consumption = switch (vehicle.getMotorLevel()) {
            case 2 -> ModConfigHandler.VEHICLE_SERVER.performanceMotorFuelConsumption.get();
            case 3 -> ModConfigHandler.VEHICLE_SERVER.performance2MotorFuelConsumption.get();
            default -> ModConfigHandler.VEHICLE_SERVER.normalMotorFuelConsumption.get();
        };
        // Liter je 10 km, 500 Blöcke = 1 km: 5000 Blöcke verbrauchen "consumption" Liter
        fuelRest += blocks * Math.max(0.1, consumption) / 5.0;
        if (fuelRest >= 1) {
            int amount = (int) fuelRest;
            removeFuel(amount);
            fuelRest -= amount;
        }
    }

    public void removeFuel(int amount) {
        vehicle.setFuel(Math.max(0, vehicle.getFuel() - amount));
    }

    // ---------- Temperatur, Öl, Schaden ----------

    public float biomeTemperature() {
        return (vehicle.level().getBiome(vehicle.blockPosition()).value().getBaseTemperature() - VehicleConstants.BIOME_TEMP_OFFSET)
                * VehicleConstants.BIOME_TEMP_MULTIPLIER;
    }

    private float temperatureTarget() {
        float biome = biomeTemperature();
        if (!vehicle.isEngineOn()) return biome;
        float optimal = 90;
        if (biome > VehicleConstants.BIOME_TEMP_HOT_THRESHOLD) optimal = VehicleConstants.TEMP_HOT_ENGINE_TARGET;
        else if (biome <= VehicleConstants.BIOME_TEMP_COLD_THRESHOLD) optimal = VehicleConstants.TEMP_COLD_ENGINE_TARGET;
        return Math.max(biome, optimal);
    }

    private void updateTemperature(double speed) {
        float share = (float) (speed / vehicle.type.topSpeedPerTick(vehicle.getMotorLevel()));
        int step = Math.min(VehicleConstants.TEMP_RATE_MAX, (int) (share * 10) + 1);
        float rate = step * VehicleConstants.TEMP_RATE_BASE + (vehicle.random().nextFloat() - 0.5F) * VehicleConstants.TEMP_RATE_RANDOMNESS;
        float temperature = vehicle.getTemperature(), target = temperatureTarget();
        vehicle.setTemperature(Math.abs(temperature - target) <= rate ? target : temperature + (target < temperature ? -rate : rate));
    }

    private void updateOil() {
        if (!vehicle.isEngineOn()) return;
        float before = vehicle.getOil();
        float level = Math.max(0, before - OIL_CONSUMPTION_PER_SECOND);
        vehicle.setOil(level);
        if (before >= OIL_LOW && level < OIL_LOW && vehicle.getControllingPassenger() instanceof Player driver) {
            driver.displayClientMessage(Component.translatable("message.vehicle.oil_low"), false);
        }
        if (level <= 0) addDamage(OIL_EMPTY_DAMAGE_PER_SECOND);
    }

    public void addDamage(float amount) {
        setDamage(vehicle.getDamage() + amount);
    }

    /** Schaden in Prozent; alte Fahrzeuge lassen sich nicht mehr ganz reparieren. */
    public void setDamage(float damage) {
        float minimum = VehicleConstants.MAX_DAMAGE * (1 - maxHealthShare());
        vehicle.setDamageRaw(Math.max(minimum, Math.min(VehicleConstants.MAX_DAMAGE, Math.max(0, damage))));
    }

    /** Aufprall mit dem vom Fahrer gemeldeten Tempo in Blöcken pro Tick. */
    public void onCrash(float speed) {
        float share = Math.min(1.3F, Math.abs(speed) / vehicle.type.topSpeedPerTick(vehicle.getMotorLevel()));
        if (share <= VehicleConstants.COLLISION_DAMAGE_THRESHOLD) return;
        addDamage(share * VehicleConstants.COLLISION_DAMAGE_MULTIPLIER);
        playSound(ModSounds.VEHICLE_CRASH.get(), 1.0F);
        if (share > VehicleConstants.COLLISION_ENGINE_STOP_THRESHOLD) stopEngine(true);
    }

    private void hitEntities(Vec3 now, double speed) {
        Vec3 direction = vehicle.getDeltaMovementDirection();
        Set<LivingEntity> hit = new HashSet<>();
        for (PartEntity<?> part : vehicle.getParts()) {
            AABB box = part.getBoundingBox().inflate(0.15).expandTowards(direction.scale(speed));
            hit.addAll(vehicle.level().getEntitiesOfClass(LivingEntity.class, box,
                    e -> e.isAlive() && e.getVehicle() != vehicle && !e.isSpectator()));
        }
        if (hit.isEmpty()) return;
        ServerLevel level = (ServerLevel) vehicle.level();
        level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(HIT_BY_VEHICLE).ifPresent(type -> {
            DamageSource source = new DamageSource(type, vehicle);
            for (LivingEntity entity : hit) {
                if (entity.hurt(source, (float) speed * VehicleConstants.DAMAGE_MULTIPLIER)) {
                    entity.push(direction.x * speed, 0.2, direction.z * speed);
                }
            }
        });
    }

    // ---------- Kilometer und Alterung ----------

    private void addOdometer(double blocks) {
        odometerRest += blocks;
        if (odometerRest >= 1) {
            long whole = (long) odometerRest;
            setOdometer(odometer + whole);
            odometerRest -= whole;
        }
    }

    public float movedLastTick() {
        return lastMoved;
    }

    /** Motor läuft ohne Anlassen, z. B. auf dem Abschlepphof. */
    public void runEngine() {
        vehicle.setEngineOn(true);
    }

    public long getOdometer() {
        return odometer;
    }

    public void setOdometer(long value) {
        odometer = value;
        vehicle.setOdometerSynced(value);
    }

    public float maxHealthShare() {
        var config = ModConfigHandler.VEHICLE_SERVER;
        if (!config.vehicleAgingEnabled.get()) return 1;
        if (odometer < config.odometerTier1.get()) return config.agingMaxHealthTier0.get().floatValue();
        if (odometer < config.odometerTier2.get()) return config.agingMaxHealthTier1.get().floatValue();
        if (odometer < config.odometerTier3.get()) return config.agingMaxHealthTier2.get().floatValue();
        return config.agingMaxHealthTier3.get().floatValue();
    }

    void playSound(net.minecraft.sounds.SoundEvent sound, float pitch) {
        ModSounds.playSound(sound, vehicle.level(), vehicle.blockPosition(), null, SoundSource.MASTER, 1.0F, pitch);
    }
}
