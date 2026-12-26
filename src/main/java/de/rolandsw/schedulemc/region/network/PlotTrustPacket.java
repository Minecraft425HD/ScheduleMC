package de.rolandsw.schedulemc.region.network;

import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Packet für Plot-Trust-Verwaltung (Client → Server)
 */
public class PlotTrustPacket {

    public enum TrustAction {
        ADD,    // Spieler hinzufügen
        REMOVE  // Spieler entfernen
    }

    private final String plotId;
    private final String playerName;
    private final TrustAction action;

    public PlotTrustPacket(String plotId, String playerName, TrustAction action) {
        this.plotId = plotId;
        this.playerName = playerName;
        this.action = action;
    }

    /**
     * Encode - Schreibt Daten ins Packet
     */
    public static void encode(PlotTrustPacket msg, FriendlyByteBuf buffer) {
        buffer.writeUtf(msg.plotId);
        buffer.writeUtf(msg.playerName);
        buffer.writeEnum(msg.action);
    }

    /**
     * Decode - Liest Daten aus Packet
     * SICHERHEIT: Max-Länge für Strings gegen DoS/Memory-Angriffe
     */
    public static PlotTrustPacket decode(FriendlyByteBuf buffer) {
        String plotId = buffer.readUtf(256);
        String playerName = buffer.readUtf(256);
        TrustAction action = buffer.readEnum(TrustAction.class);
        return new PlotTrustPacket(plotId, playerName, action);
    }

    /**
     * Handle - Verarbeitet Packet auf Server-Seite
     */
    public static void handle(PlotTrustPacket msg, Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, player -> {
            PlotSyncHandler.requestSync(player.getUUID());
            PlotRegion plot = PlotManager.getPlot(msg.plotId);

            if (plot == null) {
                player.sendSystemMessage(Component.translatable("message.plot.not_found"));
                return;
            }

            // Prüfe ob Spieler Besitzer ist (null-safe: player.getUUID() ist nie null)
            if (!player.getUUID().toString().equals(plot.getOwnerUUID())) {
                player.sendSystemMessage(Component.translatable("message.plot.not_owner"));
                return;
            }

            // Validiere Spielername
            if (msg.playerName == null || msg.playerName.isBlank()) {
                player.sendSystemMessage(Component.translatable("message.plot.playername_empty"));
                return;
            }

            // Zum Entfernen schickt das Handy die UUID aus der Liste, sonst einen Spielernamen
            java.util.UUID listed = null;
            if (msg.action == TrustAction.REMOVE && plot.getTrustedPlayers().contains(msg.playerName)) {
                listed = java.util.UUID.fromString(msg.playerName);
            }
            com.mojang.authlib.GameProfile profile = listed != null ? null
                : player.server.getProfileCache().get(msg.playerName).orElse(null);
            if (listed == null && profile == null) {
                player.sendSystemMessage(Component.translatable("message.plot.player_not_seen", msg.playerName));
                return;
            }
            java.util.UUID targetUUID = listed != null ? listed : profile.getId();
            String targetName = listed != null ? plot.getTrustedName(msg.playerName) : profile.getName();

            switch (msg.action) {
                case ADD:
                    // Prüfe ob Spieler sich selbst trustet
                    if (msg.playerName.equalsIgnoreCase(player.getName().getString())) {
                        player.sendSystemMessage(Component.translatable("message.plot.cannot_trust_self"));
                        return;
                    }

                    if (plot.getTrustedPlayers().contains(targetUUID.toString())) {
                        player.sendSystemMessage(Component.translatable("message.plot.player_already_trusted", msg.playerName));
                        return;
                    }

                    plot.addTrustedPlayer(targetUUID);
                    plot.rememberTrustedName(targetUUID, targetName);
                    PlotManager.markDirty(); // written with the periodic save

                    player.sendSystemMessage(Component.translatable("message.plot.player_trust_added", msg.playerName));
                    break;

                case REMOVE:
                    if (!plot.getTrustedPlayers().contains(targetUUID.toString())) {
                        player.sendSystemMessage(Component.translatable("message.plot.player_not_trusted", targetName));
                        return;
                    }

                    plot.removeTrustedPlayer(targetUUID);
                    PlotManager.markDirty(); // written with the periodic save

                    player.sendSystemMessage(Component.translatable("message.plot.player_trust_removed", targetName));
                    break;
            }
        });
    }
}
