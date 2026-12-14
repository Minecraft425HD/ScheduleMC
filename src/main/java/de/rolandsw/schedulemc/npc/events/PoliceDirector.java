package de.rolandsw.schedulemc.npc.events;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.entity.NPCEntities;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.data.MerchantCategory;
import de.rolandsw.schedulemc.npc.data.NPCData;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.witness.PerceptionService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Der Polizei-Director: beobachtet alle gesuchten Spieler, rechnet den Soll-Bestand je Stufe
 * ({@link PoliceDirectorPlan}) und sorgt dafuer, dass genug Einheiten hinter dem Spieler her sind.
 *
 * <ul>
 *   <li>Zuerst werden freie Wach-Polizisten in 100 Bloecken dem Spieler zugewiesen.</li>
 *   <li>Fehlende Einheiten spawnen als <b>temporaere Streifen</b> 60-90 Bloecke entfernt (Config) ausser Sicht.</li>
 *   <li>Ohne Sterne verschwinden die Streifen wieder, sobald sie niemand sieht (oder nach 3 Minuten).</li>
 *   <li>Temporaere Streifen werden nie gespeichert: beim Serverstopp entfernt, nach einem Neustart verworfen.</li>
 * </ul>
 * Die Verfolgung selbst laeuft ueber {@code PoliceAIHandler} (Zustandsautomat) und {@code PolicePursuitGoal}.
 */
@Mod.EventBusSubscriber
public final class PoliceDirector {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TEMP_FLAG = "TempPolice";
    private static final int INTERVAL_TICKS = 40;
    private static final double STATION_UNIT_RADIUS = 100.0;
    private static final int SPAWN_ATTEMPTS = 12;

    /** Temporaere Streifen: NPC-Entity-UUID -> Tick, ab dem sie nicht mehr gebraucht wurden (-1 = gebraucht). */
    private static final Map<UUID, Long> tempUnits = new ConcurrentHashMap<>();
    /** Teilmenge der temporaeren Streifen: SWAT-Einheiten (mehr Lebenspunkte, schwerere Waffen). */
    private static final java.util.Set<UUID> swatUnits = ConcurrentHashMap.newKeySet();

