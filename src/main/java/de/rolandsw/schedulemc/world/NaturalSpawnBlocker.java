package de.rolandsw.schedulemc.world;

import de.rolandsw.schedulemc.ScheduleMC;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * In ScheduleMC entstehen keine Monster und Tiere von selbst: weder durch die laufende Welt noch beim Erzeugen
 * neuer Chunks, durch Spawner, Patrouillen, Händlerbesuche oder Überfälle. Tiere kauft man beim Tierhändler;
 * Spawn-Eier, Zucht, Eimer und Befehle funktionieren weiter. Die NPCs der Mod sind nicht betroffen.
 */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID)
public final class NaturalSpawnBlocker {

    private NaturalSpawnBlocker() {
    }

    /** Whether the world itself would bring up this mob, as opposed to a player or a command. */
    static boolean isBlocked(EntityType<?> type, MobSpawnType reason) {
        if (type.getCategory() == MobCategory.MISC
            || ScheduleMC.MOD_ID.equals(ForgeRegistries.ENTITY_TYPES.getKey(type).getNamespace())) {
            return false;
        }
        return switch (reason) {
            case NATURAL, CHUNK_GENERATION, SPAWNER, STRUCTURE, JOCKEY, EVENT, REINFORCEMENT, TRIGGERED, PATROL -> true;
            case BREEDING, MOB_SUMMONED, CONVERSION, BUCKET, SPAWN_EGG, COMMAND, DISPENSER -> false;
        };
    }

    /** Asked before the mob is even created. */
    @SubscribeEvent
    public static void onSpawnCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        if (isBlocked(event.getEntityType(), event.getSpawnType())) {
            event.setResult(Event.Result.DENY);
        }
    }

    /** Catches the ways that create a mob without asking first. */
    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (isBlocked(event.getEntity().getType(), event.getSpawnType())) {
            event.setSpawnCancelled(true);
        }
    }

    /** Bee nests of new terrain come with their bees inside: the nests stay, the bees do not. */
    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getChunk() instanceof LevelChunk chunk)) {
            return;
        }
        for (BlockEntity entity : chunk.getBlockEntities().values()) {
            if (entity instanceof BeehiveBlockEntity hive && !hive.isEmpty()) {
                hive.load(new CompoundTag());
            }
        }
    }

    /** Saves the work of looking for spawn places at all. */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        event.getServer().overworld().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, event.getServer());
    }
}
