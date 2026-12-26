package de.rolandsw.schedulemc.npc.life.behavior;

import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.core.EmotionState;
import de.rolandsw.schedulemc.npc.life.core.NPCLifeData;
import de.rolandsw.schedulemc.npc.pathfinding.NPCPathNavigation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

/**
 * StandardActions - Sammlung von Standard-Verhaltensaktionen
 *
 * Enthält häufig verwendete Aktionen die von NPCs ausgeführt werden können.
 */
public class StandardActions {

    // ═══════════════════════════════════════════════════════════
    // FLEE ACTION
    // ═══════════════════════════════════════════════════════════

    /**
     * FleeAction - NPC flieht vor einer Bedrohung
     */
    public static class FleeAction extends BehaviorAction {

        private static final double FLEE_DISTANCE = 30.0;
        private static final float FLEE_NODE_BUDGET = 2.0F;
        private static final int FLEE_REAIM_TICKS = 20;

        private Vec3 fleeDirection;
        private BlockPos fleeTarget;
        private int stuckCounter = 0;

        public FleeAction() {
            super("flee", "Fliehen", BehaviorPriority.CRITICAL, BehaviorState.FLEEING);
            setMaxDurationSeconds(60); // Max 1 Minute fliehen
        }

        @Override
        public boolean canExecute(CustomNPCEntity npc) {
            NPCLifeData lifeData = npc.getLifeData();
            if (lifeData == null) return false;

            // Kann fliehen wenn: Angst oder niedrige Sicherheit oder Ziel vorhanden
            return lifeData.getEmotions().wouldFlee() ||
                   lifeData.getNeeds().getSafety() < 20 ||
                   (targetEntity != null && targetEntity.isAlive());
        }

        @Override
        public void start(CustomNPCEntity npc) {
            // Fluchtrichtung berechnen - weg vom Ziel
            if (targetEntity != null) {
                Vec3 npcPos = npc.position();
                Vec3 threatPos = targetEntity.position();
                fleeDirection = npcPos.subtract(threatPos).normalize();
            } else {
                // Zufällige Richtung
                fleeDirection = new Vec3(
                    ThreadLocalRandom.current().nextDouble() * 2 - 1,
                    0,
                    ThreadLocalRandom.current().nextDouble() * 2 - 1
                ).normalize();
            }

            // Flucht-Ziel berechnen
            Vec3 fleePos = npc.position().add(fleeDirection.scale(FLEE_DISTANCE));
            fleeTarget = BlockPos.containing(fleePos.x, fleePos.y, fleePos.z);

            // A panic run needs no search around whole streets; a partial route still leads away
            npc.getNavigation().setMaxVisitedNodesMultiplier(FLEE_NODE_BUDGET);
            // Navigation starten
            npc.getNavigation().moveTo(fleeTarget.getX(), fleeTarget.getY(), fleeTarget.getZ(), 1.3);
        }

