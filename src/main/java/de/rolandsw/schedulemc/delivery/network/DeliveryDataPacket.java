package de.rolandsw.schedulemc.delivery.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> Client: Daten fuer Bestell-App, Laden-Fenster und Personalvermittlung. */
public class DeliveryDataPacket {

    private final String kind;
    private final CompoundTag data;

    public DeliveryDataPacket(String kind, CompoundTag data) {
        this.kind = kind;
        this.data = data;
    }

    public static void encode(DeliveryDataPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.kind, 16);
        buf.writeNbt(msg.data);
    }

    public static DeliveryDataPacket decode(FriendlyByteBuf buf) {
        String kind = buf.readUtf(16);
        CompoundTag data = buf.readNbt();
        return new DeliveryDataPacket(kind, data == null ? new CompoundTag() : data);
    }

    public static void handle(DeliveryDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> de.rolandsw.schedulemc.delivery.client.DeliveryClient.receive(msg.kind, msg.data)));
        ctx.get().setPacketHandled(true);
    }
}