    private PoliceDirector() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer() == null) return;
        if (event.getServer().getTickCount() % INTERVAL_TICKS != 0) return;
        if (!ModConfigHandler.COMMON.POLICE_DIRECTOR_ENABLED.get()) return;
        direct(event.getServer());
    }

    static void direct(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        double multiplier = ModConfigHandler.COMMON.POLICE_DIRECTOR_UNITS_MULTIPLIER.get();
        int cap = ModConfigHandler.COMMON.POLICE_DIRECTOR_MAX_UNITS.get();

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            int stars = CrimeManager.getWantedLevel(id);
            if (stars <= 0) {
                if (PoliceBackupSystem.getActivePoliceCount(id) > 0) {
                    PoliceBackupSystem.cleanup(id);
                    PoliceOrders.clearTarget(id);
                }
                continue;
            }
            if (!(player.level() instanceof ServerLevel level)) continue;

            int desired = PoliceDirectorPlan.desiredUnits(stars, multiplier);
            List<CustomNPCEntity> free = freeStationUnits(player);
            PoliceDirectorPlan.Plan plan = PoliceDirectorPlan.plan(
                desired, PoliceBackupSystem.getActivePoliceCount(id), free.size(), tempUnits.size(), cap);

            free.sort(java.util.Comparator.comparingDouble(player::distanceToSqr));
            for (int i = 0; i < plan.assignExisting(); i++) {
                PoliceBackupSystem.registerPolice(id, free.get(i).getUUID(), false);
            }
            for (int i = 0; i < plan.spawn(); i++) {
                CustomNPCEntity unit = spawnPatrol(level, player, free, false);
                if (unit != null) {
                    PoliceBackupSystem.registerPolice(id, unit.getUUID(), false);
                }
            }
            // SWAT ab 4 Sternen zusaetzlich zu den normalen Streifen
            if (ModConfigHandler.COMMON.POLICE_SWAT_ENABLED.get()) {
                int swatAlive = 0;
                for (UUID unitId : PoliceBackupSystem.assignedUnits(id)) {
                    if (swatUnits.contains(unitId)) swatAlive++;
                }
                int swatSpawn = PoliceDirectorPlan.swatSpawn(PoliceCombatRules.swatUnits(stars), swatAlive,
                    tempUnits.size(), cap);
                for (int i = 0; i < swatSpawn; i++) {
                    CustomNPCEntity unit = spawnPatrol(level, player, free, true);
                    if (unit != null) {
                        PoliceBackupSystem.registerPolice(id, unit.getUUID(), false);
                        PoliceRadio.send(player, "event.radio.swat");
                    }
                }
            }
        }
        despawnUnneeded(server, now);
    }

    private static List<CustomNPCEntity> freeStationUnits(ServerPlayer player) {
        List<CustomNPCEntity> near = new ArrayList<>();
        PoliceAIHandler.getPoliceInRadius(player.position(), STATION_UNIT_RADIUS, near);
        near.removeIf(npc -> PoliceBackupSystem.isPoliceAssigned(npc.getUUID()) || npc.getPersistentData().getBoolean(TEMP_FLAG));
        return near;
    }

    private static CustomNPCEntity spawnPatrol(ServerLevel level, ServerPlayer player, List<CustomNPCEntity> skinSource,
                                               boolean swat) {
        int min = ModConfigHandler.COMMON.POLICE_DIRECTOR_SPAWN_MIN_DISTANCE.get();
        int max = Math.max(min + 1, ModConfigHandler.COMMON.POLICE_DIRECTOR_SPAWN_MAX_DISTANCE.get());
        for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double dist = min + level.random.nextDouble() * (max - min);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
            if (!level.hasChunkAt(new BlockPos(x, 0, z))) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos feet = new BlockPos(x, y, z);
            if (!level.getBlockState(feet.below()).isSolid() || !level.getFluidState(feet.below()).isEmpty()
                    || !level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()) continue;

            CustomNPCEntity unit = NPCEntities.CUSTOM_NPC.get().create(level);
            if (unit == null) return null;
            unit.setPos(x + 0.5, y, z + 0.5);
            // Nicht aus dem Nichts vor den Augen des Spielers auftauchen
            if (player.hasLineOfSight(unit) && dist < min + (max - min) * 0.75) continue;

            String stationSkin = skinSource.isEmpty() ? "default.png" : skinSource.get(0).getNpcData().getSkinFileName();
            String skin = swat ? PoliceSkins.swat(stationSkin) : PoliceSkins.officer(stationSkin);
            String name = swat ? "SWAT" : "Officer";
            NPCData data = new NPCData(name, skin, NPCType.POLICE, MerchantCategory.HARDWARE_STORE);
            unit.setNpcData(data);
            unit.setNpcName(name);
            unit.setSkinFileName(skin);
            unit.getPersistentData().putBoolean(TEMP_FLAG, true);
            if (swat) {
                unit.getAttribute(Attributes.MAX_HEALTH).setBaseValue(PoliceCombatRules.SWAT_MAX_HEALTH);
                unit.setHealth((float) PoliceCombatRules.SWAT_MAX_HEALTH);
                unit.getPersistentData().putBoolean("Swat", true);
                swatUnits.add(unit.getUUID());
            }
            tempUnits.put(unit.getUUID(), -1L);
            if (!level.addFreshEntity(unit)) {
                tempUnits.remove(unit.getUUID());
                swatUnits.remove(unit.getUUID());
                return null;
            }
            LOGGER.debug("[DIRECTOR] spawned patrol {} at {} for {}", unit.getUUID(), feet, player.getName().getString());
            return unit;
        }
        return null;
    }

    private static void despawnUnneeded(MinecraftServer server, long now) {
        Map<UUID, ServerLevel> byId = new HashMap<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (UUID id : tempUnits.keySet()) {
                if (level.getEntity(id) instanceof CustomNPCEntity) byId.put(id, level);
            }
        }
        for (Map.Entry<UUID, Long> entry : new ArrayList<>(tempUnits.entrySet())) {
            UUID unitId = entry.getKey();
            ServerLevel level = byId.get(unitId);
            if (level == null) { // schon weg (entladen/entfernt)
                forget(unitId);
                continue;
            }
            CustomNPCEntity unit = (CustomNPCEntity) level.getEntity(unitId);
            UUID target = PoliceBackupSystem.getAssignedTarget(unitId);
            boolean targetWanted = target != null && CrimeManager.getWantedLevel(target) > 0;

            long unneededSince = entry.getValue();
            if (targetWanted) {
                unneededSince = -1L;
            } else if (unneededSince < 0) {
                unneededSince = now;
            }
            tempUnits.put(unitId, unneededSince);

            double nearest = Double.MAX_VALUE;
            boolean seen = false;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (p.level() != level) continue;
                nearest = Math.min(nearest, p.distanceTo(unit));
                seen |= PerceptionService.canSee(p, unit);
            }
            long ticksUnneeded = unneededSince < 0 ? 0 : now - unneededSince;
            if (PoliceDirectorPlan.shouldDespawn(targetWanted, ticksUnneeded, nearest, seen)) {
                unit.discard();
                forget(unitId);
            }
        }
    }

    private static void forget(UUID unitId) {
        tempUnits.remove(unitId);
        swatUnits.remove(unitId);
        PoliceBackupSystem.cleanupNPC(unitId);
        PoliceOrders.clear(unitId);
    }

    /** Temporaere Streifen werden nicht gespeichert: beim Serverstopp entfernen. */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (UUID id : new ArrayList<>(tempUnits.keySet())) {
                if (level.getEntity(id) instanceof CustomNPCEntity unit) unit.discard();
            }
        }
        tempUnits.clear();
        swatUnits.clear();
    }

    /** Ein geladener temporaerer Polizist, den der Director nicht kennt (Rest eines frueheren Laufs), wird verworfen. */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getEntity() instanceof CustomNPCEntity npc
                && npc.getPersistentData().getBoolean(TEMP_FLAG) && !tempUnits.containsKey(npc.getUUID())) {
            event.setCanceled(true);
        }
    }
}
