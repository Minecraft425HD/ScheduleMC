package de.rolandsw.schedulemc.util;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/**
 * Resets all in-memory, world-bound state of ScheduleMC.
 *
 * <p>Managers keep their data in static fields. Without a reset, a world that is opened after another one in the
 * same game session would inherit the data (accounts, plots, gangs ...) of the previous world. The reset runs
 * before a world starts and after it has stopped (after the final save).</p>
 */
public final class WorldLifecycle {

    private static final Logger LOGGER = LogUtils.getLogger();

    private WorldLifecycle() {
    }

    /** Resets all world-bound managers; a failing reset never blocks the others. */
    public static void resetAll() {
        run("PlotManager", de.rolandsw.schedulemc.region.PlotManager::resetForNewWorld);
        run("EconomyManager", de.rolandsw.schedulemc.economy.EconomyManager::resetForNewWorld);
        run("StateAccount", de.rolandsw.schedulemc.economy.StateAccount::resetForNewWorld);
        run("ShopAccountManager", de.rolandsw.schedulemc.economy.ShopAccountManager::resetForNewWorld);
        run("WalletManager", de.rolandsw.schedulemc.economy.WalletManager::resetForNewWorld);
        run("DailyRewardManager", de.rolandsw.schedulemc.managers.DailyRewardManager::resetForNewWorld);
        run("NPCNameRegistry", de.rolandsw.schedulemc.managers.NPCNameRegistry::resetForNewWorld);
        run("NPCEntityRegistry", de.rolandsw.schedulemc.managers.NPCEntityRegistry::clear);
        run("MessageManager", de.rolandsw.schedulemc.messaging.MessageManager::resetForNewWorld);
        run("PlayerTracker", de.rolandsw.schedulemc.player.PlayerTracker::resetForNewWorld);
        run("PlayerSettingsManager", de.rolandsw.schedulemc.player.PlayerSettingsManager::resetForNewWorld);
        run("CrimeManager", de.rolandsw.schedulemc.npc.crime.CrimeManager::resetForNewWorld);
        run("PriceManager", de.rolandsw.schedulemc.economy.PriceManager::resetForNewWorld);
        run("PlotUtilityManager", de.rolandsw.schedulemc.utility.PlotUtilityManager::resetForNewWorld);
        run("TerritoryTracker", de.rolandsw.schedulemc.territory.TerritoryTracker::resetForNewWorld);
        run("FuelBillManager", de.rolandsw.schedulemc.vehicle.fuel.FuelBillManager::resetForNewWorld);
        run("FuelStationRegistry", de.rolandsw.schedulemc.vehicle.fuel.FuelStationRegistry::resetForNewWorld);
        run("VehicleSpawnRegistry", de.rolandsw.schedulemc.vehicle.vehicle.VehicleSpawnRegistry::resetForNewWorld);
        run("TowingYardManager", de.rolandsw.schedulemc.towing.TowingYardManager::resetForNewWorld);
        run("RedemptionQuestManager", de.rolandsw.schedulemc.npc.life.quest.RedemptionQuestManager::resetInstance);
        run("AntiExploitManager", de.rolandsw.schedulemc.economy.AntiExploitManager::resetInstance);
        run("MissionTrackingStore", de.rolandsw.schedulemc.mission.MissionTrackingStore::resetInstance);
        run("NegotiatedDiscounts", de.rolandsw.schedulemc.npc.life.economy.NegotiatedDiscounts::resetForNewWorld);
        run("WarehouseMarketBridge", de.rolandsw.schedulemc.economy.WarehouseMarketBridge::resetForNewWorld);
        run("MembershipManager", de.rolandsw.schedulemc.towing.MembershipManager::resetForNewWorld);
        run("DynamicMarketManager", de.rolandsw.schedulemc.market.DynamicMarketManager::resetForNewWorld);

        // Singletons that bind their data file at construction: drop them so the next world builds new ones
        run("TransactionHistory", de.rolandsw.schedulemc.economy.TransactionHistory::resetInstance);
        run("LoanManager", de.rolandsw.schedulemc.economy.LoanManager::resetInstance);
        run("SavingsAccountManager", de.rolandsw.schedulemc.economy.SavingsAccountManager::resetInstance);
        run("OverdraftManager", de.rolandsw.schedulemc.economy.OverdraftManager::resetInstance);
        run("CreditLoanManager", de.rolandsw.schedulemc.economy.CreditLoanManager::resetInstance);
        run("InterestManager", de.rolandsw.schedulemc.economy.InterestManager::resetInstance);
        run("RecurringPaymentManager", de.rolandsw.schedulemc.economy.RecurringPaymentManager::resetInstance);
        run("TaxManager", de.rolandsw.schedulemc.economy.TaxManager::resetInstance);
        run("CreditScoreManager", de.rolandsw.schedulemc.economy.CreditScoreManager::resetInstance);
        run("EconomyCycle", de.rolandsw.schedulemc.economy.EconomyCycle::resetInstance);
        run("GlobalEconomyTracker", de.rolandsw.schedulemc.economy.GlobalEconomyTracker::resetInstance);
        run("ProducerLevel", de.rolandsw.schedulemc.level.ProducerLevel::resetInstance);
        run("AchievementManager", de.rolandsw.schedulemc.achievement.AchievementManager::resetInstance);
        run("StockTradingTracker", de.rolandsw.schedulemc.npc.bank.StockTradingTracker::resetInstance);
        run("StockMarketData", de.rolandsw.schedulemc.npc.bank.StockMarketData::resetInstance);
        run("TransferLimitTracker", de.rolandsw.schedulemc.npc.bank.TransferLimitTracker::resetInstance);
        run("NPCRelationshipManager", de.rolandsw.schedulemc.npc.personality.NPCRelationshipManager::resetInstance);
        run("BountyManager", de.rolandsw.schedulemc.npc.crime.BountyManager::resetInstance);
        run("EvidenceManager", de.rolandsw.schedulemc.npc.crime.evidence.EvidenceManager::resetInstance);
        run("PrisonManager", de.rolandsw.schedulemc.npc.crime.prison.PrisonManager::resetInstance);
        run("DialogueManager", de.rolandsw.schedulemc.npc.life.dialogue.DialogueManager::resetInstance);
        run("NPCInteractionManager", de.rolandsw.schedulemc.npc.life.social.NPCInteractionManager::resetInstance);
        run("FactionManager", de.rolandsw.schedulemc.npc.life.social.FactionManager::resetInstance);
        run("QuestManager", de.rolandsw.schedulemc.npc.life.quest.QuestManager::resetInstance);
        run("WorldEventManager", de.rolandsw.schedulemc.npc.life.world.WorldEventManager::resetInstance);
        run("DynamicPriceManager", de.rolandsw.schedulemc.npc.life.economy.DynamicPriceManager::resetInstance);
        run("CompanionManager", de.rolandsw.schedulemc.npc.life.companion.CompanionManager::resetInstance);
        run("WitnessManager", de.rolandsw.schedulemc.npc.life.witness.WitnessManager::resetInstance);
        run("TerritoryManager", de.rolandsw.schedulemc.territory.TerritoryManager::resetInstance);
        run("GangManager", de.rolandsw.schedulemc.gang.GangManager::resetInstance);
        run("GangMissionManager", de.rolandsw.schedulemc.gang.mission.GangMissionManager::resetInstance);
        run("ScenarioManager", de.rolandsw.schedulemc.gang.scenario.ScenarioManager::resetInstance);
        run("PlayerMissionManager", de.rolandsw.schedulemc.mission.PlayerMissionManager::resetInstance);
        run("TutorialManager", de.rolandsw.schedulemc.managers.TutorialManager::resetInstance);
        run("LockManager", de.rolandsw.schedulemc.lock.LockManager::resetInstance);
    }

    private static void run(String name, Runnable reset) {
        try {
            reset.run();
        } catch (RuntimeException e) {
            LOGGER.error("World reset of {} failed", name, e);
        }
    }
}
