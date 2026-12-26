package de.rolandsw.schedulemc.vehicle.entity;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.towing.TowingYardManager;
import de.rolandsw.schedulemc.vehicle.TireSeasonType;
import de.rolandsw.schedulemc.vehicle.TireType;
import de.rolandsw.schedulemc.vehicle.VehicleConstants;
import de.rolandsw.schedulemc.vehicle.VehicleDimensions;
import de.rolandsw.schedulemc.vehicle.VehicleRegistry;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.items.ItemDieselCanister;
import de.rolandsw.schedulemc.vehicle.items.ItemKey;
import de.rolandsw.schedulemc.vehicle.items.ModItems;
import de.rolandsw.schedulemc.vehicle.items.ItemLicensePlate;
import de.rolandsw.schedulemc.vehicle.menu.VehicleMenu;
import de.rolandsw.schedulemc.vehicle.network.VehicleNetwork;
import de.rolandsw.schedulemc.vehicle.sounds.ModSounds;
import de.rolandsw.schedulemc.vehicle.util.ContainerNbt;
import de.rolandsw.schedulemc.vehicle.util.SereneSeasonsCompat;
import de.rolandsw.schedulemc.vehicle.vehicle.VehiclePurchaseHandler;
import de.rolandsw.schedulemc.vehicle.vehicle.VehicleSpawnRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Fahrbares Fahrzeug. Wie beim Boot rechnet der Client des Fahrers die Bewegung; der Server prüft sie
 * (Motor an, nicht zu schnell), führt Sprit, Schaden usw. und gibt die Position an die anderen weiter.
 */
