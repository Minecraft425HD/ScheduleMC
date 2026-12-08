package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.economy.EconomyController;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.RiskPremium;
import de.rolandsw.schedulemc.economy.items.CashItem;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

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
     * Wendet alle Strafen nach einem Raid an
     */
    public static void applyPenalties(ServerPlayer player, IllegalActivityScanner.ScanResult scanResult) {
        if (!scanResult.hasIllegalActivity()) {
            de.rolandsw.schedulemc.gang.GangEffects.award(player.getUUID(), de.rolandsw.schedulemc.gang.GangXPSource.SURVIVE_POLICE_RAID);
            return; // Keine illegalen Items gefunden
        }

        // 1. Erhöhe Fahndungslevel
        int wantedIncrease = scanResult.calculateWantedIncrease();
        if (wantedIncrease > 0) {
            int currentWanted = CrimeManager.getWantedLevel(player.getUUID());
            long currentDay = player.level().getDayTime() / 24000L;
            CrimeManager.addWantedLevel(player.getUUID(), wantedIncrease, currentDay);

            // WitnessManager: Polizei-Raid registrieren (Polizei ist Zeuge)
            if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                var witnessManager = de.rolandsw.schedulemc.npc.life.witness.WitnessManager.getManager(serverLevel);
                witnessManager.registerCrime(
                    player,
                    de.rolandsw.schedulemc.npc.life.witness.CrimeType.DRUG_DEALING_LARGE,
                    player.blockPosition(),
                    serverLevel,
                    null  // kein spezifisches Opfer
                );

                // NPCLifeSystemIntegration: Crime Event
                var integration = de.rolandsw.schedulemc.npc.life.NPCLifeSystemIntegration.get(serverLevel);
                // Finde einen Polizei-NPC in der Nähe als Zeugen
                var policeNPCs = serverLevel.getEntitiesOfClass(
                    de.rolandsw.schedulemc.npc.entity.CustomNPCEntity.class,
                    player.getBoundingBox().inflate(50),
                    npc -> npc.getNpcType() == de.rolandsw.schedulemc.npc.data.NPCType.POLICE
                );
                if (!policeNPCs.isEmpty()) {
                    integration.onCrimeWitnessed(player,
                        de.rolandsw.schedulemc.npc.life.witness.CrimeType.DRUG_DEALING_LARGE,
                        policeNPCs.get(0));
                }
            }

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

        // 3. Ziehe Geldstrafe ab
        if (EconomyManager.getBalance(player.getUUID()) >= fine) {
            // Genug Geld - ziehe von Konto ab
            EconomyManager.withdraw(player.getUUID(), fine);
            player.sendSystemMessage(Component.translatable(
                "message.police.fine_deducted", de.rolandsw.schedulemc.util.MoneyText.number(fine, 2)
            ));

            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[RAID] Player {} fine: {}€ (Balance: {}€)",
                    player.getName().getString(), fine, accountBalance);
            }
        } else {
            // Nicht genug Geld - ziehe alles ab + verdoppele Gefängnis
            double availableBalance = EconomyManager.getBalance(player.getUUID());
            if (availableBalance > 0) {
                EconomyManager.withdraw(player.getUUID(), availableBalance);
            }

            player.sendSystemMessage(Component.translatable("message.police.insufficient_funds"));
            player.sendSystemMessage(Component.translatable("message.police.balance_confiscated", de.rolandsw.schedulemc.util.MoneyText.number(availableBalance, 2)));
            player.sendSystemMessage(Component.translatable("message.police.sentence_doubled"));

            // Verdopple Gefängnis-Zeit wird in PoliceAIHandler.arrestPlayer() gemacht
            player.getPersistentData().putBoolean("DoublePenalty", true);

            LOGGER.warn("[RAID] Player {} cannot pay fine - jail time doubled",
                player.getName().getString());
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

        // Update global wanted level on EconomyController
        // Uses the player's new wanted level after the raid to influence pricing
        int newWantedLevel = CrimeManager.getWantedLevel(player.getUUID());
        EconomyController.getInstance().setGlobalWantedLevel(newWantedLevel);

        LOGGER.info("[RAID-UDPS] Risk premium notified, global wanted level set to {}",
            newWantedLevel);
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

    /**
     * Prüft ob Spieler genug Geld für Strafe hat
     */
    public static boolean canPayFine(ServerPlayer player, double fine) {
        return EconomyManager.getBalance(player.getUUID()) >= fine;
    }
}
