package de.rolandsw.schedulemc.npc.goals;

import de.rolandsw.schedulemc.npc.driving.NPCDrivingScheduler;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.pathfinding.NPCTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Goal: NPC geht in seiner Freizeit zu einem von bis zu 10 festgelegten Orten
 * und bleibt dort in einem Umkreis von 15 Blöcken.
 * Alle 5 Minuten wechselt der NPC zufällig zu einem anderen Freizeitort.
 * CITIZEN arbeiten nicht und haben nur Freizeit + Heimzeit.
 */
public class MoveToLeisureGoal extends Goal {

    private final CustomNPCEntity npc;
    private BlockPos targetLeisurePos;
    private BlockPos currentWanderTarget;

    private static final double ARRIVAL_THRESHOLD = 2.0D;
    private static final int LEISURE_RADIUS = 15; // Umkreis von 15 Blöcken
    /** Erst wer weiter weg ist als das, gilt nicht mehr als am Freizeitort. */
    private static final int LEAVE_RADIUS = LEISURE_RADIUS * 2;
    private static final int WANDER_INTERVAL = 200; // Alle 10 Sekunden neuen Wander-Punkt wählen
    private static final int LOCATION_CHANGE_INTERVAL = 6000; // Alle 5 Minuten (6000 Ticks) Freizeitort wechseln

    private int wanderCounter = 0;
    private int locationChangeCounter = 0;
    private boolean atSpot;

    public MoveToLeisureGoal(CustomNPCEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (npc.isBusy()) return false;

        // NICHT für Polizei-NPCs (die haben eigene Goals)
        if (npc.getNpcData().getNpcType() == de.rolandsw.schedulemc.npc.data.NPCType.POLICE) {
            return false;
        }

        // Nur wenn Movement aktiviert ist
        if (!npc.getNpcData().getBehavior().canMove()) {
            return false;
        }

        // Nur wenn mindestens ein Freizeitort gesetzt ist
        List<BlockPos> leisureLocations = npc.getNpcData().getLocationData().getLeisureLocations();
        if (leisureLocations.isEmpty()) {
            return false;
        }

        // Prüfe ob Freizeit ist (nicht Arbeitszeit, nicht Heimzeit)
        if (!isLeisureTime()) {
            return false;
        }

        // Wähle zufälligen Freizeitort aus, wenn noch keiner gewählt wurde
        if (targetLeisurePos == null) {
            targetLeisurePos = leisureLocations.get(ThreadLocalRandom.current().nextInt(leisureLocations.size()));
        }

        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (npc.isBusy()) return false;

        // Wenn NPC fährt, Goal weiterlaufen lassen bis Fahrt beendet
        if (npc.isDriving()) {
            return isLeisureTime();
        }

        // Weitermachen solange es Freizeit ist
        if (!isLeisureTime()) {  // NOPMD
            return false;
        }

        // Weitermachen solange mindestens ein Freizeitort definiert ist
        return !npc.getNpcData().getLocationData().getLeisureLocations().isEmpty();
    }

    @Override
    public void tick() {
        if (targetLeisurePos == null) {
            return;
        }

        // Wenn NPC fährt, Scheduler kümmert sich um die Bewegung
        if (npc.isDriving()) {
            return;
        }

        wanderCounter++;
        locationChangeCounter++;

        // Alle 5 Minuten: Wechsle zu einem anderen Freizeitort
        List<BlockPos> leisureLocations = npc.getNpcData().getLocationData().getLeisureLocations();
        if (locationChangeCounter >= LOCATION_CHANGE_INTERVAL && leisureLocations.size() > 1) {
            locationChangeCounter = 0;
            // Wähle einen anderen Freizeitort (nicht den aktuellen)
            BlockPos newTarget;
            do {
                newTarget = leisureLocations.get(ThreadLocalRandom.current().nextInt(leisureLocations.size()));
            } while (newTarget.equals(targetLeisurePos) && leisureLocations.size() > 1);

            targetLeisurePos = newTarget;
            atSpot = false;
            currentWanderTarget = null; // Reset Wander-Ziel
        }

        // Prüfe ob NPC im Umkreis des Freizeitortes ist
        double distanceToLeisure = npc.position().distanceTo(
            new Vec3(targetLeisurePos.getX() + 0.5, targetLeisurePos.getY(), targetLeisurePos.getZ() + 0.5)
        );

        // Wenn NPC noch nicht am Freizeitort ist, gehe dorthin. Ankommen und Verlassen haben verschiedene Grenzen:
        // an ein und derselben trat ein NPC auf der Stelle, sobald ihn der Weg zum Wander-Punkt über den Rand führte
        double speed = npc.getNpcData().getBehavior().getMovementSpeed();
        if (atSpot && distanceToLeisure > LEAVE_RADIUS) {
            atSpot = false;
            currentWanderTarget = null;
        } else if (!atSpot && distanceToLeisure <= LEISURE_RADIUS) {
            atSpot = true;
            wanderCounter = WANDER_INTERVAL; // gleich weiter zu einem Punkt, statt am Rand stehen zu bleiben
        }
        if (!atSpot) {
            npc.getWalker().walkTo(targetLeisurePos, speed);
        } else {
            // NPC ist am Freizeitort - wandere im Umkreis
            if (wanderCounter >= WANDER_INTERVAL) {
                wanderCounter = 0;
                selectNewWanderTarget();
            }
            // ohne Wander-Punkt weiter bis zur Mitte, statt dort stehen zu bleiben, wo der Umkreis beginnt
            npc.getWalker().walkTo(currentWanderTarget != null ? currentWanderTarget : targetLeisurePos, speed);
        }
    }