public class VehicleEntity extends Entity {
    private static final EntityDataAccessor<Float> DAMAGE = define(EntityDataSerializers.FLOAT);
    /** Entity-IDs der Mitfahrer je Sitz (0 = frei), damit niemand beim Aussteigen anderer den Platz wechselt. */
    private static final EntityDataAccessor<CompoundTag> SEATS = define(EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Boolean> ENGINE_ON = define(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STARTING = define(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> LOCKED = define(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> WORKSHOP_LOCKED = define(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ON_TOWING_YARD = define(EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> BATTERY = define(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FUEL = define(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ODOMETER = define(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PAINT = define(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> TEMPERATURE = define(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> OIL = define(EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> PLATE = define(EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = define(EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> MOTOR_LEVEL = define(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TANK_LEVEL = define(EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIRE = define(EntityDataSerializers.INT);
    /** Höchste bezahlte Reifenstufe; synchron, weil die Werkstatt daraus den Preis anzeigt. */
    private static final EntityDataAccessor<Integer> PAID_TIRE_STAGE = define(EntityDataSerializers.INT);

    private static <T> EntityDataAccessor<T> define(net.minecraft.network.syncher.EntityDataSerializer<T> serializer) {
        return SynchedEntityData.defineId(VehicleEntity.class, serializer);
    }

    /** Abstand Füße des sitzenden Spielers zur Sitzfläche: 0,6 bis zur Unterseite der Beine, etwas ins Polster gesunken. */
    public static final double SEAT_DEPTH = 0.66;
    public static final int MAX_BATTERY = 1000;
    private static final double GRAVITY = 0.08;
    /** Ticks, in denen ein Fahrzeug nach dem Abstellen des Motors noch ausrollen darf. */
    private static final int COAST_TICKS = 60;
    /** Zeitfenster, in dem der Server die gefahrene Strecke prüft. */
    private static final int SPEED_CHECK_TICKS = 40;

    /** Vom Client gesetzt: Geräusche und Rauch. */
    public static Consumer<VehicleEntity> clientEffects = v -> {};
    /** Vom Client gesetzt: meldet dem Server einen Aufprall. */
    public static Consumer<Float> clientCrashReport = speed -> {};

    public final VehicleType type;
    private final VehiclePart[] parts;
    private final VehicleCondition condition = new VehicleCondition(this);
    private final VehicleTank tank = new VehicleTank(this);
    private LazyOptional<IFluidHandler> tankCapability = LazyOptional.of(() -> tank);
    private final SimpleContainer trunk;

    // Eingaben des Fahrers (nur auf dessen Client gesetzt)
    private float inputForward;
    private float inputLeft;
    private float inputVertical;

    /** Geschwindigkeit in Blöcken pro Tick, negativ = rückwärts. */
    private float speed;
    /** Lenkeinschlag in Grad, positiv = links. */
    private float steering;
    private float steeringOld;
    private float travel;
    private float travelOld;
    private float propeller, propellerOld, pitch, pitchOld, roll, rollOld;
    private boolean crashedLastTick;

    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYaw, lerpPitch;

    // Nur auf dem Server
    @Nullable private BlockPos homeSpawnPoint;
    private boolean spawnPointReleased;
    @Nullable private BlockPos workshopPosition;
    private int summerTireSwaps;
    private int winterTireSwaps;
    private int engineStoppedAt = -COAST_TICKS;
    private int lastHorn = -100;
    private int lastDamageTick = -1;
    private Vec3 allowedPosition;
    private double checkedDistance;
    private int checkStart;

    public VehicleEntity(EntityType<?> entityType, Level level, VehicleType type) {
        super(entityType, level);
        this.type = type;
        this.blocksBuilding = true;
        this.setMaxUpStep(type.handling.stepHeight());
        this.parts = type.dimensions.hitbox().stream().map(b -> new VehiclePart(this, b)).toArray(VehiclePart[]::new);
        this.setId(ENTITY_COUNTER.getAndAdd(this.parts.length + 1) + 1);
        this.trunk = new SimpleContainer(type.trunkSlots) {
            @Override
            public boolean stillValid(Player player) {
                return !isRemoved() && player.distanceToSqr(VehicleEntity.this) < 100;
            }
        };
        if (type.tires == VehicleType.TireFamily.OFFROAD) entityData.set(TIRE, TireType.OFFROAD.ordinal());
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DAMAGE, 0F);
        entityData.define(SEATS, new CompoundTag());
        entityData.define(ENGINE_ON, false);
        entityData.define(STARTING, false);
        entityData.define(LOCKED, false);
        entityData.define(WORKSHOP_LOCKED, false);
        entityData.define(ON_TOWING_YARD, false);
        entityData.define(BATTERY, 500);
        entityData.define(FUEL, 0);
        entityData.define(ODOMETER, 0);
        entityData.define(PAINT, 0);
        entityData.define(TEMPERATURE, 0F);
        entityData.define(OIL, 100F);
        entityData.define(PLATE, "");
        entityData.define(OWNER, Optional.empty());
        entityData.define(MOTOR_LEVEL, 1);
        entityData.define(TANK_LEVEL, 1);
        entityData.define(TIRE, TireType.STANDARD.ordinal());
        entityData.define(PAID_TIRE_STAGE, 0);
    }

    /** Ein frisch aufgestelltes Fahrzeug: Tank zu einem Viertel voll, Batterie halb. */
    public void fillNewVehicle() {
        setFuel(getTankCapacity() / 4);
        setBattery(500);
        setTemperature(condition.biomeTemperature());
    }

    // ---------- Speichern ----------

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Damage", getDamage());
        tag.putBoolean("EngineOn", isEngineOn());
        tag.putInt("Battery", getBattery());
        tag.putInt("Fuel", getFuel());
        tag.putFloat("Temperature", getTemperature());
        tag.putFloat("Oil", getOil());
        tag.putLong("Odometer", condition.getOdometer());
        tag.putBoolean("Locked", isLocked());
        tag.putString("Plate", getPlate());
        tag.putBoolean("FakePlate", fakePlate);
        UUID owner = getOwnerId();
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putInt("Paint", getPaintColor());
        tag.putInt("Motor", getMotorLevel());
        tag.putInt("Tank", getTankLevel());
        tag.putString("Tire", getTire().name());
        tag.putBoolean("OnTowingYard", isOnTowingYard());
        tag.putBoolean("WorkshopLocked", isLockedInWorkshop());
        if (workshopPosition != null) tag.putLong("WorkshopPos", workshopPosition.asLong());
        if (homeSpawnPoint != null) tag.putLong("HomeSpawn", homeSpawnPoint.asLong());
        tag.putBoolean("SpawnPointReleased", spawnPointReleased);
        tag.putInt("SummerTireSwaps", summerTireSwaps);
        tag.putInt("WinterTireSwaps", winterTireSwaps);
        tag.putInt("PaidTireStage", getPaidTireStage());
        ContainerNbt.save(tag, "Trunk", trunk);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setMotorLevel(tag.contains("Motor") ? tag.getInt("Motor") : 1);
        setTankLevel(tag.contains("Tank") ? tag.getInt("Tank") : 1);
        if (tag.contains("Tire")) {
            try {
                setTire(TireType.valueOf(tag.getString("Tire")));
            } catch (IllegalArgumentException ignored) {
                // unbekannter Reifen: der voreingestellte bleibt
            }
        }
        condition.setOdometer(tag.getLong("Odometer"));
        condition.setDamage(tag.getFloat("Damage"));
        entityData.set(ENGINE_ON, tag.getBoolean("EngineOn"));
        setLocked(tag.getBoolean("Locked"), false);
        setPlate(tag.getString("Plate"));
        fakePlate = tag.getBoolean("FakePlate");
        setOwnerId(tag.hasUUID("Owner") ? tag.getUUID("Owner") : null);
        setPaintColor(tag.getInt("Paint"));
        setOnTowingYard(tag.getBoolean("OnTowingYard"));
        entityData.set(WORKSHOP_LOCKED, tag.getBoolean("WorkshopLocked"));
        workshopPosition = tag.contains("WorkshopPos") ? BlockPos.of(tag.getLong("WorkshopPos")) : null;
        homeSpawnPoint = tag.contains("HomeSpawn") ? BlockPos.of(tag.getLong("HomeSpawn")) : null;
        spawnPointReleased = tag.getBoolean("SpawnPointReleased");
        summerTireSwaps = tag.getInt("SummerTireSwaps");
        winterTireSwaps = tag.getInt("WinterTireSwaps");
        entityData.set(PAID_TIRE_STAGE, tag.getInt("PaidTireStage"));
        ContainerNbt.read(tag, "Trunk", trunk);
        if (tag.contains("Battery")) {
            setBattery(tag.getInt("Battery"));
            setFuel(tag.getInt("Fuel"));
            setTemperature(tag.getFloat("Temperature"));
            setOil(tag.contains("Oil") ? tag.getFloat("Oil") : 100);
        } else {
            // per Befehl erzeugt: wie ein neues Fahrzeug, mit zwei Schlüsseln im Kofferraum
            fillNewVehicle();
            if (trunk.getContainerSize() >= 2) {
                trunk.setItem(0, ItemKey.getKeyForVehicle(getUUID()));
                trunk.setItem(1, ItemKey.getKeyForVehicle(getUUID()));
            }
        }
    }

    // ---------- Bewegung ----------

    /** forward, left und vertical jeweils -1 bis 1. */
    public void setInput(float forward, float left, float vertical) {
        this.inputForward = forward;
        this.inputLeft = left;
        this.inputVertical = vertical;
    }

    @Override
    public void tick() {
        super.tick();

        double oldX = getX(), oldY = getY(), oldZ = getZ();
        float oldYaw = getYRot();
        followServer();
        if (isControlledByLocalInstance()) drive();
        else setDeltaMovement(Vec3.ZERO);

        if (level().isClientSide) {
            animate(getX() - oldX, getY() - oldY, getZ() - oldZ, Mth.wrapDegrees(getYRot() - oldYaw));
            clientEffects.accept(this);
        }
        placeParts();
        checkInsideBlocks();
        if (!level().isClientSide) serverTick();
    }

    private void serverTick() {
        condition.serverTick();
        enforceDriverRules();
        if (isOnTowingYard() && getControllingPassenger() != null
                && Math.hypot(getX() - xOld, getZ() - zOld) > 0.05) {
            leaveTowingYard();
        }
        if (tickCount % 20 == 0) releaseSpawnPointWhenGone();
        if (tickCount % 4 == 0) pushBySneakingPlayers();
    }

    /** Darf sich das Fahrzeug mit Fahrer gerade bewegen? */
    private boolean mayMoveUnderDriver() {
        if (isLockedInWorkshop()) return false;
        return isEngineOn() || tickCount - engineStoppedAt < COAST_TICKS || !onGround() && type.kind == VehicleType.Kind.AIR;
    }

    /** Holt ein Fahrzeug zurück, das sich trotz abgestelltem Motor oder Werkstatt bewegt. */
    private void enforceDriverRules() {
        Entity driver = getControllingPassenger();
        if (!(driver instanceof ServerPlayer player) || mayMoveUnderDriver() || allowedPosition == null) {
            allowedPosition = position();
            return;
        }
        if (Math.hypot(getX() - allowedPosition.x, getZ() - allowedPosition.z) > 1) {
            absMoveTo(allowedPosition.x, getY(), allowedPosition.z, getYRot(), getXRot());
            player.connection.send(new ClientboundMoveVehiclePacket(this));
        }
    }

    private boolean acceptsDriverMove(Vec3 wish) {
        double horizontal = wish.horizontalDistance();
        if (horizontal > 0.02 && !mayMoveUnderDriver()) return false;
        if (tickCount - checkStart >= SPEED_CHECK_TICKS) {
            checkStart = tickCount;
            checkedDistance = 0;
        }
        float factor = type.wheelie() > 0 ? VehicleType.WHEELIE_SPEED_FACTOR : 1;
        double allowed = type.topSpeedPerTick(getMotorLevel()) * factor * SPEED_CHECK_TICKS * 1.3 + 4;
        if (checkedDistance + horizontal > allowed) return false;
        checkedDistance += horizontal;
        return true;
    }

    private void drive() {
        VehicleType.Handling handling = type.handling;
        boolean driven = getControllingPassenger() != null;
        boolean powered = driven && isEngineOn() && !isLockedInWorkshop();
        float forward = driven ? inputForward : 0, left = driven ? inputLeft : 0, vertical = driven ? inputVertical : 0;
        if (!powered) {
            if (forward > 0) forward = 0;
            if (forward < 0 && speed <= 0) forward = 0;
            vertical = Math.min(vertical, 0);
        }
        if (isLockedInWorkshop()) {
            speed = 0;
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
        double water = waterLevel();
        boolean floating = type.kind == VehicleType.Kind.WATER && water > getY() + 0.05;
        boolean flying = type.kind == VehicleType.Kind.AIR && !onGround();
        boolean wet = !floating && isInWater();
        boolean grip = type.kind == VehicleType.Kind.WATER ? floating : onGround() || wet || flying;

        float modifier = groundModifier() * tireModifier();
        int motor = getMotorLevel();
        float max = type.topSpeedPerTick(motor) * modifier;
        float reverse = flying ? 0 : handling.reverse() / 20 * type.accelerationFactor(motor);
        float gas = handling.acceleration() / 400 * type.accelerationFactor(motor);
        float brake = handling.brake() / 400 * getTire().brakeFactor();
        if (wet) {
            max *= 0.2F;
            reverse *= 0.3F;
        }
        boolean wheelie = getXRot() < -10 && type.wheelie() > 0;
        if (wheelie) {
            max *= VehicleType.WHEELIE_SPEED_FACTOR;
            gas *= VehicleType.WHEELIE_SPEED_FACTOR;
        }
        if (grip) {
            if (forward > 0) speed = speed < 0 ? Math.min(0, speed + brake) : speed > max ? speed - brake : Math.min(max, speed + gas * (1.2F - speed / max));
            else if (forward < 0) speed = speed > 0 ? Math.max(0, speed - brake) : Math.max(-reverse, speed - gas);
            else speed = Mth.approach(speed, 0, flying ? gas * 0.15F : powered || floating ? gas * 0.5F : brake);
        } else if (type.kind == VehicleType.Kind.WATER) {
            speed = Mth.approach(speed, 0, 0.05F); // an Land bleibt das Boot liegen
        }

        // Bei hohem Tempo wird weniger stark eingelenkt
        float angle = handling.steeringAngle() * getTire().steeringFactor() / (1 + 1.6F * Math.abs(speed) / type.topSpeedPerTick(motor));
        if (wheelie) angle *= VehicleType.WHEELIE_STEERING_FACTOR;
        steering = Mth.approach(steering, left * angle, 5F);
        if (grip && Math.abs(speed) > 0.001F)
            turn(getYRot() - (float) Math.toDegrees(speed / wheelbase() * Math.tan(Math.toRadians(steering))));

        // Wheelie: Strg halten; die Neigung läuft über die Blickneigung der Entity und kommt so auch bei anderen an
        if (type.wheelie() > 0) {
            boolean up = vertical < 0 && speed * 20 >= VehicleType.WHEELIE_MIN_SPEED && !wet;
            setXRot(Mth.approach(getXRot(), up ? -type.wheelie() : 0, up ? 3.5F : 5F));
        }

        Vec3 direction = Vec3.directionFromRotation(0, getYRot());
        double fall = getDeltaMovement().y;
        if (floating) fall = Mth.clamp((water - VehicleType.BOAT_DRAUGHT - getY()) * 0.3, -0.12, 0.15);
        else if (type.kind == VehicleType.Kind.AIR && !wet && powered && speed * 20 >= VehicleType.TAKEOFF_SPEED && (flying || vertical > 0))
            fall = Mth.approach((float) fall, vertical > 0 ? VehicleType.CLIMB_SPEED / 20 : vertical < 0 ? -VehicleType.SINK_SPEED / 20 : 0, 0.02F);
        else if (flying && driven && !wet) fall = Math.max(-0.45, fall - 0.02); // zu langsam oder Motor aus: es gleitet hinab
        else if (wet) fall = Math.max(-0.15, fall * 0.8 - 0.02);
        else fall = (fall - GRAVITY) * 0.98;

        setDeltaMovement(direction.x * speed, fall, direction.z * speed);
        double beforeX = getX(), beforeZ = getZ();
        float speedBefore = speed;
        move(MoverType.SELF, getDeltaMovement());
        if (onGround() || floating || flying) fallDistance = 0;
        boolean crashed = horizontalCollision && Math.abs(speedBefore) > 0.02F;
        if (crashed) {
            // Nur so schnell bleiben, wie das Fahrzeug wirklich vorangekommen ist
            float real = (float) ((getX() - beforeX) * direction.x + (getZ() - beforeZ) * direction.z);
            speed = speed > 0 ? Mth.clamp(real, 0, speed) : Mth.clamp(real, speed, 0);
            if (level().isClientSide && !crashedLastTick
                    && Math.abs(speedBefore) > VehicleConstants.COLLISION_DAMAGE_THRESHOLD * type.topSpeedPerTick(motor)) {
                clientCrashReport.accept(speedBefore);
            }
        }
        crashedLastTick = crashed;
    }

    /** Straße oder Gelände, je nach Block unter dem Fahrzeug. */
    private float groundModifier() {
        BlockState state = level().getBlockState(BlockPos.containing(getX(), getY() - 0.1D, getZ()));
        var config = ModConfigHandler.VEHICLE_SERVER;
        if (state.isAir() || config.isRoad(state.getBlock())) return config.vehicleOnroadSpeed.get().floatValue();
        // abseits der Straße zählt der Reifen; Boot und Flugzeug haben keinen
        float tire = type.tires == VehicleType.TireFamily.NONE ? 1 : getTire().offroadSpeed();
        return config.vehicleOffroadSpeed.get().floatValue() * tire;
    }

    private float tireModifier() {
        if (type.tires == VehicleType.TireFamily.NONE) return 1;
        return SereneSeasonsCompat.getTireSeasonModifier(getTire().getSeasonType(), level());
    }

    /** Abstand der Achsen; Boot und Flugzeug drehen wie ein Fahrzeug mit gut halber Länge. */
    private double wheelbase() {
        VehicleDimensions d = type.dimensions;
        return d.wheelbase() > 0 ? d.wheelbase() : d.length() * (type.kind == VehicleType.Kind.AIR ? 0.9 : 0.6);
    }

    /** Höhe der Wasseroberfläche unter dem Rumpf, ohne Wasser ein sehr kleiner Wert. */
    private double waterLevel() {
        double highest = -1.0E6;
        if (type.kind != VehicleType.Kind.WATER) return highest;
        Vec3 r = Vec3.directionFromRotation(0, getYRot()).scale(type.dimensions.length() * 0.3);
        for (int i = -1; i <= 1; i++)
            for (int y = Mth.floor(getY()) + 1; y >= Mth.floor(getY()) - 1; y--) {
                BlockPos p = BlockPos.containing(getX() + r.x * i, y, getZ() + r.z * i);
                FluidState f = level().getFluidState(p);
                if (f.is(FluidTags.WATER)) {
                    highest = Math.max(highest, p.getY() + f.getHeight(level(), p));
                    break;
                }
            }
        return highest;
    }

    /** Verhindert, dass Server das Flugzeug für einen Schummler halten und den Piloten hinauswerfen. */
    @Override
    public boolean isNoGravity() {
        return type != null && type.kind == VehicleType.Kind.AIR || super.isNoGravity();
    }

    /** Räder und Lenkung für die Darstellung, aus der tatsächlichen Bewegung dieses Ticks. */
    private void animate(double dx, double dy, double dz, float dYaw) {
        Vec3 direction = Vec3.directionFromRotation(0, getYRot());
        float way = (float) (dx * direction.x + dz * direction.z);
        travelOld = travel;
        travel += way;
        steeringOld = steering;
        propellerOld = propeller;
        // Propeller laufen mit dem Motor und werden mit dem Tempo schneller
        if (isEngineOn() && getControllingPassenger() != null) propeller += 25 + Math.min(40, Math.abs(way) * 40);
        pitchOld = pitch;
        rollOld = roll;
        if (type.kind == VehicleType.Kind.AIR) {
            boolean up = !onGround() && Math.abs(way) > 0.2F;
            pitch = Mth.approach(pitch, up ? (float) Mth.clamp(Math.toDegrees(Math.atan2(dy, Math.abs(way))), -14, 14) : 0, 1.5F);
            roll = Mth.approach(roll, up ? Mth.clamp(-dYaw * 5, -18, 18) : 0, 1.5F);
        }
        if (!isControlledByLocalInstance()) {
            float target = steering;
            float max = type.handling.steeringAngle();
            if (Math.abs(way) > 0.01F)
                target = (float) Mth.clamp(-Math.toDegrees(Math.atan(Math.toRadians(dYaw) * wheelbase() / way)), -max, max);
            else if (getControllingPassenger() == null) target = 0;
            steering = Mth.approach(steering, target, 5F);
        }
    }

    private void followServer() {
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
        }
        if (lerpSteps > 0) {
            double x = getX() + (lerpX - getX()) / lerpSteps, y = getY() + (lerpY - getY()) / lerpSteps, z = getZ() + (lerpZ - getZ()) / lerpSteps;
            setYRot(getYRot() + (float) Mth.wrapDegrees(lerpYaw - getYRot()) / lerpSteps);
            lerpSteps--;
            setPos(x, y, z);
            setXRot(getXRot() + (float) (lerpPitch - getXRot()) / (lerpSteps + 1));
            setRot(getYRot(), getXRot());
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float xRot, int steps, boolean teleport) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpPitch = xRot;
        lerpSteps = 4;
    }

    /** Lenkeinschlag in Grad, positiv = links. */
    public float steering(float partial) { return Mth.lerp(partial, steeringOld, steering); }

    /** Zurückgelegter Weg in Blöcken, vorwärts positiv. */
    public float travel(float partial) { return Mth.lerp(partial, travelOld, travel); }

    /** Weg dieses Ticks, für Klang und Rauch auf jedem Client. */
    public float travelPerTick() { return travel - travelOld; }

    public float speed() { return speed; }

    /** Tempo über Grund in Blöcken pro Tick, auch auf dem Server, wo der Fahrer-Client rechnet. */
    public float groundSpeed() { return level().isClientSide ? Math.abs(travelPerTick()) : condition.movedLastTick(); }

    public float propeller(float partial) { return Mth.lerp(partial, propellerOld, propeller); }

    /** Nase hoch in Grad (Flugzeug oder Wheelie). */
    public float pitch(float partial) { return type.wheelie() > 0 ? -Mth.lerp(partial, xRotO, getXRot()) : Mth.lerp(partial, pitchOld, pitch); }

    /** Flugzeug: Schräglage in Grad, positiv = nach links. */
    public float roll(float partial) { return Mth.lerp(partial, rollOld, roll); }

    /** Fahrtrichtung der letzten Bewegung, auf dem Server aus der Position. */
    Vec3 getDeltaMovementDirection() {
        Vec3 d = new Vec3(getX() - xOld, 0, getZ() - zOld);
        return d.lengthSqr() > 1.0E-6 ? d.normalize() : Vec3.directionFromRotation(0, getYRot());
    }

    // ---------- Trefferflächen ----------

    private void placeParts() {
        for (int i = 0; i < parts.length; i++) {
            VehiclePart part = parts[i];
            VehicleDimensions.Box box = type.dimensions.hitbox().get(i);
            part.xo = part.xOld = part.getX();
            part.yo = part.yOld = part.getY();
            part.zo = part.zOld = part.getZ();
            part.setPos(toWorld(position(), getYRot(), box.x(), box.y(), box.z()));
        }
    }

    private static Vec3 toWorld(Vec3 origin, float yaw, double x, double y, double z) {
        return origin.add(new Vec3(x, y, z).yRot((float) Math.toRadians(180 - yaw)));
    }

    /**
     * Winziges Spiel an den Seiten. Drehen und Fahren prüfen dieselben Kästen: Steckt einer auch nur minimal in einem
     * Hindernis, würde Minecraft dieses Hindernis beim Fahren ignorieren.
     */
    private static final double SLACK = 1.0E-4;

    /** Alle Kästen der Hitbox an einer gedachten Stelle. */
    private List<AABB> boxes(Vec3 origin, float yaw) {
        List<AABB> list = new ArrayList<>(parts.length);
        for (VehicleDimensions.Box box : type.dimensions.hitbox()) {
            Vec3 m = toWorld(origin, yaw, box.x(), box.y(), box.z());
            double w = box.width() / 2 - SLACK;
            list.add(new AABB(m.x - w, m.y, m.z - w, m.x + w, m.y + box.height(), m.z + w));
        }
        return list;
    }

    /** Ist an dieser Stelle Platz? lift = so weit über dem Boden wird geprüft. */
    private boolean isFree(Vec3 origin, float yaw, double lift) { return isFree(origin, yaw, lift, 0); }

    /** tolerance: so tief darf ein Kasten seitlich drinstecken (gegen Rundungsfehler bei bloßer Berührung) */
    private boolean isFree(Vec3 origin, float yaw, double lift, double tolerance) {
        List<AABB> others = otherVehicles(getBoundingBoxForCulling().inflate(1.5));
        for (AABB k : boxes(origin, yaw)) {
            AABB p = new AABB(k.minX, k.minY + lift, k.minZ, k.maxX, Math.max(k.maxY, k.minY + lift + 0.1), k.maxZ).deflate(tolerance, 0.01, tolerance);
            if (level().getBlockCollisions(this, p).iterator().hasNext()) return false;
            for (AABB a : others) if (a.intersects(p)) return false;
        }
        return true;
    }

    /** Passt das Fahrzeug an seine jetzige Stelle, ohne in Blöcken, Fahrzeugen oder Lebewesen zu stecken? */
    public boolean hasRoom() {
        if (!isFree(position(), getYRot(), 0)) return false;
        for (AABB k : boxes(position(), getYRot()))
            if (!level().getEntities(this, k, e -> e instanceof VehiclePart || e instanceof LivingEntity).isEmpty()) return false;
        return true;
    }

    /** Steckt kein Teil in einem Block? */
    public boolean isNotStuck() { return isFree(position(), getYRot(), 0.01, 0.002); }

    /** Berührt die Hitbox diesen Bereich? */
    public boolean touches(AABB area) {
        for (AABB k : boxes(position(), getYRot())) if (k.intersects(area)) return true;
        return getBoundingBox().intersects(area);
    }

    /** Alle Fahrzeuge, deren Hitbox den Bereich berührt. */
    public static List<VehicleEntity> vehiclesIn(Level level, AABB area) {
        return level.getEntitiesOfClass(VehicleEntity.class, area.inflate(6), v -> !v.isRemoved() && v.touches(area));
    }

    /** Das Fahrzeug hinter einem getroffenen Entity (auch ein Teil der Hitbox), sonst null. */
    @Nullable
    public static VehicleEntity of(@Nullable Entity entity) {
        if (entity instanceof VehicleEntity vehicle) return vehicle;
        if (entity instanceof PartEntity<?> part && part.getParent() instanceof VehicleEntity vehicle) return vehicle;
        return null;
    }

    // ---------- Zusammenstoß mit Blöcken, mit der ganzen Hitbox statt nur der Mitte ----------

    /** Hitbox-Kästen fremder Fahrzeuge in der Nähe. */
    private List<AABB> otherVehicles(AABB area) {
        List<AABB> list = new ArrayList<>();
        for (Entity e : level().getEntities(this, area, e -> e instanceof VehiclePart p && p.getParent() != this && !p.getParent().isRemoved())) {
            // Nach oben verlängert, damit man nicht wie auf eine Stufe auf fremde Hauben fährt
            AABB k = e.getBoundingBox();
            list.add(getY() < k.maxY - 0.1 ? k.setMaxY(k.maxY + 2) : k);
        }
        return list;
    }

    private Vec3 limit(List<AABB> boxes, Vec3 way) {
        List<VoxelShape> obstacles = new ArrayList<>();
        for (AABB a : otherVehicles(getBoundingBoxForCulling().inflate(1.5))) obstacles.add(Shapes.create(a));
        // Jeder Kasten darf den Weg nur kürzen; wiederholt, bis der Weg für alle zugleich frei ist
        for (int i = 0; i < 6; i++) {
            Vec3 before = way;
            for (AABB k : boxes) if (way.lengthSqr() > 0) way = collideBoundingBox(this, way, k, level(), obstacles);
            if (way.distanceToSqr(before) < 1.0E-14) return way;
        }
        return new Vec3(0, way.y, 0);
    }

    private static List<AABB> shifted(List<AABB> boxes, Vec3 way) {
        List<AABB> list = new ArrayList<>(boxes.size());
        for (AABB k : boxes) list.add(k.move(way));
        return list;
    }

    @Override
    public void move(MoverType mover, Vec3 wish) {
        if (noPhysics || parts.length == 0) {
            super.move(mover, wish);
            return;
        }
        if (mover == MoverType.PLAYER) {
            // Der Server übernimmt die Bewegung, die der Client des Fahrers schon mit allen Hindernissen berechnet hat.
            // Nachrechnen mit der alten Drehung würde das Fahrzeug fälschlich zurücksetzen, mitten in andere hinein.
            if (!level().isClientSide && !acceptsDriverMove(wish)) return;
            setPos(position().add(wish));
            setOnGround(!level().noCollision(this, getBoundingBox().move(0, -0.05, 0)));
            return;
        }
        List<AABB> here = boxes(position(), getYRot());
        Vec3 way = limit(here, wish);
        boolean below = wish.y < 0 && way.y != wish.y;
        Vec3 flat = new Vec3(wish.x, 0, wish.z);
        if ((onGround() || below) && way.horizontalDistanceSqr() < flat.lengthSqr() - 1.0E-7) {
            // Stufe: anheben, vorfahren, wieder absetzen
            Vec3 up = limit(here, new Vec3(0, maxUpStep(), 0));
            List<AABB> raised = shifted(here, up);
            Vec3 ahead = limit(raised, flat);
            if (ahead.horizontalDistanceSqr() > way.horizontalDistanceSqr() + 1.0E-7) {
                Vec3 down = limit(shifted(raised, ahead), new Vec3(0, -up.y + Math.min(0, wish.y), 0));
                way = up.add(ahead).add(down);
                below = true;
            }
        }
        setPos(position().add(way));
        horizontalCollision = !Mth.equal(way.x, wish.x) || !Mth.equal(way.z, wish.z);
        verticalCollision = below || wish.y > 0 && way.y < wish.y;
        verticalCollisionBelow = below;
        minorHorizontalCollision = false;
        setOnGround(below);
        if (verticalCollision) setDeltaMovement(getDeltaMovement().multiply(1, 0, 1));
    }

    /** Dreht das Fahrzeug, aber nicht in eine Wand hinein. Eine niedrige Stufe wird dabei hinaufgefahren. */
    private void turn(float yaw) {
        double lift = maxUpStep() + 0.02;
        if (!isFree(position(), yaw, lift) && isFree(position(), getYRot(), lift, 0.002)) {
            // Beim Berühren etwas zurück oder zur Seite rutschen, damit man sich noch wegdrehen kann
            Vec3 r = Vec3.directionFromRotation(0, yaw), q = new Vec3(r.z, 0, -r.x);
            double v = speed >= 0 ? -1 : 1;
            for (double far : new double[]{0.06, 0.14})
                for (Vec3 to : new Vec3[]{q, q.scale(-1), r.scale(v), q.add(r.scale(v)), r.scale(v).subtract(q)}) {
                    Vec3 origin = position().add(to.scale(far));
                    if (isFree(origin, yaw, 0.02) && isFree(origin, getYRot(), 0.02)) {
                        setPos(origin);
                        setYRot(yaw);
                        return;
                    }
                }
            return;
        }
        if (!isFree(position(), yaw, 0.02) && isFree(position(), getYRot(), 0.02, 0.002) && isFree(position().add(0, maxUpStep(), 0), yaw, 0.02))
            setPos(getX(), getY() + limit(boxes(position(), getYRot()), new Vec3(0, maxUpStep(), 0)).y, getZ());
        setYRot(yaw);
    }

    /** Ein schleichender Spieler, der gegen ein führerloses Fahrzeug läuft, schiebt es. */
    private void pushBySneakingPlayers() {
        if (getControllingPassenger() != null || isLockedInWorkshop()) return;
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBoxForCulling(), p -> p.isShiftKeyDown() && p.getVehicle() != this)) {
            AABB reach = player.getBoundingBox().inflate(0.2, 0, 0.2);
            if (!touches(reach)) continue;
            Vec3 direction = Vec3.directionFromRotation(0, player.getYRot()).scale(0.1);
            move(MoverType.SELF, direction);
            return;
        }
    }

    @Override public boolean isMultipartEntity() { return parts != null && parts.length > 0; }
    @Override public PartEntity<?>[] getParts() { return parts; }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double edge = Math.max(type.dimensions.length(), type.dimensions.width()) / 2 + 0.5;
        return new AABB(getX() - edge, getY() - 0.5, getZ() - edge, getX() + edge, getY() + type.dimensions.height() + 1, getZ() + edge);
    }

    /** Stellt das Fahrzeug auf einen Stellplatz, in der ersten Richtung, in der es Platz hat. */
    public void parkAt(BlockPos position) {
        double x = position.getX() + 0.5, z = position.getZ() + 0.5;
        float yaw = Math.round(getYRot() / 90.0F) * 90.0F;
        for (float turned : new float[]{0, 180, 90, -90}) {
            moveTo(x, position.getY(), z, yaw + turned, 0);
            if (hasRoom()) break;
            moveTo(x, position.getY(), z, yaw, 0);
        }
        speed = 0;
        setDeltaMovement(Vec3.ZERO);
        teleportTo(getX(), getY(), getZ());
    }

    // ---------- Bedienung und Sitze ----------

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Kreativ: einen leeren Schlüssel an das Fahrzeug binden
        if (player.isSecondaryUseActive() && !isLocked() && player.getAbilities().instabuild
                && stack.is(ModItems.KEY.get()) && ItemKey.getVehicle(stack) == null) {
            if (!level().isClientSide) ItemKey.setVehicle(stack, getUUID());
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand == InteractionHand.MAIN_HAND && stack.is(ModItems.WAGON_JACK.get())) {
            if (player instanceof ServerPlayer serverPlayer) VehicleNetwork.openTireChange(serverPlayer, this);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand == InteractionHand.MAIN_HAND && stack.is(ModItems.LICENSE_PLATE.get())) {
            if (player instanceof ServerPlayer serverPlayer) swapPlate(serverPlayer, stack);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (player.isSecondaryUseActive()) {
            if (isLocked()) {
                if (level().isClientSide) player.displayClientMessage(Component.translatable("message.vehicle_locked"), true);
                return InteractionResult.PASS;
            }
            if (stack.getItem() instanceof ItemDieselCanister) {
                if (!level().isClientSide && ItemDieselCanister.fillCanister(stack, tank)) {
                    ModSounds.playSound(net.minecraft.sounds.SoundEvents.BREWING_STAND_BREW, level(), blockPosition(), null, SoundSource.BLOCKS);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (player instanceof ServerPlayer serverPlayer) openMenu(serverPlayer);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (player.getVehicle() == this) return InteractionResult.PASS;
        if (isLocked()) {
            if (level().isClientSide) player.displayClientMessage(Component.translatable("message.vehicle_locked"), true);
            return InteractionResult.CONSUME;
        }
        if (freeSeat() < 0) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    /** Mounts the plate in the player's hand on their own vehicle and hands them the old one. */
    private void swapPlate(ServerPlayer player, ItemStack held) {
        if (type.isStateVehicle() || !player.getUUID().equals(getOwnerId()) && !player.getAbilities().instabuild) {
            player.displayClientMessage(Component.translatable("message.license_plate.not_yours"), true);
            return;
        }
        ItemStack old = ItemLicensePlate.create(getPlate(), fakePlate);
        boolean fake = ItemLicensePlate.isFake(held);
        setPlate(ItemLicensePlate.numberOf(held, level().random));
        fakePlate = fake;
        held.shrink(1);
        if (!player.getInventory().add(old)) player.drop(old, false);
        player.displayClientMessage(Component.translatable("message.license_plate.mounted", getPlate()), true);
    }

    public void openMenu(ServerPlayer player) {
        MenuProvider provider = new SimpleMenuProvider((id, inventory, p) -> new VehicleMenu(id, inventory, this), getDisplayName());
        NetworkHooks.openScreen(player, provider, buf -> buf.writeVarInt(getId()));
    }

    /** Hupe; kostet Batterie und vertreibt Monster. */
    public void honk() {
        if (tickCount - lastHorn < 10 || getBattery() < VehicleConstants.MIN_BATTERY_FOR_HORN) return;
        lastHorn = tickCount;
        if (ModConfigHandler.VEHICLE_SERVER.useBattery.get()) setBattery(getBattery() - VehicleConstants.HORN_BATTERY_COST);
        ModSounds.playSound(ModSounds.VEHICLE_HORN.get(), level(), blockPosition(), null, SoundSource.MASTER, 1.0F, type.hornPitch());
        if (ModConfigHandler.VEHICLE_SERVER.hornFlee.get()) {
            double r = VehicleConstants.HORN_FLEE_RADIUS;
            for (var monster : level().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, getBoundingBox().inflate(r))) {
                Vec3 away = monster.position().subtract(position()).normalize().scale(VehicleConstants.FLEE_DISTANCE);
                monster.getNavigation().moveTo(monster.getX() + away.x, monster.getY(), monster.getZ() + away.z, VehicleConstants.FLEE_SPEED);
            }
        }
    }

    private int freeSeat() {
        CompoundTag tag = entityData.get(SEATS);
        for (int i = 0; i < type.dimensions.seats().size(); i++) if (tag.getInt("s" + i) == 0) return i;
        return -1;
    }

    private int seatOf(Entity passenger) {
        CompoundTag tag = entityData.get(SEATS);
        for (int i = 0; i < type.dimensions.seats().size(); i++) if (tag.getInt("s" + i) == passenger.getId()) return i;
        return -1;
    }

    private void occupy(int seat, int entityId) {
        CompoundTag tag = entityData.get(SEATS).copy();
        tag.putInt("s" + seat, entityId);
        entityData.set(SEATS, tag);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return freeSeat() >= 0;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!level().isClientSide) {
            int seat = freeSeat();
            if (seat >= 0) occupy(seat, passenger.getId());
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide) {
            int seat = seatOf(passenger);
            if (seat >= 0) occupy(seat, 0);
        }
    }

    /** Der Spieler auf dem Fahrersitz. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        for (Entity e : getPassengers()) if (e instanceof Player player && seatOf(e) == 0) return player;
        return null;
    }

    @Nullable
    public Player getDriver() {
        return getControllingPassenger() instanceof Player player ? player : null;
    }

    @Override
    public boolean canRiderInteract() {
        return true;
    }

    /** Punkt am Fahrzeug (Modellkoordinaten in Blöcken) in der Welt. */
    public Vec3 onVehicle(Vec3 s) {
        VehicleDimensions d = type.dimensions;
        if (type.wheelie() > 0 && getXRot() != 0) {
            // Beim Wheelie dreht alles mit um die Hinterachse
            double w = Math.toRadians(-getXRot()), y = s.y - d.wheelRadius(), z = s.z - d.rearAxle();
            s = new Vec3(s.x, d.wheelRadius() + y * Math.cos(w) - z * Math.sin(w), d.rearAxle() + y * Math.sin(w) + z * Math.cos(w));
        }
        return position().add(s.yRot((float) Math.toRadians(180 - getYRot())));
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (!hasPassenger(passenger)) return;
        int seat = seatOf(passenger);
        if (seat < 0) seat = Math.min(getPassengers().indexOf(passenger), type.dimensions.seats().size() - 1);
        Vec3 p = onVehicle(type.dimensions.seats().get(seat));
        move.accept(passenger, p.x, p.y - SEAT_DEPTH, p.z);
        float turned = Mth.wrapDegrees(getYRot() - yRotO);
        passenger.setYRot(passenger.getYRot() + turned);
        passenger.setYHeadRot(passenger.getYHeadRot() + turned);
        limitView(passenger);
    }

    private void limitView(Entity passenger) {
        passenger.setYBodyRot(getYRot());
        float off = Mth.wrapDegrees(passenger.getYRot() - getYRot()), allowed = Mth.clamp(off, -110F, 110F);
        passenger.yRotO += allowed - off;
        passenger.setYRot(passenger.getYRot() + allowed - off);
        passenger.setYHeadRot(passenger.getYRot());
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        limitView(passenger);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        // Auf der eigenen Seite aussteigen, sonst auf der anderen, sonst oben auf dem Fahrzeug
        Vec3 front = Vec3.directionFromRotation(0, getYRot());
        Vec3 leftSide = new Vec3(front.z, 0, -front.x);
        boolean leftFirst = passenger.position().subtract(position()).dot(leftSide) >= 0;
        double hull = type.dimensions.hitbox().stream().filter(k -> k.y() < 0.5).mapToDouble(k -> Math.abs(k.x()) + k.width() / 2).max().orElse(type.dimensions.width() / 2);
        double off = hull + passenger.getBbWidth() / 2 + 0.25;
        for (int s = 0; s < 2; s++) {
            Vec3 side = leftSide.scale((s == 0) == leftFirst ? off : -off);
            for (int dy : new int[]{0, 1, -1}) {
                Vec3 target = DismountHelper.findSafeDismountLocation(passenger.getType(), level(),
                        BlockPos.containing(getX() + side.x, getY() + dy + 0.1, getZ() + side.z), false);
                if (target != null) return new Vec3(getX() + side.x, target.y, getZ() + side.z);
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    // ---------- Schaden und Entfernen ----------

    /** Fahrzeuge lassen sich nicht abbauen; Explosionen und Geschosse beschädigen sie nur. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || isInvulnerableTo(source)) return false;
        if (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_PROJECTILE)) {
            // Eine Explosion trifft jeden Kasten der Hitbox einzeln, zählt aber nur einmal
            if (tickCount == lastDamageTick) return true;
            lastDamageTick = tickCount;
            condition.addDamage(Math.min(amount, 40) * 0.5F);
            markHurt();
            return true;
        }
        return false;
    }

    /** Nur Admin-Werkzeuge und Befehle entfernen Fahrzeuge; der Kofferraum-Inhalt fällt dann heraus. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy()) {
            TowingYardManager.releaseSpot(getUUID());
            VehiclePurchaseHandler.onVehicleDestroyed(getUUID());
            Containers.dropContents(level(), this, trunk);
        }
        super.remove(reason);
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(VehicleRegistry.item(type));
    }

    // Anklicken und Anstoßen läuft über die Kästen der Hitbox
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }
    // Zusammenstöße mit Fahrzeugen rechnet move() selbst; sonst setzt der Server bei Berührung zurück
    @Override public boolean canCollideWith(Entity other) { return false; }
    @Override protected MovementEmission getMovementEmission() { return MovementEmission.EVENTS; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean displayFireAnimation() { return false; }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER) return tankCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        tankCapability.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        tankCapability = LazyOptional.of(() -> tank);
    }

    // ---------- Werte ----------

    public VehicleCondition condition() { return condition; }
    public VehicleTank tank() { return tank; }
    public SimpleContainer trunk() { return trunk; }
    RandomSource random() { return random; }

    public float getDamage() { return entityData.get(DAMAGE); }
    void setDamageRaw(float damage) { entityData.set(DAMAGE, damage); }
    public boolean isEngineOn() { return entityData.get(ENGINE_ON); }
    void setEngineOn(boolean on) {
        // Ausrollen: der Server erlaubt nach dem Abstellen noch kurz Bewegung
        if (!on && isEngineOn()) engineStoppedAt = tickCount;
        entityData.set(ENGINE_ON, on);
    }
    public boolean isStarting() { return entityData.get(STARTING); }
    void setStarting(boolean starting) { entityData.set(STARTING, starting); }
    public int getBattery() { return entityData.get(BATTERY); }
    public void setBattery(int value) { entityData.set(BATTERY, Math.max(0, Math.min(MAX_BATTERY, value))); }
    public int getFuel() { return entityData.get(FUEL); }
    public void setFuel(int millibuckets) { entityData.set(FUEL, Math.max(0, millibuckets)); }
    public float getTemperature() { return entityData.get(TEMPERATURE); }
    public void setTemperature(float value) { entityData.set(TEMPERATURE, value); }
    public float getOil() { return entityData.get(OIL); }
    public void setOil(float value) { entityData.set(OIL, value); }
    public long getOdometer() { return level().isClientSide ? entityData.get(ODOMETER) : condition.getOdometer(); }
    void setOdometerSynced(long value) { entityData.set(ODOMETER, (int) Math.min(value, Integer.MAX_VALUE)); }

    /** A plate from the black market is mounted. */
    private boolean fakePlate;
    public boolean hasFakePlate() { return fakePlate; }
    public String getPlate() { return entityData.get(PLATE); }
    public void setPlate(String plate) { entityData.set(PLATE, plate); }

    @Nullable
    public UUID getOwnerId() { return entityData.get(OWNER).orElse(null); }
    public void setOwnerId(@Nullable UUID owner) { entityData.set(OWNER, Optional.ofNullable(owner)); }

    public boolean honkedRecently() { return tickCount - lastHorn < 40; }

    public boolean isLocked() { return entityData.get(LOCKED); }

    public void setLocked(boolean locked, boolean playSound) {
        if (playSound && !level().isClientSide) {
            ModSounds.playSound(locked ? ModSounds.VEHICLE_LOCK.get() : ModSounds.VEHICLE_UNLOCK.get(), level(), blockPosition(), null, SoundSource.MASTER, 1F);
        }
        entityData.set(LOCKED, locked);
    }

    /** 0 weiß, 1 schwarz, 2 rot, 3 blau, 4 gelb. */
    public int getPaintColor() { return entityData.get(PAINT); }
    public void setPaintColor(int color) {
        if (color >= 0 && color <= 4) entityData.set(PAINT, color);
    }

    public int getMotorLevel() { return entityData.get(MOTOR_LEVEL); }
    public void setMotorLevel(int level) { entityData.set(MOTOR_LEVEL, Math.max(1, Math.min(3, level))); }
    public int getTankLevel() { return entityData.get(TANK_LEVEL); }
    public void setTankLevel(int level) { entityData.set(TANK_LEVEL, Math.max(1, Math.min(3, level))); }

    public int getTankCapacity() {
        var config = ModConfigHandler.VEHICLE_SERVER;
        return switch (getTankLevel()) {
            case 2 -> config.tankMediumMaxFuel.get();
            case 3 -> config.tankLargeMaxFuel.get();
            default -> config.tankSmallMaxFuel.get();
        };
    }

    public TireType getTire() {
        int index = entityData.get(TIRE);
        return index >= 0 && index < TireType.values().length ? TireType.values()[index] : TireType.STANDARD;
    }

    public void setTire(TireType tire) { entityData.set(TIRE, tire.ordinal()); }

    public TireSeasonType getTireSeason() { return getTire().getSeasonType(); }

    public int getSummerTireSwaps() { return summerTireSwaps; }
    public void addSummerTireSwap() { summerTireSwaps++; }
    public int getWinterTireSwaps() { return winterTireSwaps; }
    public void addWinterTireSwap() { winterTireSwaps++; }
    /** Bis zu dieser Stufe kostet ein Reifenwechsel nur die Montage. */
    public int getPaidTireStage() { return Math.max(entityData.get(PAID_TIRE_STAGE), getTire().stage()); }
    public void setPaidTireStage(int stage) { entityData.set(PAID_TIRE_STAGE, Math.max(stage, entityData.get(PAID_TIRE_STAGE))); }

    public boolean isOnTowingYard() { return entityData.get(ON_TOWING_YARD); }
    public void setOnTowingYard(boolean on) { entityData.set(ON_TOWING_YARD, on); }

    /** Fahrzeug verlässt den Abschlepphof: normaler Betrieb, Stellplatz wird frei. */
    public void leaveTowingYard() {
        setOnTowingYard(false);
        if (!level().isClientSide) TowingYardManager.releaseSpot(getUUID());
    }

    public void lockInWorkshop(BlockPos position) {
        entityData.set(WORKSHOP_LOCKED, true);
        workshopPosition = position;
        setDeltaMovement(Vec3.ZERO);
        speed = 0;
    }

    public void unlockFromWorkshop() {
        entityData.set(WORKSHOP_LOCKED, false);
        workshopPosition = null;
    }

    public boolean isLockedInWorkshop() { return entityData.get(WORKSHOP_LOCKED); }

    public void setHomeSpawnPoint(BlockPos position) {
        homeSpawnPoint = position;
        spawnPointReleased = false;
    }

    private void releaseSpawnPointWhenGone() {
        if (homeSpawnPoint == null || spawnPointReleased) return;
        if (blockPosition().distSqr(homeSpawnPoint) > 25) {
            VehicleSpawnRegistry.releaseSpawnPoint(getUUID());
            VehicleSpawnRegistry.saveIfNeeded();
            spawnPointReleased = true;
        }
    }
}