        @Override
        public boolean tick(CustomNPCEntity npc) {
            // Prüfen ob Ziel erreicht oder sicher
            NPCLifeData lifeData = npc.getLifeData();
            if (lifeData != null && lifeData.getNeeds().getSafety() > 70) {
                return false; // Sicher genug, aufhören zu fliehen
            }

            // Prüfen ob Bedrohung noch aktiv
            if (targetEntity != null) {
                double distance = npc.distanceTo(targetEntity);
                if (distance > FLEE_DISTANCE * 1.5) {
                    return false; // Weit genug entfernt
                }

                // Richtung neu berechnen wenn Bedrohung näher kommt
                if (distance < 10 && (npc.getNavigation().isDone() || npc.tickCount % FLEE_REAIM_TICKS == 0)) {
                    Vec3 npcPos = npc.position();
                    Vec3 threatPos = targetEntity.position();
                    fleeDirection = npcPos.subtract(threatPos).normalize();

                    Vec3 newFleePos = npc.position().add(fleeDirection.scale(FLEE_DISTANCE));
                    fleeTarget = BlockPos.containing(newFleePos.x, newFleePos.y, newFleePos.z);
                    npc.getNavigation().moveTo(fleeTarget.getX(), fleeTarget.getY(), fleeTarget.getZ(), 1.3);
                }
            }

            // Stuck-Detection
            if (npc.getNavigation().isDone() || !npc.getNavigation().isInProgress()) {
                stuckCounter++;
                if (stuckCounter > 20) {
                    // Neue Richtung versuchen
                    fleeDirection = new Vec3(
                        ThreadLocalRandom.current().nextDouble() * 2 - 1,
                        0,
                        ThreadLocalRandom.current().nextDouble() * 2 - 1
                    ).normalize();

                    Vec3 newFleePos = npc.position().add(fleeDirection.scale(FLEE_DISTANCE / 2));
                    fleeTarget = BlockPos.containing(newFleePos.x, newFleePos.y, newFleePos.z);
                    npc.getNavigation().moveTo(fleeTarget.getX(), fleeTarget.getY(), fleeTarget.getZ(), 1.3);
                    stuckCounter = 0;
                }
            } else {
                stuckCounter = 0;
            }

            return true;
        }

        @Override
        public void stop(CustomNPCEntity npc, boolean interrupted) {
            npc.getNavigation().stop();
            npc.getNavigation().setMaxVisitedNodesMultiplier(NPCPathNavigation.NODE_BUDGET);
            stuckCounter = 0;

            // Emotion abklingen lassen
            NPCLifeData lifeData = npc.getLifeData();
            if (lifeData != null && !interrupted) {
                lifeData.getEmotions().trigger(EmotionState.NEUTRAL, 0);
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // TAKE COVER WHILE CALLING THE POLICE
    // ═══════════════════════════════════════════════════════════

    /**
     * A witness who calls the police gets out of the criminal's sight and stays there for the call.
     * The call itself runs in {@code WitnessManager}.
     */
    public static class TakeCoverAction extends BehaviorAction {

        private static final int SEARCH_RADIUS = 12;
        private static final int REPATH_TICKS = 40;

        private BlockPos cover;

        public TakeCoverAction() {
            super("take_cover", "Take cover", BehaviorPriority.CRITICAL, BehaviorState.ALERTING);
            setMaxDurationSeconds(30);
        }

        @Override
        public boolean isEventOnly() {
            return true;
        }

        @Override
        public boolean canExecute(CustomNPCEntity npc) {
            return true;
        }

        @Override
        public void start(CustomNPCEntity npc) {
            cover = findCover(npc);
            walk(npc);
        }

        @Override
        public boolean tick(CustomNPCEntity npc) {
            if (npc.tickCount % REPATH_TICKS == 0 && targetEntity != null) {
                if (cover == null || isSeenFrom(npc, cover)) {
                    cover = findCover(npc);
                }
                walk(npc);
            }
            return true;
        }

        @Override
        public void stop(CustomNPCEntity npc, boolean interrupted) {
            npc.getNavigation().stop();
            cover = null;
        }

        private void walk(CustomNPCEntity npc) {
            if (cover != null) {
                npc.getNavigation().moveTo(cover.getX() + 0.5, cover.getY(), cover.getZ() + 0.5, 1.3);
            } else if (targetEntity != null) {
                Vec3 away = npc.position().subtract(targetEntity.position()).normalize().scale(SEARCH_RADIUS);
                npc.getNavigation().moveTo(npc.getX() + away.x, npc.getY(), npc.getZ() + away.z, 1.3);
            }
        }

        private boolean isSeenFrom(CustomNPCEntity npc, BlockPos pos) {
            Vec3 eye = new Vec3(pos.getX() + 0.5, pos.getY() + 1.6, pos.getZ() + 0.5);
            return npc.level().clip(new ClipContext(targetEntity.getEyePosition(), eye,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, targetEntity)).getType() == HitResult.Type.MISS;
        }

        /** Nearest spot to stand on that the criminal cannot see, or null. */
        private BlockPos findCover(CustomNPCEntity npc) {
            if (targetEntity == null) return null;
            BlockPos origin = npc.blockPosition();
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx += 2) {
                for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz += 2) {
                    BlockPos p = origin.offset(dx, 0, dz);
                    double dist = origin.distSqr(p);
                    if (dist >= bestDist || !npc.level().hasChunkAt(p) || !standable(npc, p) || isSeenFrom(npc, p)) {
                        continue;
                    }
                    bestDist = dist;
                    best = p;
                }
            }
            return best;
        }

        private boolean standable(CustomNPCEntity npc, BlockPos p) {
            var level = npc.level();
            return level.getBlockState(p.below()).isSolid()
                && level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir();
        }
    }

