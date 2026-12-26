package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.events.PoliceCombatRules.Weapon;
import de.rolandsw.schedulemc.npc.life.witness.PerceptionRules;
import de.rolandsw.schedulemc.npc.life.witness.PerceptionService;
import de.rolandsw.schedulemc.weapon.gun.GunItem;
import de.rolandsw.schedulemc.weapon.item.WeaponItems;
import de.rolandsw.schedulemc.weapon.sound.WeaponSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Schuesse der Polizei mit den echten Waffen des Mods, Gegenwehr-Erkennung und Rang in der Einsatzgruppe (Regeln: {@link PoliceCombatRules}). */
public final class PoliceCombat {

    private static final long NOISE_COOLDOWN_TICKS = 40;

    /** Spieler-UUID -> Tick, bis zu dem Gegenwehr gilt (nach einem Angriff auf die Polizei). */
    private static final Map<UUID, Long> resistUntil = new ConcurrentHashMap<>();
    /** Polizist-UUID -> Tick des letzten Schussgeraeuschs (schont die Entity-Suche bei Dauerfeuer). */
    private static final Map<UUID, Long> lastNoise = new ConcurrentHashMap<>();
    /** Polizist-UUID -> Magazin der gerade gefuehrten Waffe. */
    private static final Map<UUID, PoliceMagazine> magazines = new ConcurrentHashMap<>();

    private PoliceCombat() {
    }

    /** Der Spieler hat die Polizei angegriffen. */
    public static void markResisting(UUID playerUUID, long currentTick) {
        resistUntil.put(playerUUID, currentTick + PoliceCombatRules.RESIST_TICKS);
        PoliceSurrender.cancel(playerUUID); // wer angreift, ergibt sich nicht mehr
    }

    /** Beendet die Gegenwehr (Kapitulation, Festnahme, Tod). */
    public static void clearResisting(UUID playerUUID) {
        resistUntil.remove(playerUUID);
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

    /** Die echte Mod-Waffe zu einer Waffenklasse der Polizei. */
    public static GunItem gunFor(Weapon weapon) {
        return (GunItem) switch (weapon) {
            case RUBBER, PISTOL -> WeaponItems.PISTOL.get();
            case SMG -> WeaponItems.MP5.get();
            case SHOTGUN -> WeaponItems.SHOTGUN.get();
            case RIFLE -> WeaponItems.AK47.get();
        };
    }

    private static PoliceMagazine magazine(CustomNPCEntity npc, Weapon weapon) {
        PoliceMagazine m = magazines.get(npc.getUUID());
        if (m == null || m.weapon() != weapon) {
            m = new PoliceMagazine(weapon, gunFor(weapon).getProperties().getMaxAmmo());
            magazines.put(npc.getUUID(), m);
        }
        return m;
    }

    /** Hat der Polizist Munition im Magazin (und laedt nicht gerade nach)? */
    public static boolean canFire(CustomNPCEntity npc, Weapon weapon) {
        return magazine(npc, weapon).canFire(npc.level().getGameTime());
    }

    /** Laedt der Polizist gerade nach? (Dann sucht er Deckung.) */
    public static boolean isReloading(CustomNPCEntity npc) {
        PoliceMagazine m = magazines.get(npc.getUUID());
        return m != null && m.isReloading(npc.level().getGameTime());
    }

    /** Nimmt die Waffe in die Hand (sichtbar im Renderer); die Beamten lassen sie nie fallen. */
    public static void equip(CustomNPCEntity npc, Weapon weapon) {
        GunItem gun = gunFor(weapon);
        if (npc.getMainHandItem().getItem() != gun) {
            npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(gun));
            npc.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
        }
    }

    /** Steckt die Waffe weg, sobald der Kampf vorbei ist (Wach-Polizisten werden gespeichert). */
    public static void holster(CustomNPCEntity npc) {
        if (npc.getMainHandItem().getItem() instanceof GunItem) {
            npc.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        magazines.remove(npc.getUUID());
    }

    /**
     * Ein Schuss mit der echten Waffe: Geschosse, Schaden, Reichweite und Schussgeraeusch wie beim Spieler.
     * Getroffen wird physikalisch (kein Wuerfelwurf); die Polizei zielt auf die aktuelle Position und haelt nicht vor.
     */
    public static void fire(CustomNPCEntity npc, ServerPlayer target, Weapon weapon, int stars) {
        if (!(npc.level() instanceof ServerLevel level)) return;
        Vec3 from = npc.getEyePosition();
        Vec3 aimPoint = target.position().add(0, target.getBbHeight() * 0.65, 0);
        Vec3 aim = aimPoint.subtract(from).normalize();
        double spread = PoliceCombatRules.spread(weapon, npc.distanceTo(target), stars,
                ModConfigHandler.COMMON.POLICE_COMBAT_ACCURACY_MULTIPLIER.get());
        Item ammo = weapon == Weapon.RUBBER ? WeaponItems.AMMO_RUBBER.get() : WeaponItems.AMMO_STANDARD.get();
        gunFor(weapon).shootAs(level, npc, aim, ammo,
                ModConfigHandler.COMMON.POLICE_COMBAT_DAMAGE_MULTIPLIER.get().floatValue(), spread);

        long now = level.getGameTime();
        if (magazine(npc, weapon).shot(now)) {
            level.playSound(null, npc.getX(), npc.getY(), npc.getZ(),
                    gunFor(weapon).reloadSound(), SoundSource.HOSTILE, 1.0F, 1.0F);
        }
        Long last = lastNoise.get(npc.getUUID());
        if (last == null || now - last >= NOISE_COOLDOWN_TICKS) {
            lastNoise.put(npc.getUUID(), now);
            PerceptionService.noise(level, npc.position(), PerceptionRules.Noise.GUNSHOT, npc);
        }
    }

    public static void cleanupPlayer(UUID playerUUID) {
        resistUntil.remove(playerUUID);
        PoliceSurrender.forget(playerUUID);
    }

    public static void cleanupNpc(UUID policeUUID) {
        lastNoise.remove(policeUUID);
        magazines.remove(policeUUID);
    }
}
