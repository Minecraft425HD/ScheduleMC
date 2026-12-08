package de.rolandsw.schedulemc.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

import java.io.File;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Steuersystem für ScheduleMC
 * - Einkommenssteuer: Progressiv (0%, 10%, 15%, 20%)
 * - Grundsteuer: 100€ pro Chunk pro Monat
 * - Monatliche Abrechnung (alle 7 MC-Tage)
 */
public class TaxManager extends AbstractPersistenceManager<Map<String, Object>> {
    // SICHERHEIT: volatile für Double-Checked Locking Pattern
    private static volatile TaxManager instance;

    // Steuerstufen
    private static final double TAX_FREE_AMOUNT = 10000.0;
    private static final double TAX_BRACKET_1 = 50000.0; // 10%
    private static final double TAX_BRACKET_2 = 100000.0; // 15%
    // Darüber: 20%

    private static final int TAX_PERIOD_DAYS = 7; // 1 Woche

    private final Map<UUID, Long> lastTaxDay = new ConcurrentHashMap<>();
    private final Map<UUID, Double> taxDebt = new ConcurrentHashMap<>();
    private MinecraftServer server;

    private long currentDay = 0;

    private TaxManager(MinecraftServer server) {
        super(
            de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_taxes.json"),
            new GsonBuilder().setPrettyPrinting().create()
        );
        this.server = server;
        load();
    }

    @Override
    protected Type getDataType() {
        return new TypeToken<Map<String, Object>>(){}.getType();
    }

