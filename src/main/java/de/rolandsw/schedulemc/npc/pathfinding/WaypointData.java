package de.rolandsw.schedulemc.npc.pathfinding;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Speichert das {@link WaypointNetwork} mit der Welt.
 */
public final class WaypointData extends SavedData {

    private static final String NAME = "schedulemc_waypoints";

    private WaypointNetwork network = new WaypointNetwork();

    public static WaypointData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(WaypointData::load, WaypointData::new, NAME);
    }

    public WaypointNetwork network() {
        return network;
    }

    public void replace(WaypointNetwork newNetwork) {
        network = newNetwork;
        setDirty();
    }

    static WaypointData load(CompoundTag tag) {
        WaypointData data = new WaypointData();
        long[] nodes = tag.getLongArray("Nodes");
        for (long node : nodes) {
            data.network.addNode(BlockPos.of(node));
        }
        int[] links = tag.getIntArray("Links");
        for (int i = 0; i + 1 < links.length; i += 2) {
            data.network.link(BlockPos.of(nodes[links[i]]), BlockPos.of(nodes[links[i + 1]]));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("Nodes", network.nodes().stream().mapToLong(BlockPos::asLong).toArray());
        it.unimi.dsi.fastutil.ints.IntArrayList links = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (int i = 0; i < network.nodes().size(); i++) {
            for (int other : network.linksOf(i)) {
                if (other > i) {
                    links.add(i);
                    links.add(other);
                }
            }
        }
        tag.putIntArray("Links", links.toIntArray());
        return tag;
    }
}
