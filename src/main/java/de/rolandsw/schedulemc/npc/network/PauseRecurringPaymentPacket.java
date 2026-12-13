package de.rolandsw.schedulemc.npc.network;

import de.rolandsw.schedulemc.economy.RecurringPaymentManager;
import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Packet für Pausieren eines Dauerauftrags
 */
public class PauseRecurringPaymentPacket {
    private final String paymentId;

    public PauseRecurringPaymentPacket(String paymentId) {
        this.paymentId = paymentId;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(paymentId);
    }

    /**
     * SICHERHEIT: Max-Länge für Strings gegen DoS/Memory-Angriffe
     */
    public static PauseRecurringPaymentPacket decode(FriendlyByteBuf buf) {
        return new PauseRecurringPaymentPacket(buf.readUtf(64)); // Payment ID max 64 chars
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, player -> {
            // Validierung: PaymentId nicht leer
            if (paymentId == null || paymentId.isBlank()) {
                player.sendSystemMessage(Component.translatable("message.bank.invalid_payment_id")
                    .withStyle(ChatFormatting.RED));
                return;
            }

            // Pausiere Dauerauftrag
            RecurringPaymentManager manager = RecurringPaymentManager.getInstance(player.getServer());

            if (manager.pauseRecurringPayment(player.getUUID(), paymentId)) {
                // Erfolgs-Nachricht
                player.sendSystemMessage(Component.literal("⏸ ")
                    .withStyle(ChatFormatting.YELLOW)
                    .append(Component.translatable("message.payment.recurring_paused")
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));
                player.sendSystemMessage(Component.literal("ID: ")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(paymentId)
                        .withStyle(ChatFormatting.DARK_GRAY)));
                de.rolandsw.schedulemc.economy.network.RequestBankDataPacket.sendBankDataToClient(player);
            } else {
                // Fehler
                player.sendSystemMessage(Component.translatable("message.bank.standing_order_not_found")
                    .withStyle(ChatFormatting.RED));
            }
        });
    }
}
