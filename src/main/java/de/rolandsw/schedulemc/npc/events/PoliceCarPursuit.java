package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.driving.LevelRoads;
import de.rolandsw.schedulemc.npc.driving.RoadPathfinder;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.util.EventHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Police chase a wanted player who flees in a vehicle: the officer gets into a police car, drives along the roads
 * with siren and blue light, and gets out once close enough to arrest.
 */
@Mod.EventBusSubscriber
public final class PoliceCarPursuit {

    /** Speed of normal traffic; police drive this times the configured factor (default 1.3). */
    private static final double BLOCKS_PER_TICK = 0.6;
    private static final int REPATH_TICKS = 30;
    private static final int NODE_BUDGET = 3000;
    private static final int MAX_CARS_PER_PLAYER = 3;
    /** Closer than this the officer leaves the car once the player has stopped or is on foot. */
    private static final double EXIT_DISTANCE = 6.0;
    private static final double MIN_START_DISTANCE = 8.0;
    private static final double LOSE_DISTANCE = 200.0;
    private static final int SIREN_TICKS = 10;

    private static final class Chase {
        private final CustomNPCEntity officer;
        private final UUID target;
        private List<BlockPos> path = new ArrayList<>();
        private int index;
        private int age;

        private Chase(CustomNPCEntity officer, UUID target) {
            this.officer = officer;
            this.target = target;
        }
    }

    private static final Map<UUID, Chase> CHASES = new ConcurrentHashMap<>();

    private PoliceCarPursuit() {
    }

    /** The officer takes a car if the player sits in a vehicle and there is a road to follow. */
    public static boolean start(CustomNPCEntity officer, ServerPlayer target) {
        if (CHASES.containsKey(officer.getUUID())) {
            return true;
        }
        if (!ModConfigHandler.COMMON.POLICE_VEHICLE_PURSUIT_ENABLED.get()
                || target.getVehicle() == null || officer.distanceTo(target) < MIN_START_DISTANCE
                || officer.getPersistentData().getBoolean("IsKnockedOut")) {
            return false;
        }
        UUID targetId = target.getUUID();
        if (CHASES.values().stream().filter(c -> c.target.equals(targetId)).count() >= MAX_CARS_PER_PLAYER) {
            return false;
        }
        Chase chase = new Chase(officer, targetId);
        if (!repath(chase, target)) {
            return false;
        }
        CHASES.put(officer.getUUID(), chase);
        officer.getNavigation().stop();
        officer.setDriving(true);
        officer.setSirenActive(ModConfigHandler.COMMON.POLICE_SIREN_ENABLED.get());
        return true;
    }

    public static boolean isChasing(UUID officer) {
        return CHASES.containsKey(officer);
    }

    /** Is at least one police car after this player? */
    public static boolean isChased(UUID player) {
        return CHASES.values().stream().anyMatch(c -> c.target.equals(player));
    }

    public static void stop(CustomNPCEntity officer) {
        if (CHASES.remove(officer.getUUID()) != null) {
            leaveCar(officer);
        }
    }

    private static void leaveCar(CustomNPCEntity officer) {
        officer.setDriving(false);
        officer.setSirenActive(false);
    }

    private static boolean repath(Chase chase, ServerPlayer target) {
        List<BlockPos> path = RoadPathfinder.find(new LevelRoads(chase.officer.level()),
                chase.officer.blockPosition(), target.blockPosition(), NODE_BUDGET);
        if (path.size() < 3) {
            return false;
        }
        chase.path = path;
        chase.index = 0;
        return true;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        EventHelper.handleServerTickEnd(event, PoliceCarPursuit::tick);
    }

    private static void tick(MinecraftServer server) {
        for (Iterator<Chase> it = CHASES.values().iterator(); it.hasNext(); ) {
            Chase chase = it.next();
            if (!drive(server, chase)) {
                leaveCar(chase.officer);
                it.remove();
            }
        }
    }

    private static boolean drive(MinecraftServer server, Chase chase) {
        CustomNPCEntity officer = chase.officer;
        ServerPlayer target = server.getPlayerList().getPlayer(chase.target);
        if (officer.isRemoved() || !officer.isAlive() || officer.getPersistentData().getBoolean("IsKnockedOut")
                || target == null || target.level() != officer.level()
                || CrimeManager.getWantedLevel(chase.target) <= 0) {
            return false;
        }
        double distance = officer.distanceTo(target);
        Entity vehicle = target.getVehicle();
        boolean targetStopped = vehicle == null || vehicle.getDeltaMovement().horizontalDistanceSqr() < 0.01;
        if (distance > LOSE_DISTANCE || distance < EXIT_DISTANCE && targetStopped
                || WantedVehicle.unrecognised(target, distance)) {
            return false;
        }
        chase.age++;
        if (chase.age % REPATH_TICKS == 0 && !repath(chase, target) && chase.index >= chase.path.size() - 1) {
            return false;
        }
        advance(chase);
        // the end of the road, and the player is not on it: continue on foot
        if (chase.index >= chase.path.size() - 1 && vehicle == null) {
            return false;
        }
        if (officer.isSirenActive() && chase.age % SIREN_TICKS == 0) {
            float pitch = chase.age / SIREN_TICKS % 2 == 0 ? 0.9F : 1.2F;
            float volume = ModConfigHandler.COMMON.POLICE_SIREN_SOUND_RADIUS.get() / 16.0F;
            officer.level().playSound(null, officer.getX(), officer.getY(), officer.getZ(),
                    SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.HOSTILE, volume, pitch);
        }
        return true;
    }

    private static void advance(Chase chase) {
        CustomNPCEntity officer = chase.officer;
        Vec3 position = officer.position();
        double left = BLOCKS_PER_TICK * ModConfigHandler.COMMON.POLICE_VEHICLE_SPEED_MULTIPLIER.get();
        while (left > 0 && chase.index < chase.path.size() - 1) {
            Vec3 next = Vec3.atBottomCenterOf(chase.path.get(chase.index + 1));
            double step = position.distanceTo(next);
            if (step <= left) {
                position = next;
                left -= step;
                chase.index++;
            } else {
                position = position.add(next.subtract(position).scale(left / step));
                left = 0;
            }
        }
        // look a few blocks ahead so the car does not jitter between straight and diagonal steps
        Vec3 ahead = Vec3.atBottomCenterOf(chase.path.get(Math.min(chase.index + 4, chase.path.size() - 1)));
        if (ahead.distanceToSqr(position) > 0.25) {
            float yaw = (float) (Mth.atan2(ahead.z - position.z, ahead.x - position.x) * Mth.RAD_TO_DEG) - 90.0F;
            officer.setYRot(yaw);
            officer.setYHeadRot(yaw);
            officer.setVehicleYaw(yaw);
        }
        officer.setPos(position.x, position.y, position.z);
        officer.setDeltaMovement(Vec3.ZERO);
    }
}
