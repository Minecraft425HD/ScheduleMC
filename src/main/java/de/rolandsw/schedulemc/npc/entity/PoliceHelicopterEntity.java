package de.rolandsw.schedulemc.npc.entity;

import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Police helicopter (placeholder until there is a real model): hovers above a wanted player with 4 or more stars.
 * As long as the player is under open sky, the police keep seeing them. Never saved with the world.
 */
public class PoliceHelicopterEntity extends Entity {

    public static final double HEIGHT = 20.0;
    private static final double SPEED = 1.0;
    private static final double SIGHT_RANGE = 48.0;
    private static final int ROTOR_TICKS = 6;

    private static final Map<UUID, PoliceHelicopterEntity> ACTIVE = new ConcurrentHashMap<>();

    private UUID target;

    public PoliceHelicopterEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    /** Sends one helicopter after the player, unless one is already on its way. */
    public static void dispatch(ServerPlayer player) {
        PoliceHelicopterEntity active = ACTIVE.get(player.getUUID());
        if (active != null && !active.isRemoved()) {
            return;
        }
        PoliceHelicopterEntity helicopter = NPCEntities.POLICE_HELICOPTER.get().create(player.level());
        if (helicopter == null) {
            return;
        }
        helicopter.target = player.getUUID();
        helicopter.setPos(player.getX() + 40, player.getY() + HEIGHT, player.getZ() + 40);
        if (player.level().addFreshEntity(helicopter)) {
            ACTIVE.put(player.getUUID(), helicopter);
        }
    }

    /** Can a helicopter see the player right now? */
    public static boolean watches(ServerPlayer player) {
        PoliceHelicopterEntity helicopter = ACTIVE.get(player.getUUID());
        return helicopter != null && !helicopter.isRemoved() && helicopter.level() == player.level()
                && helicopter.position().subtract(player.position()).horizontalDistance() < SIGHT_RANGE
                && player.level().canSeeSky(player.blockPosition().above());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        ServerPlayer player = target == null || level().getServer() == null ? null
                : level().getServer().getPlayerList().getPlayer(target);
        if (player == null || player.level() != level() || CrimeManager.getWantedLevel(target) < 4) {
            ACTIVE.remove(target, this);
            discard();
            return;
        }
        Vec3 goal = player.position().add(0, HEIGHT, 0);
        Vec3 way = goal.subtract(position());
        if (way.length() > SPEED) {
            way = way.normalize().scale(SPEED);
        }
        setPos(position().add(way));
        if (way.horizontalDistanceSqr() > 0.01) {
            setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90.0F);
        }
        if (tickCount % ROTOR_TICKS == 0) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 3.0F, 0.5F);
        }
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
