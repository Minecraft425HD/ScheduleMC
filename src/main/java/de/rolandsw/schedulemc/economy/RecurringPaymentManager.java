package de.rolandsw.schedulemc.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.io.File;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Verwaltet Daueraufträge
 * Refactored mit AbstractPersistenceManager
 */
public class RecurringPaymentManager extends AbstractPersistenceManager<Map<UUID, List<RecurringPayment>>> {
    // SICHERHEIT: volatile für Double-Checked Locking Pattern
    private static volatile RecurringPaymentManager instance;

    private final Map<UUID, List<RecurringPayment>> payments = new ConcurrentHashMap<>();
    private MinecraftServer server;

    private long currentDay = 0;

    private RecurringPaymentManager(MinecraftServer server) {
        super(
            de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_recurring.json"),
            new GsonBuilder().setPrettyPrinting().create()
        );
        this.server = server;
        load();
    }

    /**
     * SICHERHEIT: Double-Checked Locking für Thread-Safety
     */
    public static RecurringPaymentManager getInstance(MinecraftServer server) {
        RecurringPaymentManager localRef = instance;
        if (localRef == null) {
            synchronized (RecurringPaymentManager.class) {
                localRef = instance;
                if (localRef == null) {
                    instance = localRef = new RecurringPaymentManager(server);
                }
            }
        }
        localRef.server = server;
        return localRef;
    }

    /**
     * Erstellt neuen Dauerauftrag
     */
    public boolean createRecurringPayment(UUID fromPlayer, UUID toPlayer, double amount,
                                         int intervalDays, String description) {
        if (fromPlayer.equals(toPlayer)) {
            return false;
        }

        if (amount <= 0 || intervalDays < 1) {
            return false;
        }

        // Prüfe Limit
        List<RecurringPayment> playerPayments = payments.get(fromPlayer);
        int maxPerPlayer = ModConfigHandler.COMMON.RECURRING_MAX_PER_PLAYER.get();
        if (playerPayments != null && playerPayments.size() >= maxPerPlayer) {
            return false;
        }

        RecurringPayment payment = new RecurringPayment(fromPlayer, toPlayer, amount, intervalDays,
            description, currentDay);

        payments.computeIfAbsent(fromPlayer, k -> new ArrayList<>()).add(payment);

        ServerPlayer player = server.getPlayerList().getPlayer(fromPlayer);
        if (player != null) {
            player.sendSystemMessage(Component.translatable("manager.recurring.created",
                toPlayer.toString(),
                de.rolandsw.schedulemc.util.MoneyText.of(amount, 2),
                String.valueOf(intervalDays),
                description,
                payment.getPaymentId().substring(0, 8)
            ));
        }

        save();
        LOGGER.info("Recurring payment created: {} -> {} ({}€ every {} days)",
            fromPlayer, toPlayer, amount, intervalDays);
        return true;
    }

    /**
     * Löscht Dauerauftrag
     */
    public boolean deleteRecurringPayment(UUID playerUUID, String paymentId) {
        RecurringPayment payment = findPayment(playerUUID, paymentId);
        if (payment == null) {
            return false;
        }

        List<RecurringPayment> playerPayments = payments.get(playerUUID);
        if (playerPayments != null) {
            playerPayments.remove(payment);
        }

        ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
        if (player != null) {
            player.sendSystemMessage(Component.translatable("manager.recurring.deleted",
                payment.getToPlayer().toString(),
                de.rolandsw.schedulemc.util.MoneyText.of(payment.getAmount(), 2)));
        }

        save();
        return true;
    }

    /**
     * Pausiert Dauerauftrag
     */
    public boolean pauseRecurringPayment(UUID playerUUID, String paymentId) {
        RecurringPayment payment = findPayment(playerUUID, paymentId);
        if (payment == null) {
            return false;
        }

        payment.pause();

        ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
        if (player != null) {
            player.sendSystemMessage(Component.translatable("manager.recurring.paused",
                paymentId
            ));
        }

        save();
        return true;
    }

    /**
     * Aktiviert Dauerauftrag wieder
     */
    public boolean resumeRecurringPayment(UUID playerUUID, String paymentId) {
        RecurringPayment payment = findPayment(playerUUID, paymentId);
        if (payment == null) {
            return false;
        }

        payment.resume(currentDay);

        ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
        if (player != null) {
            player.sendSystemMessage(Component.translatable("manager.recurring.resumed",
                paymentId
            ));
        }

        save();
        return true;
    }

    /**
     * Tick-Methode
     */
    public void tick(long dayTime) {
        long day = dayTime / 24000L;

        if (day != currentDay) {
            currentDay = day;
            processPayments();
        }
    }

