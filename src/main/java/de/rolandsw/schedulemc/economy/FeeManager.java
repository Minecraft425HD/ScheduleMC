package de.rolandsw.schedulemc.economy;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;

import java.util.UUID;

/**
 * Verwaltet Transaktionsgebühren und leitet sie an die Staatskasse weiter
 */
public class FeeManager {
    private static final Logger LOGGER = LogUtils.getLogger();

    // Konfigurierbare Gebühren
    private static final double ATM_FEE = 5.0; // 5€ pro ATM-Transaktion
    private static final double DEFAULT_TRANSFER_FEE_PERCENTAGE = 0.01; // 1% of the amount
    private static final double DEFAULT_MIN_TRANSFER_FEE = 10.0;        // at least 10 EUR

    /** Configured fee fraction (config bank.transfer_fee_percent), default if the config is not loaded. */
    public static double getTransferFeePercentage() {
        try {
            return ModConfigHandler.COMMON.BANK_TRANSFER_FEE_PERCENT.get();
        } catch (IllegalStateException | NullPointerException e) {
            return DEFAULT_TRANSFER_FEE_PERCENTAGE;
        }
    }

    /** Configured minimum fee (config bank.transfer_fee_min), default if the config is not loaded. */
    public static double getMinTransferFee() {
        try {
            return ModConfigHandler.COMMON.BANK_TRANSFER_FEE_MIN.get();
        } catch (IllegalStateException | NullPointerException e) {
            return DEFAULT_MIN_TRANSFER_FEE;
        }
    }

    /**
     * Berechnet ATM-Gebühr
     */
    public static double getATMFee() {
        return ATM_FEE;
    }

    /**
     * Berechnet Transfer-Gebühr basierend auf Betrag
     */
    public static double getTransferFee(double amount) {
        double percentage = getTransferFeePercentage();
        if (percentage <= 0.0) {
            return 0.0; // fee disabled
        }
        return Math.max(amount * percentage, getMinTransferFee());
    }

    /**
     * Zieht ATM-Gebühr ab und transferiert an Staatskasse
     * @return true wenn erfolgreich, false wenn nicht genug Guthaben
     */
    public static boolean chargeATMFee(UUID playerUUID, MinecraftServer server) {
        if (EconomyManager.withdraw(playerUUID, ATM_FEE, TransactionType.ATM_FEE, "ATM fee")) {
            StateAccount.getInstance(server).deposit(ATM_FEE, "ATM fee");
            LOGGER.debug("ATM fee {} € deducted from {}", ATM_FEE, playerUUID);
            return true;
        }
        return false;
    }

    /**
     * Zieht Transfer-Gebühr ab und transferiert an Staatskasse
     * @return true wenn erfolgreich, false wenn nicht genug Guthaben
     */
    public static boolean chargeTransferFee(UUID playerUUID, double transferAmount, MinecraftServer server) {
        double fee = getTransferFee(transferAmount);
        if (fee <= 0.0) {
            return true;
        }
        if (EconomyManager.withdraw(playerUUID, fee, TransactionType.TRANSFER_FEE,
                String.format("Transfer fee (%.2f%%)", getTransferFeePercentage() * 100))) {
            StateAccount.getInstance(server).deposit(fee, "Transfer fee");
            LOGGER.debug("Transfer fee {} € deducted from {}", fee, playerUUID);
            return true;
        }
        return false;
    }

    /**
     * Prüft ob Spieler sich ATM-Gebühr leisten kann
     */
    public static boolean canAffordATMFee(UUID playerUUID) {
        return EconomyManager.getBalance(playerUUID) >= ATM_FEE;
    }

    /**
     * Prüft ob Spieler sich Transfer + Gebühr leisten kann
     */
    public static boolean canAffordTransfer(UUID playerUUID, double transferAmount) {
        double fee = getTransferFee(transferAmount);
        double totalCost = transferAmount + fee;
        return EconomyManager.getBalance(playerUUID) >= totalCost;
    }

    /**
     * Gibt Gebühren-Info als formatierten Text zurück
     */
    public static String getFeeInfo() {
        return "§e§l" + net.minecraft.network.chat.Component.translatable("ui.fees.title").getString() + "\n" +
            "§7" + net.minecraft.network.chat.Component.translatable("ui.fees.atm", String.format("§c%.2f", ATM_FEE)).getString() + "\n" +
            "§7" + net.minecraft.network.chat.Component.translatable("ui.fees.transfer",
                String.format("§c%.1f", getTransferFeePercentage() * 100),
                String.format("§7%.2f", getMinTransferFee())).getString();
    }
}
