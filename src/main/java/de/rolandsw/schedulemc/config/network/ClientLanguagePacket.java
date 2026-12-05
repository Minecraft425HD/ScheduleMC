package de.rolandsw.schedulemc.config.network;

import de.rolandsw.schedulemc.util.PlayerLanguage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client → Server: tells the server which language the player uses, so server-assembled texts can be translated. */
public class ClientLanguagePacket {
    private final String code;

    public ClientLanguagePacket(String code) {
        this.code = code;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(code, 16);
    }

    public static ClientLanguagePacket decode(FriendlyByteBuf buf) {
        return new ClientLanguagePacket(buf.readUtf(16));
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                PlayerLanguage.set(player.getUUID(), code);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
