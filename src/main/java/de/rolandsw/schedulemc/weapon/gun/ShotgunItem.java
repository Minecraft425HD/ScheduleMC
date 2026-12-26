package de.rolandsw.schedulemc.weapon.gun;

import de.rolandsw.schedulemc.weapon.config.WeaponConfig;
import de.rolandsw.schedulemc.weapon.item.WeaponItems;

public class ShotgunItem extends GunItem {
    public ShotgunItem() {
        super(new GunProperties.Builder()
                .durability(600).damage(4).accuracy(0.6).cooldown(25)
                .maxAmmo(8).ammoType(WeaponItems.SHOTGUN_SHELLS.get()).usesMagazines(true).range(30).build());
    }

    @Override
    protected int getConfigRange() {
        return WeaponConfig.SHOTGUN_RANGE.get();
    }

    @Override
    public int pelletsPerShot() {
        return 5;
    }

    @Override
    public net.minecraft.sounds.SoundEvent shotSound() {
        return de.rolandsw.schedulemc.weapon.sound.WeaponSounds.SHOT_SHOTGUN.get();
    }

    @Override
    public net.minecraft.sounds.SoundEvent reloadSound() {
        return de.rolandsw.schedulemc.weapon.sound.WeaponSounds.RELOAD_SHOTGUN.get();
    }
}
