package de.rolandsw.schedulemc.npc.life.witness;

import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.core.EmotionState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Wendet {@link PerceptionRules} auf echte Entities an: Sichtkegel mit Sichtlinie und Gehoer. */
public final class PerceptionService {

    private PerceptionService() {
    }

    /** Sieht {@code observer} das Ziel (Blickfeld, Sichtlinie, Tageszeit, Regen)? */
    public static boolean canSee(LivingEntity observer, Entity target) {
        if (observer.level() != target.level()) return false;
        Vec3 to = target.getEyePosition().subtract(observer.getEyePosition());
        double distance = to.length();
        if (distance > PerceptionRules.DAY_RANGE) return false; // schneller Vorfilter
        double angle = 0.0;
        if (distance > 1.0E-4) {
            double dot = observer.getLookAngle().normalize().dot(to.scale(1.0 / distance));
            angle = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dot))));
        }
        boolean night = PerceptionRules.isNight(observer.level().getDayTime());
        boolean raining = observer.level().isRainingAt(observer.blockPosition());
        if (distance > PerceptionRules.NEAR_RANGE
                && distance > PerceptionRules.sightRange(night, raining)) {
            return false;
        }
        return PerceptionRules.canSee(distance, angle, observer.hasLineOfSight(target), night, raining);
    }

    /**
     * Ein Geraeusch (Schuss, Explosion, Handgemenge): Zivilisten in Hoerweite, die den Verursacher nicht sehen,
     * erschrecken. Mit Schalldaempfer ist die Hoerweite nur 15 Bloecke.
     */
    public static void noise(ServerLevel level, Vec3 pos, PerceptionRules.Noise noise, Entity source) {
        double range = noise.hearingRange();
        AABB box = new AABB(pos, pos).inflate(range);
        for (CustomNPCEntity npc : level.getEntitiesOfClass(CustomNPCEntity.class, box)) {
            if (npc.getLifeData() == null || !PerceptionRules.canHear(noise, npc.position().distanceTo(pos))) continue;
            if (npc.getNpcType() == de.rolandsw.schedulemc.npc.data.NPCType.POLICE) continue;
            float intensity = noise == PerceptionRules.Noise.BRAWL ? 20.0f : 45.0f;
            npc.getLifeData().getEmotions().trigger(EmotionState.FEARFUL, intensity, 300);
        }
    }
}
