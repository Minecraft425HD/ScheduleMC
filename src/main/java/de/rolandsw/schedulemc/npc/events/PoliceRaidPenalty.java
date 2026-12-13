package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.economy.EconomyController;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.RiskPremium;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.crime.PoliceBalance;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Berechnet und wendet Strafen bei Polizei-Raids an
 *
 * Strafen:
 * - Geldstrafe: 10% vom Kontostand (min. 1.000€)
 * - Fahndungslevel-Erhöhung: Basiert auf gefundenen Items
 * - Gefängnis-Zeit: Wird verdoppelt wenn Kontostand zu niedrig
 */
public class PoliceRaidPenalty {

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Wendet alle Strafen nach einem Raid an.
     *
     * @return die Geldstrafe, die der Raid bereits kassiert hat (wird bei der Festnahme von der Strafe abgezogen)
     */
    public static double applyPenalties(ServerPlayer player, IllegalActivityScanner.ScanResult scanResult) {
        if (!scanResult.hasIllegalActivity()) {
            de.rolandsw.schedulemc.gang.GangEffects.award(player.getUUID(), de.rolandsw.schedulemc.gang.GangXPSource.SURVIVE_POLICE_RAID);
            return 0.0; // Keine illegalen Items gefunden
        }

        // 1. Tat melden: Typ nach Menge, Sterne nach Fund (einmal)
        int wantedIncrease = scanResult.calculateWantedIncrease();
        int currentWanted = CrimeManager.getWantedLevel(player.getUUID());
        de.rolandsw.schedulemc.npc.life.witness.CrimeType raidCrime = (scanResult.largeDrugFound
                || PoliceBalance.isLargeDrugRaid(scanResult.illegalPlantCount, scanResult.totalCashFound))
            ? de.rolandsw.schedulemc.npc.life.witness.CrimeType.DRUG_DEALING_LARGE
            : de.rolandsw.schedulemc.npc.life.witness.CrimeType.DRUG_DEALING_SMALL;
        de.rolandsw.schedulemc.npc.life.witness.CrimeReporter.commitKnown(
            player, raidCrime, player.blockPosition(), null, wantedIncrease);
        if (wantedIncrease > 0) {
            player.sendSystemMessage(Component.translatable(
                "message.police.wanted_level_increased", wantedIncrease
            ));

            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[RAID] Player {} wanted level increased: {} -> {}",
                    player.getName().getString(), currentWanted, currentWanted + wantedIncrease);
            }
        }

        // 2. Berechne Geldstrafe
        double accountBalance = EconomyManager.getBalance(player.getUUID());
        double fine = calculateFine(accountBalance, scanResult.calculateSeverity());

        player.sendSystemMessage(Component.translatable(
            "message.police.raid_header"
        ));
        player.sendSystemMessage(Component.translatable(
            "message.police.raid_found",
            scanResult.illegalPlantCount,
            de.rolandsw.schedulemc.util.MoneyText.number(scanResult.totalCashFound, 0),
            scanResult.illegalItemCount
        ));

        // 3. Geldstrafe vom Konto; was fehlt, wird bei der Festnahme ueber die Haftzeit ausgeglichen
        double paid = 0.0;
        double available = EconomyManager.getBalance(player.getUUID());
        if (available >= fine) {
            EconomyManager.withdraw(player.getUUID(), fine);
            paid = fine;
            player.sendSystemMessage(Component.translatable(
                "message.police.fine_deducted", de.rolandsw.schedulemc.util.MoneyText.number(fine, 2)
            ));
        } else if (available > 0) {
            EconomyManager.withdraw(player.getUUID(), available);
            paid = available;
            player.sendSystemMessage(Component.translatable(
                "message.police.fine_deducted", de.rolandsw.schedulemc.util.MoneyText.number(available, 2)
            ));
        }
        if (paid > 0) {
            de.rolandsw.schedulemc.economy.StateAccount.deposit((int) Math.round(paid), "Police raid fine");
        }

        // ═══════════════════════════════════════════════════════════
        // UDPS INTEGRATION: Notify RiskPremium and EconomyController
        // Raids increase risk premiums → illegal goods become more expensive
        // ═══════════════════════════════════════════════════════════

        // Determine raid reason based on what was found
        if (scanResult.illegalPlantCount > 0) {
            RiskPremium.onRaidOccurred("ILLEGAL_PLANTS");
        } else if (scanResult.illegalItemCount > 0) {
            RiskPremium.onRaidOccurred("MACHINE_CONFISCATION");
        } else {
            RiskPremium.onRaidOccurred("CONTRABAND_FOUND");
        }

        updateGlobalWantedLevel(player.getServer());
        return paid;
    }

    /** Marktwirkung: hoechste Fahndungsstufe aller online Spieler (nicht die eines Einzelfalls). */
    public static void updateGlobalWantedLevel(net.minecraft.server.MinecraftServer server) {
        if (server == null) return;
        java.util.List<Integer> levels = new java.util.ArrayList<>();
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            levels.add(CrimeManager.getWantedLevel(online.getUUID()));
        }
        EconomyController.getInstance().setGlobalWantedLevel(PoliceBalance.globalWantedLevel(levels));
    }

    /**
     * Berechnet Geldstrafe
     * Option C: 10% vom Kontostand (min. 1.000€)
     */
    private static double calculateFine(double accountBalance, int _severity) {
        double percentage = ModConfigHandler.COMMON.POLICE_RAID_ACCOUNT_PERCENTAGE.get();
        double minFine = ModConfigHandler.COMMON.POLICE_RAID_MIN_FINE.get();

        double fine = accountBalance * percentage;

        // Mindeststrafe
        if (fine < minFine) {
            fine = minFine;
        }

        return fine;
    }

}
