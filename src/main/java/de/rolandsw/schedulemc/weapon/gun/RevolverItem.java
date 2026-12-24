package de.rolandsw.schedulemc.weapon.gun;

import de.rolandsw.schedulemc.weapon.config.WeaponConfig;
import de.rolandsw.schedulemc.weapon.item.WeaponItems;

public class RevolverItem extends GunItem {
    @Override
    public boolean isTwoHanded() {
        return false;
    }

    public RevolverItem() {
        super(new GunProperties.Builder()
                .durability(300).damage(10).accuracy(0.9).cooldown(15)
                .maxAmmo(6).ammoType(WeaponItems.PISTOL_MAGAZINE.get()).usesMagazines(true).range(80).build());
    }

    @Override
    protected int getConfigRange() {
        return WeaponConfig.REVOLVER_RANGE.get();
    }

    @Override
    public net.minecraft.sounds.SoundEvent shotSound() {
        return de.rolandsw.schedulemc.weapon.sound.WeaponSounds.SHOT_REVOLVER.get();
    }

    @Override
    public net.minecraft.sounds.SoundEvent reloadSound() {
        return de.rolandsw.schedulemc.weapon.sound.WeaponSounds.RELOAD_REVOLVER.get();
    }
}
