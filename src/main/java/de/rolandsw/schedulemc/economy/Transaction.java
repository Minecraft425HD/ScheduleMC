package de.rolandsw.schedulemc.economy;

import com.google.gson.annotations.SerializedName;
import de.rolandsw.schedulemc.util.UUIDHelper;

import javax.annotation.Nullable;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Repräsentiert eine einzelne Transaktion
 */
public class Transaction {
    private static final DateTimeFormatter FORMATTER =
        DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    @SerializedName("id")
    private final String transactionId;

    @SerializedName("timestamp")
    private final long timestamp;

    @SerializedName("type")
    private final TransactionType type;

    @SerializedName("from")
    @Nullable
    private final UUID fromPlayer;

    @SerializedName("to")
    @Nullable
    private final UUID toPlayer;

    @SerializedName("amount")
    private final double amount;

    @SerializedName("description")
    private final String description;

    @SerializedName("balanceAfter")
    private final double balanceAfter;

    public Transaction(TransactionType type, @Nullable UUID fromPlayer, @Nullable UUID toPlayer,
                      double amount, String description, double balanceAfter) {
        // OPTIMIERT: UUIDHelper vermeidet redundante toString() Aufrufe
        this.transactionId = UUIDHelper.randomUUIDString();
        this.timestamp = System.currentTimeMillis();
        this.type = type;
        this.fromPlayer = fromPlayer;
        this.toPlayer = toPlayer;
        this.amount = amount;
        this.description = description;
        this.balanceAfter = balanceAfter;
    }

    // Getters
    public String getTransactionId() { return transactionId; }
    public long getTimestamp() { return timestamp; }
    public TransactionType getType() { return type; }
    @Nullable public UUID getFromPlayer() { return fromPlayer; }
    @Nullable public UUID getToPlayer() { return toPlayer; }
    public double getAmount() { return amount; }
    public String getDescription() { return description; }
    public double getBalanceAfter() { return balanceAfter; }

    /**
     * Formatiert Timestamp als lesbares Datum
     */
    public String getFormattedDate() {
        return FORMATTER.format(Instant.ofEpochMilli(timestamp));
    }

    /**
     * Formatted history entry as a component: the client renders amounts and names in its own language.
     */
    public net.minecraft.network.chat.MutableComponent getFormattedComponent() {
        net.minecraft.network.chat.MutableComponent msg = net.minecraft.network.chat.Component.literal("\u00A77[" + getFormattedDate() + "] ")
            .append(net.minecraft.network.chat.Component.literal(amount > 0 ? "\u00A7a+" : "\u00A7c-"))
            .append(de.rolandsw.schedulemc.util.MoneyText.of(Math.abs(amount), 2))
            .append(net.minecraft.network.chat.Component.literal(" \u00A77- \u00A7e"))
            .append(type.getDisplayComponent());
        if (description != null && !description.isEmpty()) {
            msg.append(net.minecraft.network.chat.Component.literal(" \u00A77(")
                .append(de.rolandsw.schedulemc.util.StoredText.read(description)).append(")"));
        }
        return msg.append(net.minecraft.network.chat.Component.literal("\n  "))
            .append(net.minecraft.network.chat.Component.translatable("transaction.new_balance",
                de.rolandsw.schedulemc.util.MoneyText.of(balanceAfter, 2)));
    }

    /** Plain-text variant for API consumers (rendered in the server language). */
    public String getFormattedDescription() {
        return getFormattedComponent().getString();
    }

    @Override
    public String toString() {
        return String.format("Transaction[%s, %s, %.2f€, %s]",
            transactionId, type, amount, getFormattedDate());
    }
}
