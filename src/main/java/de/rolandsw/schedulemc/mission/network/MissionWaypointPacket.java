package de.rolandsw.schedulemc.mission.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> Client: Navigation zum naechsten Missionsziel starten. */
public class MissionWaypointPacket {

    private final BlockPos pos;
    private final String name;

    public MissionWaypointPacket(BlockPos pos, String name) {
        this.pos = pos;
        this.name = name;
    }

    public static void encode(MissionWaypointPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.name, 256);
    }

    public static MissionWaypointPacket decode(FriendlyByteBuf buf) {
        return new MissionWaypointPacket(buf.readBlockPos(), buf.readUtf(256));
    }

    public static void handle(MissionWaypointPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> navigate(msg)));
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void navigate(MissionWaypointPacket msg) {
        var service = de.rolandsw.schedulemc.mapview.navigation.graph.RoadNavigationService.getInstance();
        if (service != null) {
            service.startNavigation(
                    de.rolandsw.schedulemc.mapview.navigation.graph.NavigationTarget.atPosition(msg.pos, msg.name));
        }
    }
}
