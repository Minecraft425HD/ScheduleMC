package de.rolandsw.schedulemc.npc.overhead;

import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> Client: Text ueber dem Kopf einer Entitaet (nur Lang-Schluessel + Argumente, uebersetzt wird beim Client). */
public class NPCOverheadPacket {

    private final int entityId;
    private final String key;
    private final List<String> args;
    private final int style;
    private final boolean status;
    private final int durationTicks;
    private final boolean clear;

    public NPCOverheadPacket(int entityId, String key, List<String> args, int style, boolean status,
                             int durationTicks, boolean clear) {
        this.entityId = entityId;
        this.key = key;
        this.args = args;
        this.style = style;
        this.status = status;
        this.durationTicks = durationTicks;
        this.clear = clear;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeUtf(key, 128);
        buf.writeVarInt(args.size());
        for (String a : args) buf.writeUtf(a, OverheadRules.MAX_ARG_LENGTH);
        buf.writeVarInt(style);
        buf.writeBoolean(status);
        buf.writeVarInt(durationTicks);
        buf.writeBoolean(clear);
    }

    public static NPCOverheadPacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        String key = buf.readUtf(128);
        int n = Math.min(buf.readVarInt(), OverheadRules.MAX_ARGS);
        List<String> args = new ArrayList<>(n);
        for (int i = 0; i < n; i++) args.add(buf.readUtf(OverheadRules.MAX_ARG_LENGTH));
        return new NPCOverheadPacket(id, key, args, buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readBoolean());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleClientPacket(ctx, () -> NPCOverheadClient.receive(
            entityId, key, args, style, status, durationTicks, clear));
    }
}
