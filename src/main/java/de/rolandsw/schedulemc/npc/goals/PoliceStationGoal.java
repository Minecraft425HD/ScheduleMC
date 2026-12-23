package de.rolandsw.schedulemc.npc.goals;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Goal: Polizist bleibt an der Polizeistation (wenn KEINE Patrouillenpunkte gesetzt sind)
 * - Geht zur Polizeistation
 * - Bleibt dort für konfigurierte Zeit (Standard 5 Minuten)
 * - Bewegt sich asynchron im konfigurierbaren Radius (Standard 10 Blöcke)
 * - Nach Wartezeit: Erneuert die Wartezeit und bleibt weiter an der Station
 */
public class PoliceStationGoal extends Goal {

    private final CustomNPCEntity npc;
    private BlockPos stationPos;
    private BlockPos wanderTarget;
    private static final double ARRIVAL_THRESHOLD = 2.0D;
    private int wanderTickCounter = 0;
    private static final int WANDER_INTERVAL = 200; // Alle 10 Sekunden neues Wander-Ziel
    private boolean hasArrived = false;

    public PoliceStationGoal(CustomNPCEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        // NUR für Polizei-NPCs aktiv
        if (npc.getNpcData().getNpcType() != de.rolandsw.schedulemc.npc.data.NPCType.POLICE) {
            return false;
        }

        // Nur wenn Movement aktiviert ist
        if (!npc.getNpcData().getBehavior().canMove()) {
            return false;
        }

        // Nur wenn eine Polizeistation gesetzt ist
        BlockPos station = npc.getNpcData().getPoliceData().getPoliceStation();
        if (station == null) {
            return false;
        }

        // NUR aktiv wenn KEINE Patrouillenpunkte gesetzt sind
        // (Wenn Patrouillenpunkte existieren, übernimmt PolicePatrolGoal)
        if (!npc.getNpcData().getPoliceData().getPatrolPoints().isEmpty()) {
            return false;
        }

        this.stationPos = station;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (stationPos == null) {
            return false;
        }

        // Prüfe ob Patrouillenpunkte hinzugefügt wurden (dann stoppen)
        if (!npc.getNpcData().getPoliceData().getPatrolPoints().isEmpty()) {
            return false;
        }

        // Wenn angekommen, prüfe ob Wartezeit abgelaufen
        if (hasArrived) {
            long currentTime = npc.level().getGameTime();
            long arrivalTime = npc.getNpcData().getPoliceData().getStationArrivalTime();
            long waitTimeTicks = ModConfigHandler.COMMON.POLICE_STATION_WAIT_MINUTES.get() * 60 * 20; // Minuten → Ticks

            if (currentTime - arrivalTime >= waitTimeTicks) {
                // Wartezeit vorbei - erneuere Wartezeit und bleibe an Station
                npc.getNpcData().getPoliceData().setStationArrivalTime(currentTime);
            }
        }

        return true;
    }

    @Override
    public void start() {
        if (stationPos != null) {
            hasArrived = false;
            wanderTickCounter = 0;
            wanderTarget = null;

            // Gehe zur Polizeistation
            npc.getWalker().walkTo(stationPos, npc.getNpcData().getBehavior().getMovementSpeed());
        }
    }

    @Override
    public void tick() {
        if (stationPos == null) {
            return;
        }

        wanderTickCounter++;

        // Prüfe ob am Ziel angekommen
        double distanceToStation = npc.position().distanceTo(
            new Vec3(stationPos.getX() + 0.5, stationPos.getY(), stationPos.getZ() + 0.5)
        );

        if (!hasArrived && distanceToStation <= ARRIVAL_THRESHOLD) {
            // Gerade angekommen - speichere Ankunftszeit
            hasArrived = true;
            npc.getNpcData().getPoliceData().setStationArrivalTime(npc.level().getGameTime());
            npc.getWalker().stop();
        }

        double speed = npc.getNpcData().getBehavior().getMovementSpeed();
        if (hasArrived) {
            // An der Station - wandere im Radius herum
            if (wanderTickCounter >= WANDER_INTERVAL) {
                wanderTickCounter = 0;
                setNewWanderTarget();
            }
            if (wanderTarget != null) {
                npc.getWalker().walkTo(wanderTarget, speed * 0.8); // Etwas langsamer beim Wandern
            }
        } else {
            npc.getWalker().walkTo(stationPos, speed);
        }
    }

    @Override
    public void stop() {
        npc.getWalker().stop();
        wanderTickCounter = 0;
        stationPos = null;
        wanderTarget = null;
        hasArrived = false;
    }

    /**
     * Setzt ein neues Wander-Ziel im konfigurierten Radius um die Polizeistation
     */
    private void setNewWanderTarget() {
        if (stationPos == null) {
            return;
        }

        int radius = ModConfigHandler.COMMON.POLICE_STATION_RADIUS.get();

        // Zufällige Position im Radius
        int offsetX = ThreadLocalRandom.current().nextInt(radius * 2 + 1) - radius;
        int offsetZ = ThreadLocalRandom.current().nextInt(radius * 2 + 1) - radius;

        wanderTarget = stationPos.offset(offsetX, 0, offsetZ);
    }
}