    // ═══════════════════════════════════════════════════════════
    // INVESTIGATE ACTION
    // ═══════════════════════════════════════════════════════════

    /**
     * InvestigateAction - NPC untersucht verdächtige Aktivitäten
     */
    public static class InvestigateAction extends BehaviorAction {

        private BlockPos investigateTarget;
        private int investigateTime = 0;
        private boolean reachedTarget = false;

        public InvestigateAction() {
            super("investigate", "Untersuchen", BehaviorPriority.HIGH, BehaviorState.INVESTIGATING);
            setMaxDurationSeconds(30);
        }

        @Override
        public boolean isEventOnly() {
            return true;
        }

        @Override
        public boolean canExecute(CustomNPCEntity npc) {
            NPCLifeData lifeData = npc.getLifeData();
            if (lifeData == null) return false;

            // Nur mutige und ehrliche NPCs untersuchen
            return lifeData.getTraits().wouldInvestigate() &&
                   !lifeData.getEmotions().wouldFlee();
        }

        @Override
        public void start(CustomNPCEntity npc) {
            investigateTime = 0;
            reachedTarget = false;

            // Ziel bestimmen
            if (targetEntity != null) {
                investigateTarget = targetEntity.blockPosition();
            } else {
                // Zufälliger Punkt in der Nähe
                investigateTarget = npc.blockPosition().offset(
                    ThreadLocalRandom.current().nextInt(10) - 5,
                    0,
                    ThreadLocalRandom.current().nextInt(10) - 5
                );
            }

            // Zum Ziel navigieren
            npc.getNavigation().moveTo(
                investigateTarget.getX(),
                investigateTarget.getY(),
                investigateTarget.getZ(),
                0.8
            );
        }

        @Override
        public boolean tick(CustomNPCEntity npc) {
            // Prüfen ob Ziel erreicht
            if (!reachedTarget) {
                double distance = npc.blockPosition().distSqr(investigateTarget);
                if (distance < 9) { // 3 Blöcke
                    reachedTarget = true;
                    npc.getNavigation().stop();
                }
            }

            if (reachedTarget) {
                investigateTime++;

                // "Untersuchen" - NPC schaut sich um
                if (investigateTime % 20 == 0) {
                    npc.getLookControl().setLookAt(
                        npc.getX() + ThreadLocalRandom.current().nextDouble() * 4 - 2,
                        npc.getY() + 1,
                        npc.getZ() + ThreadLocalRandom.current().nextDouble() * 4 - 2
                    );
                }

                // Nach 5 Sekunden fertig
                if (investigateTime >= 100) {
                    return false;
                }
            }

            return true;
        }

