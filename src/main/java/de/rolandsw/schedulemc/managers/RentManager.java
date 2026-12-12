package de.rolandsw.schedulemc.managers;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.TransactionType;
import de.rolandsw.schedulemc.util.Tx;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Verwaltet Plot-Vermietungen und automatische Zahlungen
 */
public class RentManager {
    
    private static final Logger LOGGER = LogUtils.getLogger();
    
    /** Ergebnis einer Miet-Aktion. */
    public enum RentResult {
        OK,
        DISABLED,
        ALREADY_RENTED,
        NOT_FOR_RENT,
        NO_OWNER,
        OWN_PLOT,
        NOT_RENTED,
        NOT_RENTER,
        INVALID_DAYS,
        TOO_LONG,
        INSUFFICIENT_FUNDS;

        /** Spielersichtbare Fehlermeldung (leer bei OK). */
        public Component message() {
            return switch (this) {
                case OK -> Component.empty();
                case DISABLED -> Tx.c("§cThe rental system is disabled.");
                case ALREADY_RENTED -> Tx.c("§cThis plot is already rented.");
                case NOT_FOR_RENT -> Component.translatable("message.plot.not_for_rent");
                case NO_OWNER -> Component.translatable("message.plot.not_for_rent");
                case OWN_PLOT -> Tx.c("§cYou cannot rent your own plot.");
                case NOT_RENTED -> Tx.c("§cThis plot is not rented.");
                case NOT_RENTER -> Tx.c("§cYou are not the renter of this plot.");
                case INVALID_DAYS -> Tx.c("§cThe rental period must be between %s and %s days.",
                        ModConfigHandler.COMMON.MIN_RENT_DAYS.get(), ModConfigHandler.COMMON.MAX_RENT_DAYS.get());
                case TOO_LONG -> Tx.c("§cThe total remaining rental period may not exceed %s days.",
                        ModConfigHandler.COMMON.MAX_RENT_DAYS.get());
                case INSUFFICIENT_FUNDS -> Component.translatable("message.plot.insufficient_funds");
            };
        }
    }

    private static final long DAY_MS = 24L * 60 * 60 * 1000;

    /**
     * Vermietet einen Plot
     */
    public static RentResult rentPlot(PlotRegion plot, UUID renterUUID, int days) {
        if (!ModConfigHandler.COMMON.RENT_ENABLED.get()) return RentResult.DISABLED;
        if (plot.isRented()) return RentResult.ALREADY_RENTED;
        if (!plot.isForRent()) return RentResult.NOT_FOR_RENT;

        UUID ownerUUID = plot.getOwnerUUIDAsUUID();
        if (ownerUUID == null) return RentResult.NO_OWNER;
        if (ownerUUID.equals(renterUUID)) return RentResult.OWN_PLOT;

        if (days < ModConfigHandler.COMMON.MIN_RENT_DAYS.get() || days > ModConfigHandler.COMMON.MAX_RENT_DAYS.get()) {
            return RentResult.INVALID_DAYS;
        }

        double totalPrice = plot.getRentPricePerDay() * days;
        if (!EconomyManager.withdraw(renterUUID, totalPrice, TransactionType.PLOT_RENT,
                "Plot rent (" + days + " d): " + plot.getPlotName())) {
            return RentResult.INSUFFICIENT_FUNDS;
        }
        EconomyManager.deposit(ownerUUID, totalPrice, TransactionType.PLOT_RENT,
                "Rent income: " + plot.getPlotName());
        de.rolandsw.schedulemc.achievement.AchievementTracker.trackRentIncome(ownerUUID, totalPrice);

        plot.setRenterUUID(renterUUID.toString());
        plot.setRentEndTime(System.currentTimeMillis() + days * DAY_MS);
        PlotManager.savePlots();

        LOGGER.info("Plot rented: {} to {} for {} days", plot.getPlotId(), renterUUID, days);
        return RentResult.OK;
    }

    /**
     * Verlängert eine bestehende Miete
     */
    public static RentResult extendRent(PlotRegion plot, UUID renterUUID, int additionalDays) {
        if (!ModConfigHandler.COMMON.RENT_ENABLED.get()) return RentResult.DISABLED;
        if (!plot.isRented()) return RentResult.NOT_RENTED;
        if (!plot.getRenterUUID().equals(renterUUID.toString())) return RentResult.NOT_RENTER;
        if (additionalDays < 1) return RentResult.INVALID_DAYS;

        // Gesamtlaufzeit (Rest + Verlängerung) darf das Maximum nicht überschreiten
        long remainingMs = Math.max(0, plot.getRentEndTime() - System.currentTimeMillis());
        long totalDays = (remainingMs + additionalDays * DAY_MS) / DAY_MS;
        if (totalDays > ModConfigHandler.COMMON.MAX_RENT_DAYS.get()) return RentResult.TOO_LONG;

        UUID ownerUUID = plot.getOwnerUUIDAsUUID();
        double totalPrice = plot.getRentPricePerDay() * additionalDays;
        if (!EconomyManager.withdraw(renterUUID, totalPrice, TransactionType.PLOT_RENT,
                "Plot rent extension (" + additionalDays + " d): " + plot.getPlotName())) {
            return RentResult.INSUFFICIENT_FUNDS;
        }
        if (ownerUUID != null) {
            EconomyManager.deposit(ownerUUID, totalPrice, TransactionType.PLOT_RENT,
                    "Rent income: " + plot.getPlotName());
            de.rolandsw.schedulemc.achievement.AchievementTracker.trackRentIncome(ownerUUID, totalPrice);
        }

        plot.setRentEndTime(plot.getRentEndTime() + additionalDays * DAY_MS);
        PlotManager.savePlots();

        LOGGER.info("Rent extended: {} by {} days", plot.getPlotId(), additionalDays);
        return RentResult.OK;
    }

