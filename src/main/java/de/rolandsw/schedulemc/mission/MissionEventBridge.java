package de.rolandsw.schedulemc.mission;

import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Verknuepft Forge-Game-Events mit dem PlayerMissionManager.
 *
 * Jedes relevante Spiel-Ereignis ruft trackProgress() auf, damit
 * Spieler-Missionen ihren Fortschritt automatisch tracken koennen.
 *
 * Statische fire*-Methoden erlauben zusaetzliches Tracking aus
 * Paket-Handlern und anderen Klassen ohne Event-Kontext.
 */
@Mod.EventBusSubscriber(modid = "schedulemc", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class MissionEventBridge {

    // ═══════════════════════════════════════════════════════════
    // FORGE EVENT LISTENER
    // ═══════════════════════════════════════════════════════════

    /**
     * Spieler toetet eine lebende Entitaet → enemy_killed
     */
    @SubscribeEvent
    public static void onEntityKill(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim) track(victim, "player_died", 1);
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        track(player, "enemy_killed", 1);
    }

    /**
     * Spieler hebt Item auf → item_collected (Anzahl Items)
     */
    @SubscribeEvent
    public static void onItemPickup(EntityItemPickupEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int count = event.getItem().getItem().getCount();
        track(player, "item_collected", count);
    }

    /**
     * Spieler interagiert mit einem NPC → npc_talked
     */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getTarget() instanceof CustomNPCEntity npc)) return;
        track(player, "npc_talked", 1);
        if (npc.getNpcType() == de.rolandsw.schedulemc.npc.data.NPCType.DRUG_DEALER) {
            track(player, "npc_interaction_dealer", 1);
        }
    }

    /** Spieler stellt etwas her (Werkbank/Ofen etc.) → item_crafted */
    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int count = event.getCrafting().getCount();
        if (count > 0) fireItemCrafted(player, count);
    }

    private static final java.util.Map<java.util.UUID, net.minecraft.world.phys.Vec3> LAST_VEHICLE_POS =
            new java.util.concurrent.ConcurrentHashMap<>();

    /** Fahrer-Strecke aufsummieren → km_driven (pro vollem Kilometer). */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        net.minecraft.world.entity.Entity vehicle = player.getVehicle();
        if (!(vehicle instanceof de.rolandsw.schedulemc.vehicle.entity.vehicle.base.EntityVehicleBase v)
                || !player.equals(v.getDriver())) {
            LAST_VEHICLE_POS.remove(player.getUUID());
            return;
        }
        net.minecraft.world.phys.Vec3 now = vehicle.position();
        net.minecraft.world.phys.Vec3 last = LAST_VEHICLE_POS.put(player.getUUID(), now);
        if (last == null) return;
        double dx = now.x - last.x;
        double dz = now.z - last.z;
        double blocks = Math.sqrt(dx * dx + dz * dz);
        // Teleports / Dimensionssprünge nicht als Fahrstrecke werten
        if (blocks <= 0 || blocks > 20) return;
        MissionTrackingStore store = MissionTrackingStore.getInstance();
        fireKmDriven(player, store.addDrivenDistance(player.getUUID(), blocks / 1000.0));
    }

    /** Aufraeumen beim Logout. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_VEHICLE_POS.remove(event.getEntity().getUUID());
    }

    /**
     * Spieler betritt einen (benannten) Stadtteil zum ersten Mal → district_visited.
     * Wird vom TerritoryTracker aufgerufen.
     */
    public static void onDistrictEntered(ServerPlayer player, String districtName) {
        if (MissionTrackingStore.getInstance().markDistrictVisited(player.getUUID(), districtName)) {
            fireDistrictVisited(player);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // STATISCHE FIRE-METHODEN (fuer Paket-Handler / Manager)
    // ═══════════════════════════════════════════════════════════

    /** Spieler hat erfolgreich Geld eingezahlt (BankDepositPacket). */
    public static void fireBankDeposit(ServerPlayer player) {
        track(player, "bank_deposit", 1);
    }

    /** Spieler hat eine Gang-Mission abgeschlossen (GangActionPacket). */
    public static void fireGangMissionCompleted(ServerPlayer player) {
        track(player, "gang_mission_completed", 1);
    }

    /** Spieler hat einen Raub erfolgreich abgeschlossen. */
    public static void fireRobberyCompleted(ServerPlayer player) {
        track(player, "robbery_completed", 1);
        track(player, "mission_completed", 1);
    }

    /** Spieler hat Geld verdient (z.B. Verkauf, Transaktion). */
    public static void fireMoneyEarned(ServerPlayer player, int amount) {
        if (amount <= 0) return;
        track(player, "money_earned", amount);
        de.rolandsw.schedulemc.gang.mission.GangMissionHooks.earned(player.getUUID(), amount);
    }

    /** Spieler hat ein Item an einen NPC verkauft. */
    public static void fireItemSoldToNpc(ServerPlayer player, int count) {
        track(player, "item_sold_to_npc", count);
    }

    /** Spieler hat ein Paket geliefert. */
    public static void firePackageDelivered(ServerPlayer player) {
        track(player, "package_delivered", 1);
        de.rolandsw.schedulemc.gang.mission.GangMissionHooks.delivered(player.getUUID(), 1);
    }

    /** Spieler hat eine Transaktion abgeschlossen (Bezahlung, Handel). */
    public static void fireTransactionCompleted(ServerPlayer player) {
        track(player, "transaction_completed", 1);
    }

    /** Spieler hat ein Territorium eingenommen. */
    public static void fireTerritoryCapture(ServerPlayer player) {
        track(player, "territory_captured", 1);
    }

    /** Spieler hat einen Stadtteil besucht. */
    public static void fireDistrictVisited(ServerPlayer player) {
        track(player, "district_visited", 1);
    }

    /** Spieler hat ein Item hergestellt. */
    public static void fireItemCrafted(ServerPlayer player, int count) {
        track(player, "item_crafted", count);
    }

    /** Spieler hat km in einem Fahrzeug zurueckgelegt. */
    public static void fireKmDriven(ServerPlayer player, int km) {
        if (km <= 0) return;
        track(player, "km_driven", km);
    }

    /** Beliebiger Tracking-Schluessel (z.B. aus Dialog-Aktionen). */
    public static void fireCustom(ServerPlayer player, String trackingKey, int amount) {
        if (trackingKey == null || trackingKey.isBlank() || amount <= 0) return;
        track(player, trackingKey, amount);
    }

    /** Allgemeiner Mission-Abschluss (bei claimMission). */
    public static void fireMissionCompleted(ServerPlayer player) {
        track(player, "mission_completed", 1);
    }

    // ═══════════════════════════════════════════════════════════
    // HELPER
    // ═══════════════════════════════════════════════════════════

    private static void track(ServerPlayer player, String key, int amount) {
        PlayerMissionManager mgr = PlayerMissionManager.getInstance();
        if (mgr != null) {
            mgr.trackProgress(player, key, amount);
        }
        de.rolandsw.schedulemc.mission.scenario.engine.ScenarioEngine.onEvent(player, key, amount, "");
    }
}
