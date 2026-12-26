package de.rolandsw.schedulemc.achievement.network;

import de.rolandsw.schedulemc.achievement.AchievementDefaults;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Client → Server: the achievement config screen asks for the current requirement values of the server.
 * Only operators (or the single-player host) get an answer.
 */
public class RequestAchievementConfigPacket {

    public RequestAchievementConfigPacket() {}

    public void encode(FriendlyByteBuf buf) {
        // no payload
    }

    public static RequestAchievementConfigPacket decode(FriendlyByteBuf buf) {
        return new RequestAchievementConfigPacket();
    }

    /** True for operators (permission level 2) and the host of a single-player/LAN world. */
    public static boolean mayEdit(ServerPlayer player) {
        return player.hasPermissions(2)
                || (player.getServer() != null && player.getServer().isSingleplayerOwner(player.getGameProfile())
                    && player.getServer().isSingleplayerOwner(player.getGameProfile()));
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            boolean allowed = mayEdit(player);
            Map<String, Double> values = new LinkedHashMap<>();
            if (allowed) {
                for (String id : AchievementDefaults.all().keySet()) {
                    var config = ModConfigHandler.COMMON.ACHIEVEMENT_REQUIREMENTS.get(id);
                    values.put(id, config != null ? config.get() : AchievementDefaults.getDefault(id));
                }
            }
            AchievementNetworkHandler.sendToPlayer(new SyncAchievementConfigPacket(allowed, values), player);
        });
        ctx.get().setPacketHandled(true);
    }
}
