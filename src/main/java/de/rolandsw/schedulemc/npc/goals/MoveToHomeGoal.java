package de.rolandsw.schedulemc.npc.goals;

import de.rolandsw.schedulemc.npc.driving.NPCDrivingScheduler;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Goal: NPC geht zu seinem Wohnort (einstellbare Zeiten)
 */
public class MoveToHomeGoal extends Goal {

    private final CustomNPCEntity npc;
    private BlockPos homePos;
    private static final double ARRIVAL_THRESHOLD = 2.0D;

    public MoveToHomeGoal(CustomNPCEntity npc) {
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

        // Nur wenn eine Home Location gesetzt ist
        BlockPos home = npc.getNpcData().getLocationData().getHomeLocation();
        if (home == null) {
            return false;
        }

        // Prüfe ob Heimzeit ist (einstellbare Zeiten)
        Level level = npc.level();
        long dayTime = level.getDayTime() % 24000;
        long homeTime = npc.getNpcData().getScheduleData().getHomeTime();
        long workStart = npc.getNpcData().getScheduleData().getWorkStartTime();

        // Heimzeit = ab homeTime bis workStart (kann über Mitternacht gehen)
        boolean isHomeTime = isTimeBetween(dayTime, homeTime, workStart);

        if (!isHomeTime) {
            return false;
        }

        // Nur wenn NPC nicht bereits zu Hause ist
        this.homePos = home;
        double distanceToHome = npc.position().distanceTo(
            new Vec3(homePos.getX() + 0.5, homePos.getY(), homePos.getZ() + 0.5)
        );

        return distanceToHome > ARRIVAL_THRESHOLD;
    }

    @Override
    public boolean canContinueToUse() {
        if (npc.isBusy()) return false;

        // Wenn NPC fährt, Goal weiterlaufen lassen bis Fahrt beendet
        if (npc.isDriving()) {
            Level level = npc.level();
            long dayTime = level.getDayTime() % 24000;
            long homeTime = npc.getNpcData().getScheduleData().getHomeTime();
            long workStart = npc.getNpcData().getScheduleData().getWorkStartTime();
            return isTimeBetween(dayTime, homeTime, workStart);
        }

        // Weitermachen solange es Heimzeit ist und NPC nicht angekommen
        if (homePos == null) {
            return false;
        }

        Level level = npc.level();
        long dayTime = level.getDayTime() % 24000;
        long homeTime = npc.getNpcData().getScheduleData().getHomeTime();
        long workStart = npc.getNpcData().getScheduleData().getWorkStartTime();

        boolean isHomeTime = isTimeBetween(dayTime, homeTime, workStart);

        if (!isHomeTime) {
            return false;
        }

        double distanceToHome = npc.position().distanceTo(
            new Vec3(homePos.getX() + 0.5, homePos.getY(), homePos.getZ() + 0.5)
        );

        return distanceToHome > ARRIVAL_THRESHOLD;
    }

    @Override
    public void tick() {
        if (homePos == null) {
            return;
        }

        // Wenn NPC fährt, Scheduler kümmert sich um die Bewegung
        if (npc.isDriving()) {
            return;
        }

        npc.getWalker().walkTo(homePos, npc.getNpcData().getBehavior().getMovementSpeed());
    }

    @Override
    public void start() {
        if (homePos != null) {
            // Versuche Auto zu fahren wenn Ziel weit genug entfernt
            if (NPCDrivingScheduler.canDrive(npc, homePos)) {
                NPCDrivingScheduler.startDriving(npc, homePos);
                return;
            }
            npc.getWalker().walkTo(homePos, npc.getNpcData().getBehavior().getMovementSpeed());
        }
    }

    @Override
    public void stop() {
        // Stoppe Fahrt falls aktiv
        if (npc.isDriving()) {
            NPCDrivingScheduler.stopDriving(npc);
        }
        npc.getWalker().stop();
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