    /**
     * Beendet eine Miete vorzeitig (nur Besitzer oder Admin)
     */
    public static void cancelRent(PlotRegion plot) {
        if (!plot.isRented()) return;

        LOGGER.info("Miete beendet: {}", plot.getPlotId());

        plot.endRent();
        PlotManager.savePlots();
    }
    
    /**
     * Prüft alle Plots auf abgelaufene Mieten
     * Sollte regelmäßig aufgerufen werden (z.B. alle 5 Minuten)
     */
    public static void checkExpiredRents() {
        if (!ModConfigHandler.COMMON.RENT_ENABLED.get()) return;
        if (!ModConfigHandler.COMMON.AUTO_EVICT_EXPIRED.get()) return;
        
        int expired = 0;
        
        for (PlotRegion plot : PlotManager.getPlots()) {
            if (plot.isRentExpired()) {
                LOGGER.info("Miete abgelaufen: {} (Mieter: {})", plot.getPlotId(), plot.getRenterUUID());
                plot.endRent();
                expired++;
            }
        }

        if (expired > 0) {
            PlotManager.savePlots();
            LOGGER.info("Abgelaufene Mieten bereinigt: {}", expired);
        }
    }
    
    /**
     * Gibt alle vermieteten Plots zurück
     */
    public static List<PlotRegion> getRentedPlots() {
        List<PlotRegion> rented = new ArrayList<>();
        for (PlotRegion plot : PlotManager.getPlots()) {
            if (plot.isRented()) {
                rented.add(plot);
            }
        }
        return rented;
    }
    
    /**
     * Gibt alle zur Miete verfügbaren Plots zurück
     */
    public static List<PlotRegion> getAvailableRentPlots() {
        List<PlotRegion> available = new ArrayList<>();
        for (PlotRegion plot : PlotManager.getPlots()) {
            if (plot.isForRent() && !plot.isRented()) {
                available.add(plot);
            }
        }
        return available;
    }
    
    /**
     * Gibt alle Plots zurück die ein Spieler gemietet hat
     */
    public static List<PlotRegion> getPlayerRentedPlots(UUID playerUUID) {
        List<PlotRegion> plots = new ArrayList<>();
        String uuid = playerUUID.toString();
        
        for (PlotRegion plot : PlotManager.getPlots()) {
            if (plot.isRented() && plot.getRenterUUID().equals(uuid)) {
                plots.add(plot);
            }
        }
        return plots;
    }
    
    /**
     * Benachrichtigt Mieter über ablaufende Mieten (z.B. 24h vorher)
     */
    public static void notifyExpiringRents(ServerPlayer player) {
        UUID playerUUID = player.getUUID();
        List<PlotRegion> rentedPlots = getPlayerRentedPlots(playerUUID);
        
        for (PlotRegion plot : rentedPlots) {
            long hoursLeft = plot.getRentHoursLeft();
            
            if (hoursLeft <= 24 && hoursLeft > 0) {
                player.sendSystemMessage(Component.translatable(
                    "message.rent.expiring_warning",
                    plot.getPlotName(),
                    hoursLeft
                ));
            }
        }
    }
    
    /**
     * PERFORMANCE: Berechnet Gesamteinnahmen aus Vermietungen.
     * UUID.toString() einmal aufrufen, currentTimeMillis() vor der Schleife holen.
     */
    public static double calculateRentIncome(UUID ownerUUID) {
        double income = 0;
        String uuid = ownerUUID.toString();
        long now = System.currentTimeMillis(); // PERFORMANCE: Einmal vor der Schleife statt in jeder Iteration

        for (PlotRegion plot : PlotManager.getPlots()) {
            if (plot.getOwnerUUID().equals(uuid) && plot.isRented()) {
                long daysRented = (plot.getRentEndTime() - now) / (1000 * 60 * 60 * 24);
                income += plot.getRentPricePerDay() * daysRented;
            }
        }

        return income;
    }
}
