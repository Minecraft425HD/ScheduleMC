package de.rolandsw.schedulemc.npc.pathfinding;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathFinder;

/**
 * Custom PathNavigation für NPCs: Türen werden geöffnet, der Weg richtet sich nach {@link NPCNodeEvaluator}.
 */
public class NPCPathNavigation extends GroundPathNavigation {

    public NPCPathNavigation(Mob mob, Level level) {
        super(mob, level);
        this.setCanOpenDoors(true);
        this.setCanPassDoors(true);
        this.setCanFloat(true);
        this.setCanWalkOverFences(false);
        // The default node budget is too small to find the way around a row of buildings
        this.setMaxVisitedNodesMultiplier(8.0F);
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
