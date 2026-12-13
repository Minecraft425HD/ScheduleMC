package de.rolandsw.schedulemc.npc.goals;

import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.events.PoliceOrders;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Verfolgung als Goal (hoehere Prioritaet als Patrouille und Wache): Der Polizist laeuft zum befohlenen Ziel.
 * Der Befehl kommt aus {@code PoliceAIHandler}/{@code PoliceDirector} ueber {@link PoliceOrders}; weit entfernte Ziele
 * (ueber der Pfadreichweite) werden in Teilstrecken angelaufen.
 */
public class PolicePursuitGoal extends Goal {

    private static final double SPEED = 1.2;
    private static final double LEG_LENGTH = 24.0;
    private static final int REPATH_TICKS = 10;

    private final CustomNPCEntity npc;
    private ServerPlayer target;
    private int repath;

    public PolicePursuitGoal(CustomNPCEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (npc.getNpcType() != NPCType.POLICE || npc.isDriving()) return false;
        if (npc.getPersistentData().getBoolean("IsKnockedOut")) return false;
        target = resolveTarget();
        return target != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (npc.getPersistentData().getBoolean("IsKnockedOut")) return false;
        target = resolveTarget();
        return target != null;
    }

    private ServerPlayer resolveTarget() {
        UUID id = PoliceOrders.chaseTarget(npc.getUUID());
        if (id == null || npc.level().getServer() == null) return null;
        ServerPlayer player = npc.level().getServer().getPlayerList().getPlayer(id);
        return player != null && player.level() == npc.level() && player.isAlive() ? player : null;
    }

    @Override
    public void start() {
        repath = 0;
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (target == null) return;
        if (--repath > 0) return;
        repath = REPATH_TICKS;
        double distance = npc.distanceTo(target);
        if (distance <= LEG_LENGTH) {
            npc.getNavigation().moveTo(target, SPEED);
            return;
        }
        // Weit weg: Teilstrecke in Richtung Ziel (Pfadsuche reicht nur wenige Bloecke weit)
        Vec3 to = target.position().subtract(npc.position()).normalize().scale(LEG_LENGTH);
        npc.getNavigation().moveTo(npc.getX() + to.x, target.getY(), npc.getZ() + to.z, SPEED);
    }
}
