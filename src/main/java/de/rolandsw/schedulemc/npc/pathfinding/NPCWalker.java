package de.rolandsw.schedulemc.npc.pathfinding;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Die gemeinsame Laufsteuerung aller Wege-Goals: plant die Route über das Wegpunktnetz, sucht den Pfad zum
 * nächsten Punkt neu und befreit NPCs, die nicht vorankommen (erst neu planen, dann ein Umweg).
 *
 * <p>Ein Goal ruft {@link #walkTo} in jedem seiner Ticks auf und {@link #stop} am Ende.</p>
 */
public final class NPCWalker {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int REPATH_TICKS = 100;
    /** Pause before a finished or failed path is searched again. */
    private static final int RETRY_TICKS = 20;
    private static final int STUCK_CHECK_TICKS = 200;
    private static final int DETOUR_TICKS = 300;
    private static final double MIN_PROGRESS = 1.5;
    private static final double WAYPOINT_REACHED = 2.5;
    private static final double TARGET_REACHED = 2.0;
    private static final double DETOUR_REACHED = 3.0;

    private final CustomNPCEntity npc;

    @Nullable
    private BlockPos target;
    private List<BlockPos> route = List.of();
    private int routeIndex;
    private long lastSearch;
    private boolean searchNow;

    private Vec3 lastPos = Vec3.ZERO;
    private long nextStuckCheck;
    private int stuckCount;
    @Nullable
    private BlockPos detour;
    private long detourUntil;

    public NPCWalker(CustomNPCEntity npc) {
        this.npc = npc;
    }

    public void walkTo(BlockPos destination, double speed) {
        // A knocked out NPC is held in place anyway: every search for it would be wasted
        if (npc.getPersistentData().getBoolean("IsKnockedOut")) {
            target = null;
            return;
        }
        long now = npc.level().getGameTime();
        if (!destination.equals(target)) {
            target = destination.immutable();
            detour = null;
            stuckCount = 0;
            plan(target);
            restartStuckCheck(now);
        }
        if (isNear(target, TARGET_REACHED)) {
            return;
        }
        if (detour != null && (now >= detourUntil || isNear(detour, DETOUR_REACHED))) {
            detour = null;
            plan(target);
            restartStuckCheck(now);
        }
        checkStuck(now);

        while (routeIndex < route.size() - 1 && isNear(route.get(routeIndex), WAYPOINT_REACHED)) {
            routeIndex++;
            searchNow = true;
        }
        long sinceSearch = now - lastSearch;
        if (searchNow || sinceSearch >= REPATH_TICKS
            || (npc.getNavigation().isDone() && sinceSearch >= RETRY_TICKS)) {
            searchNow = false;
            lastSearch = now;
            BlockPos next = route.get(routeIndex);
            npc.getNavigation().moveTo(next.getX() + 0.5, next.getY(), next.getZ() + 0.5, speed);
        }
    }

    public void stop() {
        target = null;
        detour = null;
        route = List.of();
        npc.getNavigation().stop();
    }

    private void plan(BlockPos destination) {
        route = npc.level() instanceof ServerLevel level
            ? WaypointData.get(level).network().route(npc.blockPosition(), destination)
            : List.of(destination);
        routeIndex = 0;
        searchNow = true;
    }

    private void restartStuckCheck(long now) {
        lastPos = npc.position();
        nextStuckCheck = now + STUCK_CHECK_TICKS;
    }

    private void checkStuck(long now) {
        if (now < nextStuckCheck) {
            return;
        }
        if (npc.position().distanceTo(lastPos) >= MIN_PROGRESS) {
            stuckCount = 0;
        } else {
            stuckCount++;
            logStuck();
            BlockPos goal = detour != null ? target : null;
            if (goal == null && stuckCount > 1) {
                goal = pickDetour();
                if (goal != null) {
                    detour = goal;
                    detourUntil = now + DETOUR_TICKS;
                }
            } else {
                detour = null;
            }
            plan(detour != null ? detour : target);
        }
        restartStuckCheck(now);
    }

    /** Written to the log so that places where NPCs hang can be found and fixed. */
    private void logStuck() {
        Path path = npc.getNavigation().getPath();
        LOGGER.info("NPC {} makes no progress at {} (target {}, next point {}, path {}, attempt {})",
            npc.getNpcName(), npc.blockPosition().toShortString(), target == null ? "-" : target.toShortString(),
            route.isEmpty() ? "-" : route.get(routeIndex).toShortString(),
            path == null ? "none" : (path.canReach() ? "complete" : "partial") + " to "
                + (path.getEndNode() == null ? "-" : path.getEndNode().asBlockPos().toShortString()),
            stuckCount);
    }

    private boolean isNear(BlockPos pos, double distance) {
        return npc.position().distanceTo(Vec3.atBottomCenterOf(pos)) <= distance;
    }

    @Nullable
    private BlockPos pickDetour() {
        List<BlockPos> spots = npc.getNpcData().getLocationData().getLeisureLocations().stream()
            .filter(spot -> !spot.closerThan(npc.blockPosition(), DETOUR_REACHED * 2))
            .toList();
        if (!spots.isEmpty()) {
            return spots.get(ThreadLocalRandom.current().nextInt(spots.size()));
        }
        Vec3 random = DefaultRandomPos.getPos(npc, 12, 3);
        return random == null ? null : BlockPos.containing(random);
    }
}
