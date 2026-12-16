package de.rolandsw.schedulemc.npc.goals;

import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.events.PoliceCombat;
import de.rolandsw.schedulemc.npc.events.PoliceCombatRules;
import de.rolandsw.schedulemc.npc.events.PoliceOrders;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Kampfverhalten eines Polizisten, jeden Tick (der Befehl kommt jede Sekunde aus {@code PoliceAIHandler}):
 * <ul>
 *   <li><b>ENGAGE</b>: halten Druck, naehern sich bis in Waffenreichweite und schiessen.</li>
 *   <li><b>COVER</b>: gehen hinter eine Deckung (Block mit Sichtschutz zum Ziel, 10-25 Bloecke), schauen kurz hervor
 *       und schiessen, dann wieder in Deckung.</li>
 *   <li><b>FLANK</b>: laufen auf eine Flankenposition seitlich/hinter dem Ziel und schiessen von dort.</li>
 *   <li><b>Rueckzug</b>: schwer verletzt - weg vom Ziel, ausser Sicht erholen sich Polizisten langsam.</li>
 * </ul>
 */
public class PoliceCombatGoal extends Goal {

    private static final int REPATH_TICKS = 10;
    private static final int HIDE_TICKS = 30;
    private static final int EXPOSE_TICKS = 50;
    private static final int COVER_SEARCH_TICKS = 60;
    private static final int COVER_RADIUS = 8;
    private static final double COVER_MIN = 10.0;
    private static final double COVER_MAX = 25.0;

    private final CustomNPCEntity npc;
    private PoliceOrders.Combat order;
    private ServerPlayer target;
    private int repath;
    private int nextShotTick;
    private int phaseTick;
    private int coverSearchIn;
    private BlockPos cover;

    public PoliceCombatGoal(CustomNPCEntity npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (npc.getNpcType() != NPCType.POLICE || npc.isDriving()) return false;
        if (npc.getPersistentData().getBoolean("IsKnockedOut")) return false;
        return resolve();
    }

    @Override
    public boolean canContinueToUse() {
        if (npc.getPersistentData().getBoolean("IsKnockedOut")) return false;
        return resolve();
    }

    private boolean resolve() {
        order = PoliceOrders.combatOrder(npc.getUUID());
        if (order == null || npc.level().getServer() == null) return false;
        UUID id = order.target();
        target = npc.level().getServer().getPlayerList().getPlayer(id);
        return target != null && target.level() == npc.level() && target.isAlive();
    }

    @Override
    public void start() {
        repath = 0;
        phaseTick = 0;
        coverSearchIn = 0;
        cover = null;
        nextShotTick = npc.tickCount + 10;
    }

    @Override
    public void stop() {
        npc.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (order == null || target == null) return;
        npc.getLookControl().setLookAt(target, 40.0f, 40.0f);
        double distance = npc.distanceTo(target);
        boolean los = npc.hasLineOfSight(target);

        if (order.retreat()) {
            retreat(los);
            return;
        }
        PoliceCombatRules.Weapon weapon = order.weapon();
        if (weapon == null) return;

        // Beim Nachladen in Deckung gehen (taktisches Nachladen), egal welche Rolle
        boolean reloading = PoliceCombat.isReloading(npc);
        if (reloading && npc.tickCount % 20 == 0) {
            de.rolandsw.schedulemc.npc.overhead.NPCOverhead.status(npc, de.rolandsw.schedulemc.npc.overhead.OverheadStatus.RELOADING);
        }
        boolean exposed = !reloading;
        if (!reloading && order.role() == PoliceCombatRules.Role.COVER) {
            phaseTick = (phaseTick + 1) % (HIDE_TICKS + EXPOSE_TICKS);
            exposed = phaseTick >= HIDE_TICKS;
        }

        if (--repath <= 0) {
            repath = REPATH_TICKS;
            if (reloading) {
                goToCover();
            } else {
                move(weapon, distance, los, exposed);
            }
        }

        if (exposed && los && distance <= weapon.range && npc.tickCount >= nextShotTick
                && PoliceCombat.canFire(npc, weapon)) {
            PoliceCombat.fire(npc, target, weapon, CrimeManager.getWantedLevel(target.getUUID()));
            nextShotTick = npc.tickCount + weapon.intervalTicks + npc.getRandom().nextInt(Math.max(1, weapon.intervalTicks / 3));
        }
    }

