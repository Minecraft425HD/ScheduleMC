package de.rolandsw.schedulemc.npc.pathfinding;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * Custom PathNavigation für NPCs: Türen werden geöffnet, der Weg richtet sich nach {@link NPCNodeEvaluator}.
 */
public class NPCPathNavigation extends GroundPathNavigation {

    /** The default node budget is too small to find the way around a row of buildings. */
    public static final float NODE_BUDGET = 8.0F;
    /** A target that only drifts (fleeing, chasing) gets a new route at most this often. */
    private static final int MIN_SEARCH_TICKS = 10;
    private static final double SAME_TARGET = 4.0;
    /** A target that could not be reached is tried again after this time, or once the NPC has moved. */
    private static final int HOPELESS_TICKS = 60;
    private static final double MOVED = 2.0;
    /** Time all NPCs together may spend on searches in one tick before further ones are put off or cut short. */
    private static final long TICK_BUDGET_NANOS = 6_000_000L;
    /** Node budget after that: a partial route that already leads the right way and is completed later. */
    private static final float RUSHED_NODE_BUDGET = 1.0F;
    /**
     * NPCs placed by hand keep the follow range of 32. That is too short for the detours they walk to stay off roads
     * and foreign plots: the route was cut off and searched again and again. City NPCs have a wider range anyway.
     */
    private static final float MIN_SEARCH_RANGE = 64.0F;
    /** Node budget for a goal the full search did not reach: a partial route is enough until the NPC is closer. */
    private static final float RETRY_NODE_BUDGET = 2.0F;

    private static long budgetTick;
    private static long budgetSpent;

    private float nodeBudget;
    private long lastSearch;
    @Nullable
    private BlockPos lastGoal;
    private BlockPos lastStart = BlockPos.ZERO;
    private boolean lastReached = true;

    public NPCPathNavigation(Mob mob, Level level) {
        super(mob, level);
        this.setCanOpenDoors(true);
        this.setCanPassDoors(true);
        this.setCanFloat(true);
        this.setCanWalkOverFences(false);
        this.setMaxVisitedNodesMultiplier(NODE_BUDGET);
    }

    /**
     * A path search is the most expensive thing an NPC does. The current path is kept when a new search would
     * only repeat the last one; block changes still recompute it (that clears the path first).
     */
    @Override
    @Nullable
    protected Path createPath(Set<BlockPos> targets, int regionOffset, boolean offsetUpward, int reach, float range) {
        BlockPos goal = targets.size() == 1 ? targets.iterator().next() : null;
        long now = level.getGameTime();
        if (goal != null && lastGoal != null && path != null) {
            long since = now - lastSearch;
            if (since < MIN_SEARCH_TICKS && !path.isDone() && goal.closerThan(lastGoal, SAME_TARGET)) {
                return path;
            }
            if (!lastReached && since < HOPELESS_TICKS && goal.equals(lastGoal)
                && mob.blockPosition().closerThan(lastStart, MOVED)) {
                return path;
            }
        }
        boolean rushed = isBudgetSpent();
        // Many NPCs wanting a fresher route in the same tick: the rest keeps walking and gets it a little later
        if (rushed && path != null && !path.isDone()
            && goal != null && lastGoal != null && goal.closerThan(lastGoal, SAME_TARGET * 4)) {
            return path;
        }
        float wanted = nodeBudget;
        // only while the NPC moves: one that stands still needs the full search to get free again
        boolean retry = !lastReached && goal != null && goal.equals(lastGoal)
            && !mob.blockPosition().closerThan(lastStart, MOVED);
        if (rushed || retry) {
            super.setMaxVisitedNodesMultiplier(Math.min(wanted, rushed ? RUSHED_NODE_BUDGET : RETRY_NODE_BUDGET));
        }
        long start = System.nanoTime();
        Path found = super.createPath(targets, regionOffset, offsetUpward, reach, Math.max(range, MIN_SEARCH_RANGE));
        budgetSpent += System.nanoTime() - start;
        if (rushed || retry) {
            super.setMaxVisitedNodesMultiplier(wanted);
        }
        lastSearch = now;
        lastGoal = goal;
        lastStart = mob.blockPosition();
        // a cut short search says nothing about whether the goal can be reached
        lastReached = rushed || found != null && found.canReach();
        return found;
    }

    /** Vanilla searches again after block changes; that waits for the next tick if this one is full. */
    @Override
    public void recomputePath() {
        if (isBudgetSpent()) {
            hasDelayedRecomputation = true;
            return;
        }
        super.recomputePath();
    }

    @Override
    public boolean shouldRecomputePath(BlockPos changed) {
        // called for every changed collision shape, whether or not this NPC is walking
        PathTypeCache.invalidate(changed);
        return super.shouldRecomputePath(changed);
    }

    @Override
    public void setMaxVisitedNodesMultiplier(float multiplier) {
        nodeBudget = multiplier;
        super.setMaxVisitedNodesMultiplier(multiplier);
    }

    private boolean isBudgetSpent() {
        long now = level.getGameTime();
        if (now != budgetTick) {
            budgetTick = now;
            budgetSpent = 0;
        }
        return budgetSpent > TICK_BUDGET_NANOS;
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        this.nodeEvaluator = new NPCNodeEvaluator();
        this.nodeEvaluator.setCanPassDoors(true);
        return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
    }

    /**
     * Reload Config (kann von außen aufgerufen werden)
     */
    public static void reloadConfig() {
        NPCTerrain.reload();
    }
}
