package de.rolandsw.schedulemc.economy;

import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Verwaltet das erweiterte Kredit-System mit Bonitätsprüfung
 * Ersetzt den alten LoanManager für das neue NPC-basierte System
 */
public class CreditLoanManager extends AbstractPersistenceManager<Map<UUID, CreditLoan>> {
    // SICHERHEIT: volatile für Double-Checked Locking Pattern
    private static volatile CreditLoanManager instance;

    private static final double MIN_BALANCE_FOR_LOAN = 1000.0;

    private final Map<UUID, CreditLoan> activeLoans = new ConcurrentHashMap<>();
    private MinecraftServer server;
    private long currentDay = 0;

    private CreditLoanManager(MinecraftServer server) {
        super(
            de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_credit_loans.json"),
            new GsonBuilder().setPrettyPrinting().create()
        );
        this.server = server;
        load();
    }

    /**
     * SICHERHEIT: Double-Checked Locking für Thread-Safety
     */
    public static CreditLoanManager getInstance(MinecraftServer server) {
        CreditLoanManager localRef = instance;
        if (localRef == null) {
            synchronized (CreditLoanManager.class) {
                localRef = instance;
                if (localRef == null) {
                    instance = localRef = new CreditLoanManager(server);
                }
            }
        }
        localRef.server = server;
        return localRef;
    }

    /**
     * Beantragt einen Kredit mit dynamischem Zinssatz basierend auf Bonität
     */
    public boolean applyForLoan(UUID playerUUID, CreditLoan.CreditLoanType type) {
        // Prüfe ob bereits Kredit aktiv
        if (hasActiveLoan(playerUUID)) {
            return false;
        }

        // Prüfe Mindestkontostand
        double balance = EconomyManager.getBalance(playerUUID);
        if (balance < MIN_BALANCE_FOR_LOAN) {
            return false;
        }

        // Hole CreditScoreManager für dynamische Zinsen
        CreditScoreManager scoreManager = CreditScoreManager.getInstance(server);

        // Prüfe Bonität
        if (!scoreManager.canTakeLoan(playerUUID, type)) {
            return false;
        }

        // Berechne effektiven Zinssatz
        double effectiveRate = scoreManager.getEffectiveInterestRate(playerUUID, type);

        // Erstelle Kredit mit dynamischem Zinssatz
        CreditLoan loan = new CreditLoan(playerUUID, type, effectiveRate, currentDay);
        activeLoans.put(playerUUID, loan);

        // Zahle Kreditsumme aus
        EconomyManager.deposit(playerUUID, type.getBaseAmount(), TransactionType.LOAN_DISBURSEMENT,
            de.rolandsw.schedulemc.util.StoredText.of("transaction.loan", type.getDisplayName()));

        LOGGER.info("Credit loan granted: {} {} ({}% interest) to {}",
            type.name(), type.getBaseAmount(), String.format("%.1f", effectiveRate * 100), playerUUID);

        save();
        return true;
    }

    /**
     * Tick-Methode für tägliche Abbuchungen
     */
    public void tick(long dayTime) {
        long day = dayTime / 24000L;

        if (day != currentDay) {
            currentDay = day;
            processDailyPayments();
        }
    }

    /**
     * Verarbeitet tägliche Ratenzahlungen
     */
    private void processDailyPayments() {
        List<UUID> toRemove = new ArrayList<>();
        CreditScoreManager scoreManager = CreditScoreManager.getInstance(server);

        for (Map.Entry<UUID, CreditLoan> entry : activeLoans.entrySet()) {
            UUID playerUUID = entry.getKey();
            CreditLoan loan = entry.getValue();
            if (!loan.claimDay(currentDay)) {
                continue; // heute schon gebucht (z. B. nach Neustart)
            }

            double payment = Math.min(loan.getDailyPayment(), loan.getRemaining());

            // Versuche Abbuchung
            if (EconomyManager.withdraw(playerUUID, payment, TransactionType.LOAN_REPAYMENT,
                    de.rolandsw.schedulemc.util.StoredText.of("transaction.loan_instalment", loan.getType().getDisplayName()))) {

                loan.payDailyInstallment();

                // Pünktliche Zahlung registrieren (verbessert Kredit-Score)
                scoreManager.recordOnTimePayment(playerUUID);

                // Prüfe ob abbezahlt
                if (loan.isRepaid()) {
                    toRemove.add(playerUUID);
                    de.rolandsw.schedulemc.achievement.AchievementTracker.trackLoanRepayment(playerUUID);

                    // Kredit erfolgreich abgeschlossen
                    scoreManager.recordLoanCompleted(playerUUID,
                        loan.getPrincipal() + loan.getTotalInterest());

                    ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
                    if (player != null) {
                        player.sendSystemMessage(Component.translatable(
                            "message.credit.fully_repaid",
                            loan.getType().getDisplayName()
                        ));
                    }
                }
            } else {
                // Nicht genug Geld - Warnung und Score-Verschlechterung
                scoreManager.recordMissedPayment(playerUUID);

                ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
                if (player != null) {
                    player.sendSystemMessage(Component.translatable(
                        "message.credit.payment_failed",
                        de.rolandsw.schedulemc.util.MoneyText.number(payment, 2),
                        de.rolandsw.schedulemc.util.MoneyText.number(EconomyManager.getBalance(playerUUID), 2)
                    ));
                }
            }
        }

        // Entferne abbezahlte Kredite
        toRemove.forEach(activeLoans::remove);

        if (!activeLoans.isEmpty() || !toRemove.isEmpty()) {
            save(); // auch Teilzahlungen sichern
        }
    }