    /**
     * Verarbeitet fällige Daueraufträge
     */
    private void processPayments() {
        for (Map.Entry<UUID, List<RecurringPayment>> entry : payments.entrySet()) {
            UUID playerUUID = entry.getKey();

            for (RecurringPayment payment : new ArrayList<>(entry.getValue())) {
                if (payment.execute(currentDay)) {
                    // Erfolgreich ausgeführt
                    ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
                    ServerPlayer recipient = server.getPlayerList().getPlayer(payment.getToPlayer());

                    if (player != null) {
                        player.sendSystemMessage(Component.translatable("manager.recurring.executed",
                            payment.getToPlayer().toString(),
                            de.rolandsw.schedulemc.util.MoneyText.of(payment.getAmount(), 2),
                            payment.getDescription()
                        ));
                    }

                    if (recipient != null) {
                        recipient.sendSystemMessage(Component.translatable("manager.recurring.received",
                            playerUUID.toString(),
                            de.rolandsw.schedulemc.util.MoneyText.of(payment.getAmount(), 2),
                            payment.getDescription()
                        ));
                    }

                    LOGGER.info("Recurring payment executed: {} -> {} ({}€)",
                        playerUUID, payment.getToPlayer(), payment.getAmount());
                } else {
                    // Fehlgeschlagen
                    if (payment.getFailureCount() >= 3 && !payment.isActive()) {
                        // Nach 3 Fehlversuchen deaktiviert
                        ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
                        if (player != null) {
                            player.sendSystemMessage(Component.translatable("manager.recurring.deactivated",
                                payment.getToPlayer().toString(),
                                de.rolandsw.schedulemc.util.MoneyText.of(payment.getAmount(), 2)));
                        }

                        LOGGER.warn("Recurring payment deactivated after 3 failures: {} -> {}",
                            playerUUID, payment.getToPlayer());
                    }
                }
            }
        }

        save();
    }

    /**
     * Gibt alle Daueraufträge eines Spielers zurück
     */
    public List<RecurringPayment> getPayments(UUID playerUUID) {
        return payments.getOrDefault(playerUUID, Collections.emptyList());
    }

    /**
     * Findet Dauerauftrag
     */
    @Nullable
    private RecurringPayment findPayment(UUID playerUUID, String paymentId) {
        List<RecurringPayment> playerPayments = payments.get(playerUUID);
        if (playerPayments == null) {
            return null;
        }

        return playerPayments.stream()
            .filter(p -> p.getPaymentId().startsWith(paymentId))
            .findFirst()
            .orElse(null);
    }

    // ========== AbstractPersistenceManager Implementation ==========

    @Override
    protected Type getDataType() {
        return new TypeToken<Map<UUID, List<RecurringPayment>>>(){}.getType();
    }

    @Override
    protected void onDataLoaded(Map<UUID, List<RecurringPayment>> data) {
        payments.clear();

        int invalidCount = 0;
        int correctedCount = 0;

        // NULL CHECK
        if (data == null) {
            LOGGER.warn("Null data loaded for recurring payments");
            invalidCount++;  // NOPMD
            return;
        }

        // Check collection size
        if (data.size() > 10000) {
            LOGGER.warn("Recurring payments map size ({}) exceeds limit, potential corruption",
                data.size());
            correctedCount++;
        }

        for (Map.Entry<UUID, List<RecurringPayment>> entry : data.entrySet()) {
            try {
                UUID playerUUID = entry.getKey();
                List<RecurringPayment> paymentList = entry.getValue();

                // NULL CHECK
                if (playerUUID == null) {
                    LOGGER.warn("Null player UUID in recurring payments, skipping");
                    invalidCount++;
                    continue;
                }
                if (paymentList == null) {
                    LOGGER.warn("Null payment list for player {}, skipping", playerUUID);
                    invalidCount++;
                    continue;
                }

                // VALIDATE LIST SIZE
                if (paymentList.size() > 100) {
                    LOGGER.warn("Player {} has too many recurring payments ({}), truncating to 100",
                        playerUUID, paymentList.size());
                    paymentList = new ArrayList<>(paymentList.subList(0, 100));
                    correctedCount++;
                }

                // VALIDATE PAYMENTS - check for null entries
                List<RecurringPayment> validPayments = new ArrayList<>();
                for (RecurringPayment payment : paymentList) {
                    if (payment == null) {
                        LOGGER.warn("Player {} has null payment, skipping", playerUUID);
                        invalidCount++;
                        continue;
                    }
                    validPayments.add(payment);
                }

                if (validPayments.size() != paymentList.size()) {
                    correctedCount++;
                }

                payments.put(playerUUID, validPayments);
            } catch (Exception e) {
                LOGGER.error("Error loading recurring payments for player {}", entry.getKey(), e);
                invalidCount++;
            }
        }

        // SUMMARY
        if (invalidCount > 0 || correctedCount > 0) {
            LOGGER.warn("Data validation: {} invalid entries, {} corrected entries",
                invalidCount, correctedCount);
            if (correctedCount > 0) {
                markDirty(); // Re-save corrected data
            }
        }
    }

    @Override
    protected Map<UUID, List<RecurringPayment>> getCurrentData() {
        return new HashMap<>(payments);
    }

    @Override
    protected String getComponentName() {
        return "RecurringPaymentManager";
    }

    @Override
    protected String getHealthDetails() {
        int totalPayments = payments.values().stream().mapToInt(List::size).sum();
        return Component.translatable("manager.recurring.health_details",
            String.valueOf(totalPayments)
        ).getString();
    }

    @Override
    protected void onCriticalLoadFailure() {
        payments.clear();
    }

    /** Drops the singleton so that the next world starts with fresh state and its own data files. */
    public static synchronized void resetInstance() {
        instance = null;
    }
}
