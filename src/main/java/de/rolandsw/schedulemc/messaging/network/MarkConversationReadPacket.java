package de.rolandsw.schedulemc.messaging.network;

import de.rolandsw.schedulemc.messaging.MessageManager;
import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Client → server: the player has read the conversation with the given participant. */
public class MarkConversationReadPacket {
    private final UUID participantUUID;

    public MarkConversationReadPacket(UUID participantUUID) {
        this.participantUUID = participantUUID;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(participantUUID);
    }

    public static MarkConversationReadPacket decode(FriendlyByteBuf buf) {
        return new MarkConversationReadPacket(buf.readUUID());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, sender -> {
            MessageManager.markConversationRead(sender.getUUID(), participantUUID);
        });
    }
}
