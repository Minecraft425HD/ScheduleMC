package de.rolandsw.schedulemc.mapview.core.event;

/**
 * Adapter that bridges between EventBus and legacy MapChangeListener interface.
 * Allows gradual migration from Observer pattern to Event Bus.
 *
 * Part of Phase 2C refactoring - provides backward compatibility during migration.
 */
public class EventBridgeAdapter {

    /**
     * Posts a chunk process event to the EventBus.
     * Convenience method for migration.
     */
    public static void postChunkProcess(net.minecraft.world.level.chunk.LevelChunk chunk,
                                        ChunkProcessEvent.ProcessReason reason) {
        MapEventBus.getInstance().post(new ChunkProcessEvent(chunk, reason));
    }

}