    @Override
    protected void onDataLoaded(Map<String, Object> data) {
        lastTaxDay.clear();
        taxDebt.clear();

        int invalidCount = 0;
        int correctedCount = 0;

        // NULL CHECK
        if (data == null) {
            LOGGER.warn("Null data loaded for tax manager");
            invalidCount++;  // NOPMD
            return;
        }

        // Load lastTaxDay
        Object lastTaxObj = data.get("lastTaxDay");
        if (lastTaxObj instanceof Map<?, ?> rawLastTaxMap) {
            rawLastTaxMap.forEach((k, v) -> {
                if (!(k instanceof String key) || key.isEmpty()) {
                    LOGGER.warn("Null/empty UUID string in lastTaxDay, skipping");
                    return;
                }
                if (!(v instanceof Number num)) {
                    LOGGER.warn("Non-numeric value in lastTaxDay for key {}, skipping", key);
                    return;
                }
                try {
                    UUID playerUUID = UUID.fromString(key);
                    long day = num.longValue();
                    if (day < 0) {
                        LOGGER.warn("Player {} has negative last tax day {}, resetting to 0",
                            playerUUID, day);
                        lastTaxDay.put(playerUUID, 0L);
                    } else {
                        lastTaxDay.put(playerUUID, day);
                    }
                } catch (IllegalArgumentException e) {
                    LOGGER.error("Invalid UUID in lastTaxDay: {}", key, e);
                } catch (Exception e) {
                    LOGGER.error("Error loading lastTaxDay for {}", key, e);
                }
            });
        }

        // Load taxDebt
        Object debtObj = data.get("taxDebt");
        if (debtObj instanceof Map<?, ?> rawDebtMap) {
            rawDebtMap.forEach((k, v) -> {
                if (!(k instanceof String key) || key.isEmpty()) {
                    LOGGER.warn("Null/empty UUID string in taxDebt, skipping");
                    return;
                }
                if (!(v instanceof Number num)) {
                    LOGGER.warn("Non-numeric value in taxDebt for key {}, setting to 0", key);
                    return;
                }
                try {
                    UUID playerUUID = UUID.fromString(key);
                    double debt = num.doubleValue();
                    if (debt < 0) {
                        LOGGER.warn("Player {} has negative tax debt {}, resetting to 0",
                            playerUUID, debt);
                        taxDebt.put(playerUUID, 0.0);
                    } else {
                        taxDebt.put(playerUUID, debt);
                    }
                } catch (IllegalArgumentException e) {
                    LOGGER.error("Invalid UUID in taxDebt: {}", key, e);
                } catch (Exception e) {
                    LOGGER.error("Error loading taxDebt for {}", key, e);
                }
            });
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
    protected Map<String, Object> getCurrentData() {
        Map<String, Object> data = new HashMap<>();  // NOPMD

        Map<String, Long> lastTaxMap = new HashMap<>();  // NOPMD
        lastTaxDay.forEach((k, v) -> lastTaxMap.put(k.toString(), v));
        data.put("lastTaxDay", lastTaxMap);

        Map<String, Double> debtMap = new HashMap<>();  // NOPMD
        taxDebt.forEach((k, v) -> debtMap.put(k.toString(), v));
        data.put("taxDebt", debtMap);

        return data;
    }

    @Override
    protected String getComponentName() {
        return "TaxManager";
    }

    @Override
    protected String getHealthDetails() {
        return lastTaxDay.size() + " players tracked, " + taxDebt.size() + " debts";
    }

    @Override
    protected void onCriticalLoadFailure() {
        lastTaxDay.clear();
        taxDebt.clear();
        LOGGER.warn("TaxManager: Gestartet mit leeren Daten nach kritischem Fehler");
    }

    /**
     * SICHERHEIT: Double-Checked Locking für Thread-Safety
     */
    public static TaxManager getInstance(MinecraftServer server) {
        TaxManager localRef = instance;
        if (localRef == null) {
            synchronized (TaxManager.class) {
                localRef = instance;
                if (localRef == null) {
                    instance = localRef = new TaxManager(server);
                }
            }
        }
        localRef.server = server;
        return localRef;
    }

    /**
     * Tick-Methode
     */
    public void tick(long dayTime) {
        long day = dayTime / 24000L;

        if (day != currentDay) {
            currentDay = day;
            processTaxes();
        }
    }

    /**
     * Berechnet Einkommenssteuer
     */
    public double calculateIncomeTax(double balance) {
        if (balance <= TAX_FREE_AMOUNT) {
            return 0.0;
        }

        double taxable = balance - TAX_FREE_AMOUNT;
        double tax = 0.0;  // NOPMD

        if (taxable <= TAX_BRACKET_1 - TAX_FREE_AMOUNT) {
            // 10% bis 50k
            tax = taxable * 0.10;
        } else if (taxable <= TAX_BRACKET_2 - TAX_FREE_AMOUNT) {
            // 10% bis 50k, dann 15%
            tax = (TAX_BRACKET_1 - TAX_FREE_AMOUNT) * 0.10;
            tax += (taxable - (TAX_BRACKET_1 - TAX_FREE_AMOUNT)) * 0.15;
        } else {
            // 10% bis 50k, 15% bis 100k, dann 20%
            tax = (TAX_BRACKET_1 - TAX_FREE_AMOUNT) * 0.10;
            tax += (TAX_BRACKET_2 - TAX_BRACKET_1) * 0.15;
            tax += (taxable - (TAX_BRACKET_2 - TAX_FREE_AMOUNT)) * 0.20;
        }

        return tax;
    }

    /**
     * Berechnet Grundsteuer: Pauschale pro Grundstück (kein Chunk-Bezug)
     */
    public double calculatePropertyTax(UUID playerUUID) {
        List<PlotRegion> plots = PlotManager.getPlotsByOwner(playerUUID);

        if (plots.isEmpty()) {
            return 0.0;
        }

        double taxPerPlot = ModConfigHandler.COMMON.TAX_PROPERTY_PER_CHUNK.get();
        return plots.size() * taxPerPlot;
    }

    /**
     * Verarbeitet Steuern
     */
    private void processTaxes() {
        Map<UUID, Double> balances = EconomyManager.getAllAccounts();

        for (Map.Entry<UUID, Double> entry : balances.entrySet()) {
            UUID playerUUID = entry.getKey();
            double balance = entry.getValue();

            long lastTax = lastTaxDay.getOrDefault(playerUUID, 0L);
            long daysSince = currentDay - lastTax;

            if (daysSince >= TAX_PERIOD_DAYS) {
                chargeTax(playerUUID, balance);
                lastTaxDay.put(playerUUID, currentDay);
            }
        }

        save();
    }

    /**
     * Zieht Steuern ab
     */
    private void chargeTax(UUID playerUUID, double balance) {
        double incomeTax = calculateIncomeTax(balance) * de.rolandsw.schedulemc.gang.GangEffects.taxMultiplier(playerUUID);
        double propertyTax = calculatePropertyTax(playerUUID);
        double totalTax = incomeTax + propertyTax;

        if (totalTax <= 0) {
            return;
        }

        // Versuche Abbuchung
        if (EconomyManager.withdraw(playerUUID, totalTax, TransactionType.TAX_INCOME, "Monatliche Steuern")) {
            StateAccount.getInstance(server).deposit(totalTax, "Steuern (Einkommen + Grundsteuer)");

            ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
            if (player != null) {
                int plotCount = PlotManager.getPlotsByOwner(playerUUID).size();
                if (incomeTax > 0 && propertyTax > 0) {
                    player.sendSystemMessage(Component.translatable("manager.tax.charged_both",
                        de.rolandsw.schedulemc.util.MoneyText.number(incomeTax, 2),
                        de.rolandsw.schedulemc.util.MoneyText.number(propertyTax, 2),
                        String.valueOf(plotCount),
                        de.rolandsw.schedulemc.util.MoneyText.number(totalTax, 2)
                    ));
                } else if (incomeTax > 0) {
                    player.sendSystemMessage(Component.translatable("manager.tax.charged_income",
                        de.rolandsw.schedulemc.util.MoneyText.number(incomeTax, 2)
                    ));
                } else if (propertyTax > 0) {
                    player.sendSystemMessage(Component.translatable("manager.tax.charged_property",
                        de.rolandsw.schedulemc.util.MoneyText.number(propertyTax, 2),
                        String.valueOf(plotCount)
                    ));
                }
            }
        } else {
            // Schulden aufbauen
            double debt = taxDebt.getOrDefault(playerUUID, 0.0) + totalTax;
            taxDebt.put(playerUUID, debt);

            ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
            if (player != null) {
                player.sendSystemMessage(Component.translatable("manager.tax.payment_failed",
                    de.rolandsw.schedulemc.util.MoneyText.number(totalTax, 2),
                    de.rolandsw.schedulemc.util.MoneyText.number(debt, 2)
                ));
            }
        }
    }

    /**
     * Gibt Steuerschuld zurück
     */
    public double getTaxDebt(UUID playerUUID) {
        return taxDebt.getOrDefault(playerUUID, 0.0);
    }

    /**
     * Zahlt Steuerschuld
     */
    public boolean payTaxDebt(UUID playerUUID) {
        double debt = getTaxDebt(playerUUID);
        if (debt <= 0) {
            return false;
        }

        if (EconomyManager.withdraw(playerUUID, debt, TransactionType.TAX_INCOME, "Steuerschuld-Zahlung")) {
            StateAccount.getInstance(server).deposit(debt, "Steuerschuld");
            taxDebt.remove(playerUUID);
            save();
            return true;
        }

        return false;
    }

    /** Drops the singleton so that the next world starts with fresh state and its own data files. */
    public static synchronized void resetInstance() {
        instance = null;
    }
}
