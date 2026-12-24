package de.rolandsw.schedulemc.npc.network;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.npc.bank.TransferLimitTracker;
import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Packet für Überweisung zwischen Spielern
 */
public class BankTransferPacket {
    private final String targetPlayerName;
    private final double amount;

    public BankTransferPacket(String targetPlayerName, double amount) {
        this.targetPlayerName = targetPlayerName;
        this.amount = amount;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(targetPlayerName);
        buf.writeDouble(amount);
    }

    /**
     * SICHERHEIT: Max-Länge für playerName gegen DoS/Memory-Angriffe
     */
    public static BankTransferPacket decode(FriendlyByteBuf buf) {
        return new BankTransferPacket(
            buf.readUtf(256), // handle() meldet unbekannte Namen
            buf.readDouble()
        );
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, player -> {
            // Prüfe ob Betrag positiv
            if (!Double.isFinite(amount) || amount <= 0) {
                player.sendSystemMessage(Component.translatable("message.common.amount_positive")
                    .withStyle(ChatFormatting.RED));
                return;
            }

            // Null-Safety: Prüfe ob Server vorhanden ist
            if (player.server == null) {
                player.sendSystemMessage(Component.translatable("message.common.server_unavailable")
                    .withStyle(ChatFormatting.RED));
                return;
            }

            // Prüfe tägliches Transfer-Limit
            TransferLimitTracker tracker = TransferLimitTracker.getInstance(player.server);
            double remaining = tracker.getRemainingLimit(player.getUUID());

            if (amount > remaining) {
                double dailyLimit = ModConfigHandler.COMMON.BANK_TRANSFER_DAILY_LIMIT.get();
                player.sendSystemMessage(Component.translatable("message.bank.transfer_limit_exceeded")
                    .withStyle(ChatFormatting.RED));
                player.sendSystemMessage(Component.translatable("network.bank.limit_label")
                    .withStyle(ChatFormatting.GRAY)
                    .append(de.rolandsw.schedulemc.util.MoneyText.of(dailyLimit, 2)
                        .withStyle(ChatFormatting.YELLOW)));
                player.sendSystemMessage(Component.translatable("message.bank.today_transferred")
                    .withStyle(ChatFormatting.GRAY)
                    .append(de.rolandsw.schedulemc.util.MoneyText.of(dailyLimit - remaining, 2)
                        .withStyle(ChatFormatting.YELLOW)));
                player.sendSystemMessage(Component.translatable("message.stock.still_available")
                    .withStyle(ChatFormatting.GRAY)
                    .append(de.rolandsw.schedulemc.util.MoneyText.of(remaining, 2)
                        .withStyle(ChatFormatting.YELLOW)));
                return;
            }

            // Finde Ziel-Spieler
            ServerPlayer targetPlayer = player.server.getPlayerList().getPlayerByName(targetPlayerName);
            // Auch wer gerade nicht online ist, kann Geld bekommen - er muss nur schon einmal hier gewesen sein
            var known = targetPlayer == null ? de.rolandsw.schedulemc.player.PlayerTracker.findByName(targetPlayerName) : null;
            if (targetPlayer == null && known == null) {
                player.sendSystemMessage(Component.translatable("message.common.player_not_found_prefix")
                    .withStyle(ChatFormatting.RED)
                    .append(Component.literal(targetPlayerName)
                        .withStyle(ChatFormatting.YELLOW)));
                return;
            }

            UUID targetUUID = targetPlayer != null ? targetPlayer.getUUID() : known.getUuid();

            // Prüfe ob nicht an sich selbst
            if (player.getUUID().equals(targetUUID)) {
                player.sendSystemMessage(Component.translatable("message.bank.cannot_transfer_self")
                    .withStyle(ChatFormatting.RED));
                return;
            }

            // Transfer fee (config bank.transfer_fee_percent / bank.transfer_fee_min): paid by the sender on top of the amount
            double transferFee = de.rolandsw.schedulemc.economy.FeeManager.getTransferFee(amount);
            if (!de.rolandsw.schedulemc.economy.FeeManager.canAffordTransfer(player.getUUID(), amount)) {
                player.sendSystemMessage(Component.translatable("message.bank.transfer_insufficient_with_fee",
                        de.rolandsw.schedulemc.util.MoneyText.of(amount, 2), de.rolandsw.schedulemc.util.MoneyText.of(transferFee, 2))
                    .withStyle(ChatFormatting.RED));
                return;
            }

            // Erstelle Ziel-Konto falls nicht vorhanden
            if (!EconomyManager.hasAccount(targetUUID)) {
                EconomyManager.createAccount(targetUUID);
            }

            // HINWEIS: Balance-Prüfung erfolgt atomar in EconomyManager.transfer()
            // Separate Prüfung entfernt wegen TOCTOU Race Condition

            // Führe Transfer durch
            String description = "Transfer to " + targetPlayerName;
            if (EconomyManager.transfer(player.getUUID(), targetUUID, amount, description)) {
                // Update Transfer-Tracker
                tracker.checkAndUpdateLimit(player.getUUID(), amount);

                de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.MAKE_TRANSFER);

                // Charge the fee (goes to the state treasury)
                de.rolandsw.schedulemc.economy.FeeManager.chargeTransferFee(player.getUUID(), amount, player.server);

                // Aktualisiere Client-Daten für Sender
                de.rolandsw.schedulemc.economy.network.RequestBankDataPacket requestPacket =
                    new de.rolandsw.schedulemc.economy.network.RequestBankDataPacket();
                requestPacket.handle(() -> ctx.get());

                // Erfolgs-Nachricht an Sender
                player.sendSystemMessage(Component.literal("═══════════════════════════════")
                    .withStyle(ChatFormatting.GREEN));
                player.sendSystemMessage(Component.literal("💸 ").append(Component.translatable("message.bank.transfer_header"))
                    .withStyle(ChatFormatting.YELLOW)
                    .append(Component.translatable("message.bank.transfer_successful")
                        .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)));
                player.sendSystemMessage(Component.translatable("message.bank.recipient_label")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(targetPlayerName)
                        .withStyle(ChatFormatting.YELLOW)));
                player.sendSystemMessage(Component.translatable("gui.common.amount_label")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal("-").append(de.rolandsw.schedulemc.util.MoneyText.of(amount, 2))
                        .withStyle(ChatFormatting.RED)));
                if (transferFee > 0.0) {
                    player.sendSystemMessage(Component.translatable("message.bank.transfer_fee_label")
                        .withStyle(ChatFormatting.GRAY)
                        .append(Component.literal("-").append(de.rolandsw.schedulemc.util.MoneyText.of(transferFee, 2))
                            .withStyle(ChatFormatting.RED)));
                }
                player.sendSystemMessage(Component.translatable("message.bank.new_balance_label")
                    .withStyle(ChatFormatting.GRAY)
                    .append(de.rolandsw.schedulemc.util.MoneyText.of(EconomyManager.getBalance(player.getUUID()), 2)
                        .withStyle(ChatFormatting.AQUA)));

                double newRemaining = tracker.getRemainingLimit(player.getUUID());
                player.sendSystemMessage(Component.translatable("network.bank.remaining_daily_limit")
                    .withStyle(ChatFormatting.GRAY)
                    .append(de.rolandsw.schedulemc.util.MoneyText.of(newRemaining, 2)
                        .withStyle(ChatFormatting.YELLOW)));
                player.sendSystemMessage(Component.literal("═══════════════════════════════")
                    .withStyle(ChatFormatting.GREEN));

                // Benachrichtigung an Empfänger (offline: er sieht die Buchung im Verlauf)
                if (targetPlayer != null) {
                targetPlayer.sendSystemMessage(Component.literal("═══════════════════════════════")
                    .withStyle(ChatFormatting.GREEN));
                targetPlayer.sendSystemMessage(Component.literal("💰 ").append(Component.translatable("message.bank.transfer_received"))
                    .withStyle(ChatFormatting.YELLOW)
                    .append(Component.translatable("network.bank.money_received")
                        .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)));
                targetPlayer.sendSystemMessage(Component.translatable("network.bank.from_label")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(player.getName().getString())
                        .withStyle(ChatFormatting.YELLOW)));
                targetPlayer.sendSystemMessage(Component.translatable("gui.common.amount_label")
                    .withStyle(ChatFormatting.GRAY)
                    .append(Component.literal("+").append(de.rolandsw.schedulemc.util.MoneyText.of(amount, 2))
                        .withStyle(ChatFormatting.GREEN)));
                targetPlayer.sendSystemMessage(Component.translatable("message.bank.new_balance_label")
                    .withStyle(ChatFormatting.GRAY)
                    .append(de.rolandsw.schedulemc.util.MoneyText.of(EconomyManager.getBalance(targetUUID), 2)
                        .withStyle(ChatFormatting.AQUA)));
                targetPlayer.sendSystemMessage(Component.literal("═══════════════════════════════")
                    .withStyle(ChatFormatting.GREEN));
                }
            } else {
                // Atomare Prüfung fehlgeschlagen - nicht genug Geld
                player.sendSystemMessage(Component.translatable("message.bank.transfer_insufficient_funds")
                    .withStyle(ChatFormatting.RED));
                player.sendSystemMessage(Component.translatable("message.bank.available")
                    .withStyle(ChatFormatting.GRAY)
                    .append(de.rolandsw.schedulemc.util.MoneyText.of(EconomyManager.getBalance(player.getUUID()), 2)
                        .withStyle(ChatFormatting.YELLOW)));
            }
        });
    }
}
