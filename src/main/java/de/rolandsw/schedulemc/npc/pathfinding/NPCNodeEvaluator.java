package de.rolandsw.schedulemc.npc.pathfinding;

import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import it.unimi.dsi.fastutil.longs.Long2FloatMap;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.PartEntity;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Minecraft-Wegsuche mit eigenen Wegkosten: Gehwege zuerst, Fahrbahnen ungern, fremde Grundstücke nur,
 * wenn es nicht anders geht. Die Polizei läuft ohne diese Kosten.
 */
final class NPCNodeEvaluator extends WalkNodeEvaluator {

    private static final float PRIVATE_PLOT_COST = 8.0F;
    private static final double VEHICLE_RANGE = 64;

    private final Long2FloatMap costs = new Long2FloatOpenHashMap();
    private final Set<PlotRegion> ownPlots = new HashSet<>();
    /** Felder, die ein Fahrzeug belegt; dort läuft niemand hindurch. */
    private final LongOpenHashSet vehicleCells = new LongOpenHashSet();
    private boolean useTerrainCosts;

    @Override
    public void prepare(PathNavigationRegion region, Mob mob) {
        super.prepare(region, mob);
        costs.clear();
        ownPlots.clear();
        vehicleCells.clear();
        if (mob.level() instanceof ServerLevel server) addVehicles(server, mob);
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

    /** Vanilla sucht Wege ohne Rücksicht auf Fahrzeuge; NPCs liefen dann bis zum Aufgeben dagegen. */
    private void addVehicles(ServerLevel server, Mob mob) {
        AABB own = mob.getBoundingBox().inflate(0.5);
        double half = mob.getBbWidth() / 2;
        for (VehicleEntity vehicle : server.getEntities(EntityTypeTest.forClass(VehicleEntity.class),
                v -> v.distanceToSqr(mob) < VEHICLE_RANGE * VEHICLE_RANGE)) {
            for (PartEntity<?> part : vehicle.getParts()) {
                AABB box = part.getBoundingBox().inflate(half, 0, half);
                // Felder, in deren Mitte der NPC an das Teil stoßen würde
                for (int x = Mth.ceil(box.minX - 0.5); x <= Mth.floor(box.maxX - 0.5); x++) {
                    for (int z = Mth.ceil(box.minZ - 0.5); z <= Mth.floor(box.maxZ - 0.5); z++) {
                        for (int y = Mth.floor(box.minY); y <= Mth.floor(box.maxY - 0.01); y++) {
                            // wo der NPC schon steht, muss er herauskommen können
                            if (!own.intersects(x, y, z, x + 1, y + 1, z + 1)) vehicleCells.add(BlockPos.asLong(x, y, z));
                        }
                    }
                }
            }
        }
    }

    @Override
    public BlockPathTypes getBlockPathType(BlockGetter region, int x, int y, int z) {
        if (!vehicleCells.isEmpty() && vehicleCells.contains(BlockPos.asLong(x, y, z))) return BlockPathTypes.BLOCKED;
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
