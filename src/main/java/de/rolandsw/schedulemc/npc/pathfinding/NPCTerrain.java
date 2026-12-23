package de.rolandsw.schedulemc.npc.pathfinding;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Wie gern ein NPC über einen Untergrund läuft: bevorzugte Blöcke (Gehwege) kosten nichts, sonstiger Boden
 * etwas, Fahrbahnen viel. Die Kosten kommen bei der Wegsuche auf jeden Block des Wegs obendrauf.
 */
public final class NPCTerrain {

    private static final Logger LOGGER = LogUtils.getLogger();

    static final float PREFERRED_COST = 0.0F;
    static final float GROUND_COST = 2.0F;
    static final float ROAD_COST = 6.0F;

    private static volatile Set<Block> preferred;
    private static volatile Set<Block> roads;

    private NPCTerrain() {
    }

    /** Extra cost of walking at {@code feet}, judged by the block underneath. */
    static float cost(BlockGetter level, BlockPos feet) {
        if (preferred == null && !load()) {
            return PREFERRED_COST;
        }
        Block ground = level.getBlockState(feet.below()).getBlock();
        if (roads.contains(ground)) {
            return ROAD_COST;
        }
        return preferred.contains(ground) ? PREFERRED_COST : GROUND_COST;
    }

    /** True if an NPC likes to stand here (sidewalk or path). */
    public static boolean isPreferred(BlockGetter level, BlockPos feet) {
        return cost(level, feet) == PREFERRED_COST;
    }

    static void reload() {
        preferred = null;
        roads = null;
    }

    private static synchronized boolean load() {
        if (ModConfigHandler.COMMON == null) {
            return false;
        }
        try {
            roads = blocks(ModConfigHandler.COMMON.NPC_ROAD_BLOCKS);
            preferred = blocks(ModConfigHandler.COMMON.NPC_WALKABLE_BLOCKS);
            return true;
        } catch (IllegalStateException e) {
            LOGGER.debug("NPC terrain: config not ready yet", e);
            return false;
        }
    }

    private static Set<Block> blocks(ForgeConfigSpec.ConfigValue<List<? extends String>> value) {
        Set<Block> result = new HashSet<>();
        for (String id : value.get()) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            Block block = key == null ? null : ForgeRegistries.BLOCKS.getValue(key);
            if (block != null) {
                result.add(block);
            }
        }
        return result;
    }
}
