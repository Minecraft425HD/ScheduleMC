package de.rolandsw.schedulemc.achievement.network;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.achievement.AchievementDefaults;
import de.rolandsw.schedulemc.achievement.AchievementManager;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Client → Server: operator saves new achievement requirements. The server validates the values,
 * writes them to its own config file and reloads the achievement definitions.
 */
public class SaveAchievementConfigPacket {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final Map<String, Double> values;

    public SaveAchievementConfigPacket(Map<String, Double> values) {
        this.values = values;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(values.size());
        for (Map.Entry<String, Double> e : values.entrySet()) {
            buf.writeUtf(e.getKey(), 64);
            buf.writeDouble(e.getValue());
        }
    }

    public static SaveAchievementConfigPacket decode(FriendlyByteBuf buf) {
        int size = Math.min(buf.readVarInt(), 256);
        Map<String, Double> values = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            values.put(buf.readUtf(64), buf.readDouble());
        }
        return new SaveAchievementConfigPacket(values);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !RequestAchievementConfigPacket.mayEdit(player)) {
                return;
            }
            int applied = 0;
            for (Map.Entry<String, Double> e : values.entrySet()) {
                var config = ModConfigHandler.COMMON.ACHIEVEMENT_REQUIREMENTS.get(e.getKey());
                double value = e.getValue();
                if (config == null || Double.isNaN(value) || Double.isInfinite(value)) continue;
                config.set(Math.max(1.0D, Math.min(AchievementDefaults.getMax(e.getKey()), value)));
                applied++;
            }
            ModConfigHandler.SPEC.save();
            AchievementManager manager = AchievementManager.getInstance();
            if (manager != null) {
                manager.reloadRequirements();
            }
            LOGGER.info("{} changed {} achievement requirements", player.getName().getString(), applied);
            player.sendSystemMessage(Component.translatable("message.achievement.config_reloaded"));
        });
        ctx.get().setPacketHandled(true);
    }
}