        @Override
        public void stop(CustomNPCEntity npc, boolean interrupted) {
            investigateTime = 0;
            reachedTarget = false;
            investigateTarget = null;

            // Emotion: Leicht misstrauisch bleiben
            NPCLifeData lifeData = npc.getLifeData();
            if (lifeData != null && !interrupted) {
                lifeData.getEmotions().trigger(EmotionState.SUSPICIOUS, 20);
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // HIDE ACTION
    // ═══════════════════════════════════════════════════════════

    /**
     * HideAction - NPC versteckt sich vor Gefahr
     */
    public static class HideAction extends BehaviorAction {

        private BlockPos hideSpot;
        private boolean isHiding = false;

        public HideAction() {
            super("hide", "Verstecken", BehaviorPriority.HIGH, BehaviorState.HIDING);
            setMaxDurationSeconds(120); // Max 2 Minuten verstecken
        }

        @Override
        public boolean canExecute(CustomNPCEntity npc) {
            NPCLifeData lifeData = npc.getLifeData();
            if (lifeData == null) return false;

            // Ängstliche NPCs verstecken sich eher
            return lifeData.getNeeds().getSafety() < 40 &&
                   lifeData.getTraits().getCourage() < 0;
        }

        @Override
        public void start(CustomNPCEntity npc) {
            isHiding = false;

            // Versteck-Punkt suchen (Zuhause oder geschlossener Raum)
            var homePos = npc.getNpcData().getLocationData().getHomeLocation();
            if (homePos != null) {
                hideSpot = homePos;
            } else {
                // Irgendwo in der Nähe mit Deckung
                hideSpot = findNearbyHideSpot(npc);
            }

            if (hideSpot != null) {
                npc.getNavigation().moveTo(hideSpot.getX(), hideSpot.getY(), hideSpot.getZ(), 1.2);
            }
        }

        private BlockPos findNearbyHideSpot(CustomNPCEntity npc) {
            // Vereinfacht: Geh 10-20 Blöcke in eine Richtung
            int dx = ThreadLocalRandom.current().nextInt(20) - 10;
            int dz = ThreadLocalRandom.current().nextInt(20) - 10;
            return npc.blockPosition().offset(dx, 0, dz);
        }

        @Override
        public boolean tick(CustomNPCEntity npc) {
            if (!isHiding) {
                // Noch auf dem Weg zum Versteck
                if (hideSpot != null && npc.blockPosition().distSqr(hideSpot) < 4) {
                    isHiding = true;
                    npc.getNavigation().stop();
                }
            }

            // Wenn versteckt, warten bis sicher
            if (isHiding) {
                NPCLifeData lifeData = npc.getLifeData();
                if (lifeData != null && lifeData.getNeeds().getSafety() > 60) {
                    return false; // Sicher genug, aufhören
                }
            }

            return true;
        }

        @Override
        public void stop(CustomNPCEntity npc, boolean interrupted) {
            isHiding = false;
            hideSpot = null;
        }
    }

    // ═══════════════════════════════════════════════════════════
    // IDLE ACTION
    // ═══════════════════════════════════════════════════════════

    /**
     * IdleAction - NPC tut nichts besonderes
     */
    public static class IdleAction extends BehaviorAction {

        public IdleAction() {
            super("idle", "Ruhend", BehaviorPriority.LOWEST, BehaviorState.IDLE);
        }

        @Override
        public boolean canExecute(CustomNPCEntity npc) {
            return true; // Kann immer ausgeführt werden
        }

        @Override
        public void start(CustomNPCEntity npc) {
            // Nichts besonderes
        }

        @Override
        public boolean tick(CustomNPCEntity npc) {
            // Idle bleibt aktiv bis etwas anderes passiert
            return true;
        }

        @Override
        public void stop(CustomNPCEntity npc, boolean interrupted) {
            // Nichts besonderes
        }
    }

    // ═══════════════════════════════════════════════════════════
    // FACTORY METHOD
    // ═══════════════════════════════════════════════════════════

    /**
     * Erstellt und registriert alle Standard-Aktionen für einen NPC
     */
    public static void registerAllStandardActions(NPCBehaviorEngine engine) {
        engine.registerAction(new FleeAction());
        engine.registerAction(new TakeCoverAction());
        engine.registerAction(new InvestigateAction());
        engine.registerAction(new HideAction());
        engine.registerAction(new IdleAction());
    }
}
