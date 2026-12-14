package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.events.PoliceCombatRules.Weapon;
import de.rolandsw.schedulemc.npc.life.witness.PerceptionRules;
import de.rolandsw.schedulemc.npc.life.witness.PerceptionService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Schuesse der Polizei, Gegenwehr-Erkennung und Rang in der Einsatzgruppe (Regeln: {@link PoliceCombatRules}). */
public final class PoliceCombat {

    private static final long NOISE_COOLDOWN_TICKS = 40;
    private static final int MAX_TRACER_STEPS = 48;

    /** Spieler-UUID -> Tick, bis zu dem Gegenwehr gilt (nach einem Angriff auf die Polizei). */
    private static final Map<UUID, Long> resistUntil = new ConcurrentHashMap<>();
    /** Polizist-UUID -> Tick des letzten Schussgeraeuschs (schont die Entity-Suche bei Dauerfeuer). */
    private static final Map<UUID, Long> lastNoise = new ConcurrentHashMap<>();

    private PoliceCombat() {
    }

    /** Der Spieler hat die Polizei angegriffen. */
    public static void markResisting(UUID playerUUID, long currentTick) {
        resistUntil.put(playerUUID, currentTick + PoliceCombatRules.RESIST_TICKS);
    }

    /** Gegenwehr: kuerzlich die Polizei angegriffen, oder ab 2 Sternen mit gezogener Waffe. */
    public static boolean isResisting(ServerPlayer player, long currentTick, int stars) {
        Long until = resistUntil.get(player.getUUID());
        if (until != null && until > currentTick) return true;
        return stars >= 2 && NPCKnockoutHandler.isHoldingWeapon(player);
    }

    /** Rang des Polizisten in seiner Einsatzgruppe: 0 = dem Ziel am naechsten. */
    public static int rankOf(CustomNPCEntity npc, ServerPlayer target) {
        Set<UUID> group = PoliceBackupSystem.assignedUnits(target.getUUID());
        if (!(npc.level() instanceof ServerLevel level)) return 0;
        double own = npc.distanceToSqr(target);
        int rank = 0;
        List<UUID> others = new ArrayList<>(group);
        for (UUID id : others) {
            if (id.equals(npc.getUUID())) continue;
            if (level.getEntity(id) instanceof CustomNPCEntity other
                    && !other.getPersistentData().getBoolean("PoliceRetreating")
                    && other.distanceToSqr(target) < own) {
                rank++;
            }
        }
        return rank;
    }

    /** Ein Schuss: Treffer wird ausgewuerfelt (Entfernung, Tempo, Stufe), sonst geht er vorbei. */
    public static void fire(CustomNPCEntity npc, ServerPlayer target, Weapon weapon, int stars) {
        if (!(npc.level() instanceof ServerLevel level)) return;
        double speed = Math.hypot(target.getX() - target.xo, target.getZ() - target.zo);
        double chance = PoliceCombatRules.hitChance(weapon, npc.distanceTo(target), speed, stars,
                ModConfigHandler.COMMON.POLICE_COMBAT_ACCURACY_MULTIPLIER.get());
        boolean hit = npc.getRandom().nextDouble() < chance;
        double damage = weapon.damage * ModConfigHandler.COMMON.POLICE_COMBAT_DAMAGE_MULTIPLIER.get();

        Vec3 from = npc.getEyePosition();
        Vec3 to = target.getEyePosition();
        tracer(level, from, to);
        boolean taser = weapon == Weapon.TASER;
        level.playSound(null, npc.blockPosition(),
                taser ? SoundEvents.LIGHTNING_BOLT_IMPACT : SoundEvents.CROSSBOW_SHOOT,
                SoundSource.HOSTILE, taser ? 0.3f : 1.0f, taser ? 2.0f : 0.6f);

        if (!taser) {
            long now = level.getGameTime();
            Long last = lastNoise.get(npc.getUUID());
            if (last == null || now - last >= NOISE_COOLDOWN_TICKS) {
                lastNoise.put(npc.getUUID(), now);
                PerceptionService.noise(level, npc.position(), PerceptionRules.Noise.GUNSHOT, npc);
            }
        }
        if (!hit) return;

        if (taser) {
            target.hurt(npc.damageSources().mobAttack(npc), (float) damage);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
            target.sendSystemMessage(Component.translatable("event.police.tased"));
        } else {
            target.hurt(npc.damageSources().mobAttack(npc), (float) damage);
        }
    }

    private static void tracer(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (len < 1.0) return;
        int steps = (int) Math.min(MAX_TRACER_STEPS, Math.ceil(len / 1.5));
        for (int i = 1; i <= steps; i++) {
            Vec3 p = from.add(d.scale((double) i / (steps + 1)));
            level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    public static void cleanupPlayer(UUID playerUUID) {
        resistUntil.remove(playerUUID);
    }

    public static void cleanupNpc(UUID policeUUID) {
        lastNoise.remove(policeUUID);
    }
}
