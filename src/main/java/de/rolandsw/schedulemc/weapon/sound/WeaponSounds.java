package de.rolandsw.schedulemc.weapon.sound;

import de.rolandsw.schedulemc.ScheduleMC;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class WeaponSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ScheduleMC.MOD_ID);

    // Schuesse
    public static final RegistryObject<SoundEvent> SHOT_PISTOL = register("weapon_shot_pistol");
    public static final RegistryObject<SoundEvent> SHOT_REVOLVER = register("weapon_shot_revolver");
    public static final RegistryObject<SoundEvent> SHOT_MP5 = register("weapon_shot_mp5");
    public static final RegistryObject<SoundEvent> SHOT_AK47 = register("weapon_shot_ak47");
    public static final RegistryObject<SoundEvent> SHOT_SHOTGUN = register("weapon_shot_shotgun");
    public static final RegistryObject<SoundEvent> SHOT_SNIPER = register("weapon_shot_sniper");
    public static final RegistryObject<SoundEvent> SHOT_SILENCED = register("weapon_shot_silenced");
    // Mechanik
    public static final RegistryObject<SoundEvent> EMPTY_CLICK = register("weapon_empty_click");
    public static final RegistryObject<SoundEvent> MODE_SWITCH = register("weapon_mode_switch");
    public static final RegistryObject<SoundEvent> MOUNT = register("weapon_mount");
    public static final RegistryObject<SoundEvent> RELOAD_PISTOL = register("weapon_reload_pistol");
    public static final RegistryObject<SoundEvent> RELOAD_RIFLE = register("weapon_reload_rifle");
    public static final RegistryObject<SoundEvent> RELOAD_SHOTGUN = register("weapon_reload_shotgun");
    public static final RegistryObject<SoundEvent> RELOAD_REVOLVER = register("weapon_reload_revolver");
    // Einschlaege
    public static final RegistryObject<SoundEvent> IMPACT_BLOCK = register("weapon_impact_block");
    public static final RegistryObject<SoundEvent> IMPACT_FLESH = register("weapon_impact_flesh");
    // Granaten
    public static final RegistryObject<SoundEvent> GRENADE_THROW = register("weapon_grenade_throw");
    public static final RegistryObject<SoundEvent> GRENADE_FRAG = register("weapon_grenade_frag");
    public static final RegistryObject<SoundEvent> GRENADE_FLASH = register("weapon_grenade_flash");
    public static final RegistryObject<SoundEvent> GRENADE_SMOKE = register("weapon_grenade_smoke");
    // Nahkampf
    public static final RegistryObject<SoundEvent> HIT_BAT = register("weapon_hit_bat");
    public static final RegistryObject<SoundEvent> HIT_KNIFE = register("weapon_hit_knife");
    public static final RegistryObject<SoundEvent> HIT_MACHETE = register("weapon_hit_machete");

    /** Fuer alle in der Naehe hoerbar, auch fuer den Ausloesenden selbst (serverseitig aufrufen). */
    public static void play(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity at,
                            SoundEvent sound, net.minecraft.sounds.SoundSource source, float volume) {
        level.playSound(null, at.getX(), at.getY(), at.getZ(), sound, source, volume,
                0.95F + level.random.nextFloat() * 0.1F);
    }

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                new ResourceLocation(ScheduleMC.MOD_ID, name)));
    }
}
