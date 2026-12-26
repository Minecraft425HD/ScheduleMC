package de.rolandsw.schedulemc.traffic;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.TransactionType;
import de.rolandsw.schedulemc.npc.crime.prison.PrisonManager;
import de.rolandsw.schedulemc.npc.life.witness.CrimeReporter;
import de.rolandsw.schedulemc.npc.life.witness.CrimeType;
import de.rolandsw.schedulemc.util.EventHelper;
import de.rolandsw.schedulemc.util.MoneyText;
import de.rolandsw.schedulemc.util.StoredText;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The speed cameras of a world and the offences of the drivers. A driver passing a camera faster than the speed limit
 * pays a fine; every tenth offence also means a minute in jail. Positions and offence counts are saved with the world.
 */
@Mod.EventBusSubscriber
public final class SpeedCameras extends SavedData {

    private static final String NAME = "schedulemc_speed_cameras";
    /** The speed is measured over this many ticks. */
    private static final int SAMPLE_TICKS = 5;
    /** Faster than any vehicle: a teleport, not driving. */
    private static final double TELEPORT_SPEED = 3.0;
    private static final long FLASH_COOLDOWN_TICKS = 100;

    private static final Map<UUID, Vec3> lastPositions = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> lastFlash = new ConcurrentHashMap<>();

    private final Set<BlockPos> cameras = new HashSet<>();
    private final Map<UUID, Integer> offences = new HashMap<>();

    private SpeedCameras() {
    }

    private static SpeedCameras get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(SpeedCameras::load, SpeedCameras::new, NAME);
    }

    public static boolean hasCameraNear(ServerLevel level, BlockPos pos) {
        ChunkPos chunk = new ChunkPos(pos);
        return get(level).cameras.stream().anyMatch(other -> {
            ChunkPos there = new ChunkPos(other);
            return SpeedRules.tooClose(chunk.x, chunk.z, there.x, there.z);
        });
    }

    static void add(ServerLevel level, BlockPos pos) {
        SpeedCameras data = get(level);
        data.cameras.add(pos.immutable());
        data.setDirty();
    }

    static void remove(ServerLevel level, BlockPos pos) {
        SpeedCameras data = get(level);
        if (data.cameras.remove(pos)) {
            data.setDirty();
        }
    }

    public static int offences(ServerLevel level, UUID player) {
        return get(level).offences.getOrDefault(player, 0);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        EventHelper.handleServerTickEnd(event, SpeedCameras::tick);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        lastPositions.remove(event.getEntity().getUUID());
        lastFlash.remove(event.getEntity().getUUID());
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % SAMPLE_TICKS != 0 || !ModConfigHandler.COMMON.POLICE_TRAFFIC_VIOLATIONS_ENABLED.get()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            VehicleEntity vehicle = VehicleEntity.of(player.getVehicle());
            if (vehicle == null || player.getVehicle().getControllingPassenger() != player) {
                lastPositions.remove(player.getUUID());
                continue;
            }
            Vec3 previous = lastPositions.put(player.getUUID(), player.position());
            if (previous == null) {
                continue;
            }
            double speed = player.position().subtract(previous).horizontalDistance() / SAMPLE_TICKS;
            if (speed < TELEPORT_SPEED && SpeedRules.speeding(speed, ModConfigHandler.COMMON.POLICE_SPEED_LIMIT_DEFAULT.get())) {
                measure(player.serverLevel(), player, speed);
            }
        }
    }

    private static void measure(ServerLevel level, ServerPlayer player, double speed) {
        long now = level.getGameTime();
        if (now - lastFlash.getOrDefault(player.getUUID(), -FLASH_COOLDOWN_TICKS) < FLASH_COOLDOWN_TICKS) {
            return;
        }
        SpeedCameras data = get(level);
        for (BlockPos camera : data.cameras) {
            if (camera.closerToCenterThan(player.position(), SpeedRules.RANGE)) {
                lastFlash.put(player.getUUID(), now);
                data.punish(level, player, camera, speed);
                return;
            }
        }
    }

    private void punish(ServerLevel level, ServerPlayer player, BlockPos camera, double speed) {
        int offence = offences.merge(player.getUUID(), 1, Integer::sum);
        setDirty();
        double fine = CrimeType.TRAFFIC_VIOLATION.getFine();
        EconomyManager.charge(player.getUUID(), fine, TransactionType.OTHER, StoredText.of("transaction.speeding"));
        CrimeReporter.commitKnown(player, CrimeType.TRAFFIC_VIOLATION, camera, null, 0);

        level.sendParticles(ParticleTypes.FLASH, camera.getX() + 0.5, camera.getY() + 1.0, camera.getZ() + 0.5, 1, 0, 0, 0, 0);
        level.playSound(null, camera, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 1.0F, 1.8F);
        player.sendSystemMessage(Component.translatable("message.speed_camera.flashed", SpeedRules.kmh(speed),
                SpeedRules.kmh(ModConfigHandler.COMMON.POLICE_SPEED_LIMIT_DEFAULT.get()), MoneyText.of(fine, 0),
                offence % SpeedRules.OFFENCES_PER_JAIL == 0 ? SpeedRules.OFFENCES_PER_JAIL : offence % SpeedRules.OFFENCES_PER_JAIL,
                SpeedRules.OFFENCES_PER_JAIL));

        if (SpeedRules.jailed(offence)) {
            player.stopRiding();
            PrisonManager.getInstance().imprisonPlayer(player, 1, SpeedRules.JAIL_SECONDS, fine * SpeedRules.OFFENCES_PER_JAIL);
        }
    }

    private static SpeedCameras load(CompoundTag tag) {
        SpeedCameras data = new SpeedCameras();
        for (long pos : tag.getLongArray("Cameras")) {
            data.cameras.add(BlockPos.of(pos));
        }
        for (Tag entry : tag.getList("Offences", Tag.TAG_COMPOUND)) {
            CompoundTag offence = (CompoundTag) entry;
            data.offences.put(offence.getUUID("Player"), offence.getInt("Count"));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("Cameras", cameras.stream().mapToLong(BlockPos::asLong).toArray());
        ListTag list = new ListTag();
        offences.forEach((player, count) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", player);
            entry.putInt("Count", count);
            list.add(entry);
        });
        tag.put("Offences", list);
        return tag;
    }
}