    private void move(PoliceCombatRules.Weapon weapon, double distance, boolean los, boolean exposed) {
        switch (order.role()) {
            case COVER -> {
                if (!exposed) {
                    goToCover();
                    return;
                }
                engage(weapon, distance, los);
            }
            case FLANK -> {
                double[] off = PoliceCombatRules.flankOffset(Math.toRadians(target.getYRot()), order.slot() / 2,
                        PoliceCombatRules.FLANK_DISTANCE);
                double fx = target.getX() + off[0];
                double fz = target.getZ() + off[1];
                if (npc.distanceToSqr(fx, npc.getY(), fz) > 9.0) {
                    npc.getNavigation().moveTo(fx, target.getY(), fz, 1.15);
                } else {
                    engage(weapon, distance, los);
                }
            }
            default -> engage(weapon, distance, los);
        }
    }

    /** Ohne Sicht oder ausser Reichweite: naeher ran; sonst Stellung halten. */
    private void engage(PoliceCombatRules.Weapon weapon, double distance, boolean los) {
        if (!los || distance > weapon.range * 0.8) {
            npc.getNavigation().moveTo(target, 1.1);
        } else {
            npc.getNavigation().stop();
        }
    }

    private void goToCover() {
        if (cover == null || --coverSearchIn <= 0) {
            coverSearchIn = COVER_SEARCH_TICKS;
            cover = findCover();
        }
        if (cover != null) {
            npc.getNavigation().moveTo(cover.getX() + 0.5, cover.getY(), cover.getZ() + 0.5, 1.2);
        } else {
            npc.getNavigation().stop();
        }
    }

    /** Naechster Standort im Umkreis, von dem aus das Ziel nicht zu sehen ist (10-25 Bloecke entfernt). */
    private BlockPos findCover() {
        BlockPos origin = npc.blockPosition();
        Vec3 targetEye = target.getEyePosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -COVER_RADIUS; dx <= COVER_RADIUS; dx += 2) {
            for (int dz = -COVER_RADIUS; dz <= COVER_RADIUS; dz += 2) {
                BlockPos p = origin.offset(dx, 0, dz);
                if (!standable(p)) continue;
                double toTarget = Math.sqrt(p.distSqr(target.blockPosition()));
                if (toTarget < COVER_MIN || toTarget > COVER_MAX) continue;
                Vec3 eye = new Vec3(p.getX() + 0.5, p.getY() + 1.6, p.getZ() + 0.5);
                HitResult hit = npc.level().clip(new ClipContext(targetEye, eye,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
                if (hit.getType() == HitResult.Type.MISS) continue; // freie Sicht: keine Deckung
                double d = origin.distSqr(p);
                if (d < bestDist) {
                    bestDist = d;
                    best = p;
                }
            }
        }
        return best;
    }

    private boolean standable(BlockPos p) {
        var level = npc.level();
        return level.getBlockState(p.below()).isSolid()
                && level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir();
    }

    private void retreat(boolean los) {
        if (--repath > 0) return;
        repath = REPATH_TICKS * 2;
        Vec3 away = npc.position().subtract(target.position());
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
        npc.getNavigation().moveTo(npc.getX() + away.x * 20, npc.getY(), npc.getZ() + away.z * 20, 1.3);
        // Ausser Sicht erholen sich Verletzte ein wenig (einmal pro Sekunde)
        if (!los && npc.tickCount % 20 == 0) {
            npc.heal(1.0f);
        }
    }
}