    @Override
    public void start() {
        if (targetLeisurePos != null) {
            // Versuche Auto zu fahren wenn Ziel weit genug entfernt
            if (NPCDrivingScheduler.canDrive(npc, targetLeisurePos)) {
                NPCDrivingScheduler.startDriving(npc, targetLeisurePos);
                return;
            }
            npc.getWalker().walkTo(targetLeisurePos, npc.getNpcData().getBehavior().getMovementSpeed());
        }
    }

    @Override
    public void stop() {
        // Stoppe Fahrt falls aktiv
        if (npc.isDriving()) {
            NPCDrivingScheduler.stopDriving(npc);
        }
        npc.getWalker().stop();
        wanderCounter = 0;
        locationChangeCounter = 0;
        targetLeisurePos = null;
        currentWanderTarget = null;
        atSpot = false;
    }

    /**
     * Wählt einen neuen zufälligen Punkt im Umkreis des Freizeitortes
     */
    private void selectNewWanderTarget() {
        if (targetLeisurePos == null) {
            return;
        }

        // Zufälliger Punkt im Umkreis, am liebsten auf einem Gehweg oder Pfad
        for (int attempt = 0; attempt < 10; attempt++) {
            int offsetX = ThreadLocalRandom.current().nextInt(LEISURE_RADIUS * 2 + 1) - LEISURE_RADIUS;
            int offsetZ = ThreadLocalRandom.current().nextInt(LEISURE_RADIUS * 2 + 1) - LEISURE_RADIUS;
            if (offsetX * offsetX + offsetZ * offsetZ > LEISURE_RADIUS * LEISURE_RADIUS) {
                continue;
            }
            currentWanderTarget = targetLeisurePos.offset(offsetX, 0, offsetZ);
            if (npc.level().isEmptyBlock(currentWanderTarget)
                && npc.level().isEmptyBlock(currentWanderTarget.above())
                && NPCTerrain.isPreferred(npc.level(), currentWanderTarget)
                && (isOutdoors(currentWanderTarget) || !isOutdoors(targetLeisurePos))) {
                return;
            }
        }
        currentWanderTarget = null;
    }

    /**
     * Ein Ort im Freien soll nicht in Gebäude führen: hinter Wänden und Gittern liegt oft ein Punkt, den der
     * NPC nicht erreicht und gegen den er dann läuft.
     */
    private boolean isOutdoors(BlockPos pos) {
        return npc.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) <= pos.getY();
    }

    /**
     * Prüft ob gerade Freizeit ist
     */
    private boolean isLeisureTime() {
        Level level = npc.level();
        long dayTime = level.getDayTime() % 24000;

        long workStart = npc.getNpcData().getScheduleData().getWorkStartTime();
        long workEnd = npc.getNpcData().getScheduleData().getWorkEndTime();
        long homeTime = npc.getNpcData().getScheduleData().getHomeTime();

        // Für CITIZEN: Freizeit = NICHT Heimzeit (sie arbeiten nicht)
        // Für alle mit Arbeitsplatz: Freizeit = NICHT Arbeitszeit UND NICHT Heimzeit
        boolean isWorkTime = false;
        if (npc.getNpcData().getNpcType() != de.rolandsw.schedulemc.npc.data.NPCType.CITIZEN
            && npc.getNpcData().getLocationData().getWorkLocation() != null) {
            isWorkTime = isTimeBetween(dayTime, workStart, workEnd);
        }

        boolean isHomeTime;
        // Heimzeit kann über Mitternacht gehen (z.B. 23000 bis workStart)
        if (homeTime > workStart) {
            // Heimzeit geht über Mitternacht (z.B. 23000 bis 0)
            isHomeTime = dayTime >= homeTime || dayTime < workStart;
        } else {
            // Heimzeit geht nicht über Mitternacht
            isHomeTime = isTimeBetween(dayTime, homeTime, workStart);
        }

        return !isWorkTime && !isHomeTime;
    }

    /**
     * Hilfsmethode: Prüft ob eine Zeit zwischen zwei Zeitpunkten liegt
     */
    private boolean isTimeBetween(long time, long start, long end) {
        if (start <= end) {
            return time >= start && time < end;
        } else {
            // Zeit geht über Mitternacht
            return time >= start || time < end;
        }
    }
}
