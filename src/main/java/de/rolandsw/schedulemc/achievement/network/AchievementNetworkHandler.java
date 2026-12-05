package de.rolandsw.schedulemc.achievement.network;

import de.rolandsw.schedulemc.ScheduleMC;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Network Handler für Achievement Packets
 */
public class AchievementNetworkHandler {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "achievement_network"),
        () -> PROTOCOL_VERSION,
        PROTOCOL_VERSION::equals,
        PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    private static int id() {
        return packetId++;
    }

    public static void register() {
        // Client → Server: Request Achievement Data
        INSTANCE.messageBuilder(RequestAchievementDataPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
            .decoder(RequestAchievementDataPacket::decode)
            .encoder(RequestAchievementDataPacket::encode)
            .consumerMainThread(RequestAchievementDataPacket::handle)
            .add();

        // Server → Client: Sync Achievement Data
        INSTANCE.messageBuilder(SyncAchievementDataPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
            .decoder(SyncAchievementDataPacket::decode)
            .encoder(SyncAchievementDataPacket::encode)
            .consumerMainThread(SyncAchievementDataPacket::handle)
            .add();

        // Achievement requirement config (operators): request / sync / save
        INSTANCE.messageBuilder(RequestAchievementConfigPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
            .decoder(RequestAchievementConfigPacket::decode)
            .encoder(RequestAchievementConfigPacket::encode)
            .consumerMainThread(RequestAchievementConfigPacket::handle)
            .add();

        INSTANCE.messageBuilder(SyncAchievementConfigPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
            .decoder(SyncAchievementConfigPacket::decode)
            .encoder(SyncAchievementConfigPacket::encode)
            .consumerMainThread(SyncAchievementConfigPacket::handle)
            .add();

        INSTANCE.messageBuilder(SaveAchievementConfigPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
            .decoder(SaveAchievementConfigPacket::decode)
            .encoder(SaveAchievementConfigPacket::encode)
            .consumerMainThread(SaveAchievementConfigPacket::handle)
            .add();

        // Generic server config values (operators): save
        INSTANCE.messageBuilder(de.rolandsw.schedulemc.config.network.SaveConfigValuesPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
            .decoder(de.rolandsw.schedulemc.config.network.SaveConfigValuesPacket::decode)
            .encoder(de.rolandsw.schedulemc.config.network.SaveConfigValuesPacket::encode)
            .consumerMainThread(de.rolandsw.schedulemc.config.network.SaveConfigValuesPacket::handle)
            .add();

        // Client language (server-side translation of assembled texts)
        INSTANCE.messageBuilder(de.rolandsw.schedulemc.config.network.ClientLanguagePacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
            .decoder(de.rolandsw.schedulemc.config.network.ClientLanguagePacket::decode)
            .encoder(de.rolandsw.schedulemc.config.network.ClientLanguagePacket::encode)
            .consumerMainThread(de.rolandsw.schedulemc.config.network.ClientLanguagePacket::handle)
            .add();
    }

    public static <MSG> void sendToServer(MSG message) {
        INSTANCE.sendToServer(message);
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
