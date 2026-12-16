package de.rolandsw.schedulemc.npc.events;

/**
 * Magazin eines Polizisten (rein): jeder Schuss verbraucht Munition, ein leeres Magazin loest das Nachladen aus,
 * waehrenddessen darf nicht geschossen werden.
 */
public final class PoliceMagazine {

    private final PoliceCombatRules.Weapon weapon;
    private final int capacity;
    private int ammo;
    private long reloadUntil = -1;

    public PoliceMagazine(PoliceCombatRules.Weapon weapon, int capacity) {
        this.weapon = weapon;
        this.capacity = Math.max(1, capacity);
        this.ammo = this.capacity;
    }

    public PoliceCombatRules.Weapon weapon() {
        return weapon;
    }

    public int ammo() {
        return ammo;
    }

    public boolean isReloading(long now) {
        return reloadUntil >= 0 && now < reloadUntil;
    }

    /** Darf jetzt geschossen werden? Beendet ein abgelaufenes Nachladen (Magazin wieder voll). */
    public boolean canFire(long now) {
        if (reloadUntil >= 0) {
            if (now < reloadUntil) return false;
            reloadUntil = -1;
            ammo = capacity;
        }
        return ammo > 0;
    }

    /** Verbraucht eine Patrone; ist das Magazin leer, beginnt das Nachladen. @return true wenn jetzt nachgeladen wird */
    public boolean shot(long now) {
        ammo = Math.max(0, ammo - 1);
        if (ammo == 0) {
            reloadUntil = now + weapon.reloadTicks;
            return true;
        }
        return false;
    }
}
