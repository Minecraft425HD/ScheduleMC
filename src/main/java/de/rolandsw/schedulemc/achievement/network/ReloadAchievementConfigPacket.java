package de.rolandsw.schedulemc.achievement.network;

import de.rolandsw.schedulemc.achievement.AchievementManager;
import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * C→S packet: an operator (or the single-player host) asks the server to re-read the
 * achievement requirements from the saved config. Sent by the achievement config screen after saving.
 */
public class ReloadAchievementConfigPacket {

    public ReloadAchievementConfigPacket() {}

    public void encode(FriendlyByteBuf buf) {
        // no payload
    }

    public static ReloadAchievementConfigPacket decode(FriendlyByteBuf buf) {
        return new ReloadAchievementConfigPacket();
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, player -> {
            if (player.hasPermissions(2) || player.getServer() != null && !player.getServer().isDedicatedServer()) {
                AchievementManager manager = AchievementManager.getInstance();
                if (manager != null) {
                    manager.reloadRequirements();
                    player.sendSystemMessage(Component.translatable("message.achievement.config_reloaded"));
                }
            }
        });
    }
}
