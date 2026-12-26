package de.rolandsw.schedulemc.npc.goals;

import de.rolandsw.schedulemc.npc.driving.NPCDrivingScheduler;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Goal: NPC geht zu seiner Arbeitsstätte (einstellbare Zeiten)
 */
public class MoveToWorkGoal extends Goal {

    private final CustomNPCEntity npc;
    private BlockPos workPos;
    private static final double ARRIVAL_THRESHOLD = 2.0D;

    public MoveToWorkGoal(CustomNPCEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (npc.isBusy()) return false;

        // Alle NPCs mit Arbeitsplatz (Bewohner arbeiten nicht, Polizei hat eigene Goals)
        de.rolandsw.schedulemc.npc.data.NPCType type = npc.getNpcData().getNpcType();
        if (type == de.rolandsw.schedulemc.npc.data.NPCType.CITIZEN ||
            type == de.rolandsw.schedulemc.npc.data.NPCType.POLICE) {
            return false;
        }

        // Nur wenn Movement aktiviert ist
        if (!npc.getNpcData().getBehavior().canMove()) {
            return false;
        }

        // Nur wenn eine Work Location gesetzt ist
        BlockPos work = npc.getNpcData().getLocationData().getWorkLocation();
        if (work == null) {
            return false;
        }

        // Prüfe ob Arbeitszeit ist (einstellbare Zeiten)
        Level level = npc.level();
        long dayTime = level.getDayTime() % 24000;
        long workStart = npc.getNpcData().getScheduleData().getWorkStartTime();
        long workEnd = npc.getNpcData().getScheduleData().getWorkEndTime();

        boolean isWorkTime = isTimeBetween(dayTime, workStart, workEnd);

        if (!isWorkTime) {
            return false;
        }

        // Nur wenn NPC nicht bereits bei der Arbeit ist
        this.workPos = work;
        double distanceToWork = npc.position().distanceTo(
            new Vec3(workPos.getX() + 0.5, workPos.getY(), workPos.getZ() + 0.5)
        );

        return distanceToWork > ARRIVAL_THRESHOLD;
    }

    @Override
    public void tick() {
        if (workPos == null) {
            return;
        }

        // Wenn NPC fährt, Scheduler kümmert sich um die Bewegung
        if (npc.isDriving()) {
            return;
        }

        npc.getWalker().walkTo(workPos, npc.getNpcData().getBehavior().getMovementSpeed());
    }

    @Override
    public void start() {
        if (workPos != null) {
            // Versuche Auto zu fahren wenn Ziel weit genug entfernt
            if (NPCDrivingScheduler.canDrive(npc, workPos)) {
                NPCDrivingScheduler.startDriving(npc, workPos);
                return;
            }
            npc.getWalker().walkTo(workPos, npc.getNpcData().getBehavior().getMovementSpeed());
        }
    }

    @Override
    public boolean canContinueToUse() {
        if (npc.isBusy()) return false;

        // Wenn NPC fährt, Goal weiterlaufen lassen bis Fahrt beendet
        if (npc.isDriving()) {
            // Prüfe ob noch Arbeitszeit ist
            Level level = npc.level();
            long dayTime = level.getDayTime() % 24000;
            long workStart = npc.getNpcData().getScheduleData().getWorkStartTime();
            long workEnd = npc.getNpcData().getScheduleData().getWorkEndTime();
            return isTimeBetween(dayTime, workStart, workEnd);
        }

        return canContinueToUseWalking();
    }

    private boolean canContinueToUseWalking() {
        if (workPos == null) {
            return false;
        }

        Level level = npc.level();
        long dayTime = level.getDayTime() % 24000;
        long workStart = npc.getNpcData().getScheduleData().getWorkStartTime();
        long workEnd = npc.getNpcData().getScheduleData().getWorkEndTime();

        boolean isWorkTime = isTimeBetween(dayTime, workStart, workEnd);

        if (!isWorkTime) {
            return false;
        }

        double distanceToWork = npc.position().distanceTo(
            new Vec3(workPos.getX() + 0.5, workPos.getY(), workPos.getZ() + 0.5)
        );

        return distanceToWork > ARRIVAL_THRESHOLD;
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
