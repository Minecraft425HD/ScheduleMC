package de.rolandsw.schedulemc.achievement.network;

import de.rolandsw.schedulemc.client.gui.config.AchievementConfigScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Server → Client: current achievement requirement values (answer to {@link RequestAchievementConfigPacket}).
 */
public class SyncAchievementConfigPacket {
    private final boolean allowed;
    private final Map<String, Double> values;

    public SyncAchievementConfigPacket(boolean allowed, Map<String, Double> values) {
        this.allowed = allowed;
        this.values = values;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(allowed);
        buf.writeVarInt(values.size());
        for (Map.Entry<String, Double> e : values.entrySet()) {
            buf.writeUtf(e.getKey(), 64);
            buf.writeDouble(e.getValue());
        }
    }

    public static SyncAchievementConfigPacket decode(FriendlyByteBuf buf) {
        boolean allowed = buf.readBoolean();
        int size = Math.min(buf.readVarInt(), 256);
        Map<String, Double> values = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            values.put(buf.readUtf(64), buf.readDouble());
        }
        return new SyncAchievementConfigPacket(allowed, values);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AchievementConfigScreen.onServerValues(allowed, values)));
        ctx.get().setPacketHandled(true);
    }
}
