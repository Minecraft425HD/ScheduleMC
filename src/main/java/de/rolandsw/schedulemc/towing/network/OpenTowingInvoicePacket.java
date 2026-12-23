package de.rolandsw.schedulemc.towing.network;

import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.towing.TowingInvoiceData;
import de.rolandsw.schedulemc.towing.TowingYardManager;
import de.rolandsw.schedulemc.towing.menu.TowingInvoiceMenu;
import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.Comparator;
import java.util.function.Supplier;

/** Opens the oldest unpaid towing invoice at a tow truck driver. */
public class OpenTowingInvoicePacket {
    private final int npcEntityId;

    public OpenTowingInvoicePacket(int npcEntityId) {
        this.npcEntityId = npcEntityId;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(npcEntityId);
    }

    public static OpenTowingInvoicePacket decode(FriendlyByteBuf buf) {
        return new OpenTowingInvoicePacket(buf.readInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, player -> {
            if (!(player.level().getEntity(npcEntityId) instanceof CustomNPCEntity npc)
                    || npc.getNpcType() != NPCType.TOW_TRUCK_DRIVER
                    || player.distanceToSqr(npc) > 64.0D) {
                return;
            }
            // Same rules as buying: working hours and standing on the work plot
            if (!npc.getNpcData().getScheduleData().isWithinWorkingHours(player.level())) {
                player.sendSystemMessage(Component.translatable("message.npc.outside_working_hours")
                    .withStyle(ChatFormatting.RED));
                return;
            }
            if (!npc.isOnWorkPlot()) {
                player.sendSystemMessage(Component.translatable("message.npc.not_at_workplace")
                    .withStyle(ChatFormatting.RED));
                return;
            }
            TowingInvoiceData invoice = TowingYardManager.getUnpaidInvoices(player.getUUID()).stream()
                .min(Comparator.comparingLong(TowingInvoiceData::getTimestamp))
                .orElse(null);
            if (invoice == null) {
                player.sendSystemMessage(Component.translatable("towing.no_invoices")
                    .withStyle(ChatFormatting.GREEN));
                return;
            }
            NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, inventory, p) -> new TowingInvoiceMenu(id, inventory, invoice),
                Component.translatable("towing.invoice.title")
            ), invoice::encode);
        });
    }
}