    /**
     * Zahlt Kredit vorzeitig zurück
     */
    public boolean repayLoan(UUID playerUUID) {
        CreditLoan loan = activeLoans.get(playerUUID);
        if (loan == null) {
            return false;
        }

        double remaining = loan.getRemaining();

        if (EconomyManager.withdraw(playerUUID, remaining, TransactionType.LOAN_REPAYMENT,
                de.rolandsw.schedulemc.util.StoredText.of("transaction.loan_repaid", loan.getType().getDisplayName()))) {
            loan.payOff();
            activeLoans.remove(playerUUID);
            de.rolandsw.schedulemc.achievement.AchievementTracker.trackLoanRepayment(playerUUID);

            // Kredit erfolgreich abgeschlossen - verbessert Score
            CreditScoreManager scoreManager = CreditScoreManager.getInstance(server);
            scoreManager.recordLoanCompleted(playerUUID,
                loan.getPrincipal() + loan.getTotalInterest());

            save();
            return true;
        }

        return false;
    }

    public boolean hasActiveLoan(UUID playerUUID) {
        return activeLoans.containsKey(playerUUID);
    }

    @Nullable
    public CreditLoan getLoan(UUID playerUUID) {
        return activeLoans.get(playerUUID);
    }

    public long getCurrentDay() {
        return currentDay;
    }

    // ========== AbstractPersistenceManager Implementation ==========

    @Override
    protected Type getDataType() {
        return new TypeToken<Map<UUID, CreditLoan>>(){}.getType();
    }

    @Override
    protected void onDataLoaded(Map<UUID, CreditLoan> data) {
        activeLoans.clear();

        int invalidCount = 0;
        int correctedCount = 0;

        // NULL CHECK
        if (data == null) {
            LOGGER.warn("Null data loaded for credit loans");
            invalidCount++;  // NOPMD
            return;
        }

        // Check collection size
        if (data.size() > 10000) {
            LOGGER.warn("Credit loans map size ({}) exceeds limit, potential corruption",
                data.size());
            correctedCount++;
        }

        for (Map.Entry<UUID, CreditLoan> entry : data.entrySet()) {
            try {
                UUID playerUUID = entry.getKey();
                CreditLoan loan = entry.getValue();

                // NULL CHECK
                if (playerUUID == null) {
                    LOGGER.warn("Null player UUID in credit loans, skipping");
                    invalidCount++;
                    continue;
                }
                if (loan == null) {
                    LOGGER.warn("Null credit loan for player {}, skipping", playerUUID);
                    invalidCount++;
                    continue;
                }

                activeLoans.put(playerUUID, loan);
            } catch (Exception e) {
                LOGGER.error("Error loading credit loan for player {}", entry.getKey(), e);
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
    protected Map<UUID, CreditLoan> getCurrentData() {
        return new HashMap<>(activeLoans);
    }

    @Override
    protected String getComponentName() {
        return "CreditLoanManager";
    }

    @Override
    protected String getHealthDetails() {
        return activeLoans.size() + " aktive Kredite";
    }

    @Override
    protected void onCriticalLoadFailure() {
        activeLoans.clear();
    }

    /** Drops the singleton so that the next world starts with fresh state and its own data files. */
    public static synchronized void resetInstance() {
        instance = null;
    }
}
