package de.rolandsw.schedulemc.npc.pathfinding;

import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import it.unimi.dsi.fastutil.longs.Long2FloatMap;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Minecraft-Wegsuche mit eigenen Wegkosten: Gehwege zuerst, Fahrbahnen ungern, fremde Grundstücke nur,
 * wenn es nicht anders geht. Die Polizei läuft ohne diese Kosten.
 */
final class NPCNodeEvaluator extends WalkNodeEvaluator {

    private static final float PRIVATE_PLOT_COST = 8.0F;

    private final Long2FloatMap costs = new Long2FloatOpenHashMap();
    private final Set<PlotRegion> ownPlots = new HashSet<>();
    private boolean useTerrainCosts;

    @Override
    public void prepare(PathNavigationRegion region, Mob mob) {
        super.prepare(region, mob);
        costs.clear();
        ownPlots.clear();
        useTerrainCosts = mob instanceof CustomNPCEntity npc && npc.getNpcData().getNpcType() != NPCType.POLICE;
        if (useTerrainCosts) {
            CustomNPCEntity npc = (CustomNPCEntity) mob;
            addOwnPlot(npc.getNpcData().getLocationData().getHomeLocation());
            addOwnPlot(npc.getNpcData().getLocationData().getWorkLocation());
        }
    }

    private void addOwnPlot(@Nullable BlockPos pos) {
        PlotRegion plot = pos == null ? null : PlotManager.getPlotAt(pos);
        if (plot != null) {
            ownPlots.add(plot);
        }
    }

    @Override
    public BlockPathTypes getBlockPathType(BlockGetter region, int x, int y, int z) {
        // outside of a search there is no mob to take the world from
        return mob == null ? super.getBlockPathType(region, x, y, z) : PathTypeCache.get(mob.level(), region, x, y, z);
    }

    @Override
    @Nullable
    protected Node findAcceptedNode(int x, int y, int z, int verticalDeltaLimit, double nodeFloorLevel,
                                    Direction direction, BlockPathTypes pathType) {
        Node node = super.findAcceptedNode(x, y, z, verticalDeltaLimit, nodeFloorLevel, direction, pathType);
        if (useTerrainCosts && node != null && node.costMalus >= 0.0F) {
            // max() keeps this idempotent: the same node is handed out several times per search
            node.costMalus = Math.max(node.costMalus, extraCost(node.asBlockPos()));
        }
        return node;
    }

    private float extraCost(BlockPos pos) {
        long key = pos.asLong();
        if (costs.containsKey(key)) {
            return costs.get(key);
        }
        float cost = NPCTerrain.cost(level, pos);
        PlotRegion plot = PlotManager.getPlotAt(pos);
        if (plot != null && !plot.isPublic() && !ownPlots.contains(plot)) {
            cost += PRIVATE_PLOT_COST;
        }
        costs.put(key, cost);
        return cost;
    }
}
