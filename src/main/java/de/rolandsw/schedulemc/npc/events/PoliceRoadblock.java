package de.rolandsw.schedulemc.npc.events;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.driving.LevelRoads;
import de.rolandsw.schedulemc.npc.driving.RoadPathfinder;
import de.rolandsw.schedulemc.util.EventHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Road blocks ahead of a player who flees in a vehicle while police cars chase them: a row of walls across the road,
 * at most one per chunk. They disappear after a while, on arrest, when the player is no longer wanted and when the
 * server stops. The placed blocks are saved with the world, so none stay behind after a crash.
 */
@Mod.EventBusSubscriber
public final class PoliceRoadblock {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int SAMPLE_TICKS = 20;
    /** Blocks the player must cover within a second to count as fleeing. */
    private static final double FLEE_SPEED = 4.0;
    private static final int MIN_STARS = 2;
    private static final int AHEAD = 48;
    private static final int HALF_WIDTH = 8;
    private static final int BUILD_COOLDOWN_TICKS = 160;
    private static final int NODE_BUDGET = 3000;
    /** No block appears this close to a player. */
    private static final double CLEARANCE = 16.0;

    private static final Map<UUID, Vec3> lastPositions = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> lastBuilt = new ConcurrentHashMap<>();

    private PoliceRoadblock() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        EventHelper.handleServerTickEnd(event, PoliceRoadblock::tick);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            Store.get(level).removeIf(level, block -> true);
        }
        lastPositions.clear();
        lastBuilt.clear();
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % SAMPLE_TICKS != 0) {
            return;
        }
        ServerLevel level = server.overworld();
        long now = level.getGameTime();
        Store.get(level).removeIf(level, block -> now >= block.expires || CrimeManager.getWantedLevel(block.player) <= 0);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            Vec3 previous = lastPositions.put(id, player.position());
            if (previous == null || player.getVehicle() == null || player.level() != level
                    || !ModConfigHandler.COMMON.POLICE_ROADBLOCK_ENABLED.get()
                    || CrimeManager.getWantedLevel(id) < MIN_STARS || !PoliceCarPursuit.isChased(id)) {
                continue;
            }
            Vec3 moved = player.position().subtract(previous).multiply(1, 0, 1);
            if (moved.length() < FLEE_SPEED || now - lastBuilt.getOrDefault(id, -10000L) < BUILD_COOLDOWN_TICKS) {
                continue;
            }
            if (build(level, player, moved.normalize())) {
                lastBuilt.put(id, now);
            }
        }
    }

    /** Puts a road block on the road ahead of the player, in the direction they are driving. */
    static boolean build(ServerLevel level, ServerPlayer player, Vec3 heading) {
        Store store = Store.get(level);
        if (store.count(player.getUUID()) >= ModConfigHandler.COMMON.POLICE_MAX_ROADBLOCKS.get()) {
            return false;
        }
        LevelRoads roads = new LevelRoads(level);
        BlockPos goal = BlockPos.containing(player.position().add(heading.scale(AHEAD)));
        List<BlockPos> path = RoadPathfinder.find(roads, player.blockPosition(), goal, NODE_BUDGET);
        if (path.size() < AHEAD / 2) {
            return false;
        }
        int index = path.size() - 2;
        BlockPos center = path.get(index);
        if (store.hasChunk(new ChunkPos(center))) {
            return false;
        }
        // across the road: at right angles to the last stretch of the route
        BlockPos back = path.get(Math.max(0, index - 6));
        boolean alongX = Math.abs(center.getX() - back.getX()) >= Math.abs(center.getZ() - back.getZ());
        List<BlockPos> line = new ArrayList<>();
        line.add(center);
        for (int side : new int[]{1, -1}) {
            int y = center.getY();
            for (int i = 1; i <= HALF_WIDTH; i++) {
                int x = center.getX() + (alongX ? 0 : side * i);
                int z = center.getZ() + (alongX ? side * i : 0);
                y = roads.surface(x, y, z);
                if (y == RoadPathfinder.NONE) {
                    break;
                }
                line.add(new BlockPos(x, y, z));
            }
        }
        for (BlockPos pos : line) {
            boolean occupied = !level.getBlockState(pos).isAir()
                    || !level.getEntities(null, new AABB(pos).inflate(0.5)).isEmpty()
                    || level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), CLEARANCE, false) != null;
            if (occupied) {
                return false;
            }
        }
        long expires = level.getGameTime() + ModConfigHandler.COMMON.POLICE_ROADBLOCK_DURATION_SECONDS.get() * 20L;
        for (BlockPos pos : line) {
            store.place(level, pos, (pos.getX() + pos.getZ()) % 2 == 0 ? Blocks.RED_NETHER_BRICK_WALL : Blocks.DIORITE_WALL,
                    player.getUUID(), expires);
        }
        PoliceRadio.send(player, "event.radio.roadblock");
        LOGGER.info("[ROADBLOCK] Built at {} ({} blocks)", center.toShortString(), line.size());
        return true;
    }

    public static void removeAllForPlayer(ServerLevel level, UUID player) {
        Store.get(level).removeIf(level, block -> block.player.equals(player));
        lastPositions.remove(player);
        lastBuilt.remove(player);
    }

    public static int getActiveCount(ServerLevel level, UUID player) {
        return Store.get(level).count(player);
    }

    private record Placed(BlockPos pos, UUID player, long expires) {
    }

    private static final class Store extends SavedData {
        private static final String NAME = "schedulemc_roadblocks";
        private final List<Placed> blocks = new ArrayList<>();

        private static Store get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Store::load, Store::new, NAME);
        }

        private static Store load(CompoundTag tag) {
            Store store = new Store();
            for (Tag entry : tag.getList("Blocks", Tag.TAG_COMPOUND)) {
                CompoundTag block = (CompoundTag) entry;
                store.blocks.add(new Placed(BlockPos.of(block.getLong("Pos")), block.getUUID("Player"), block.getLong("Expires")));
            }
            return store;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            for (Placed block : blocks) {
                CompoundTag entry = new CompoundTag();
                entry.putLong("Pos", block.pos.asLong());
                entry.putUUID("Player", block.player);
                entry.putLong("Expires", block.expires);
                list.add(entry);
            }
            tag.put("Blocks", list);
            return tag;
        }

        private void place(ServerLevel level, BlockPos pos, Block block, UUID player, long expires) {
            level.setBlock(pos, Block.updateFromNeighbourShapes(block.defaultBlockState(), level, pos), Block.UPDATE_ALL);
            blocks.add(new Placed(pos.immutable(), player, expires));
            setDirty();
        }

        private void removeIf(ServerLevel level, java.util.function.Predicate<Placed> done) {
            boolean changed = blocks.removeIf(block -> {
                if (!done.test(block)) {
                    return false;
                }
                var state = level.getBlockState(block.pos);
                if (state.is(Blocks.RED_NETHER_BRICK_WALL) || state.is(Blocks.DIORITE_WALL)) {
                    level.setBlock(block.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
                return true;
            });
            if (changed) {
                setDirty();
            }
        }

        private int count(UUID player) {
            return (int) blocks.stream().filter(b -> b.player.equals(player)).map(b -> b.expires).distinct().count();
        }

        private boolean hasChunk(ChunkPos chunk) {
            return blocks.stream().anyMatch(b -> new ChunkPos(b.pos).equals(chunk));
        }
    }
}
