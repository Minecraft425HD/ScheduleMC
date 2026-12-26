package de.rolandsw.schedulemc.npc.crime;

/**
 * Zahlen fuer den Ladenueberfall (rein, ohne Minecraft-Klassen).
 *
 * <p>Die Kasse eines Haendlers fuellt sich nur aus echten Verkaeufen und ist gedeckelt: ein Ueberfall bringt
 * hoechstens {@link #TILL_CAP}. Das liegt unter der Strafe (3 Sterne, Geldstrafe/Mindeststrafe, Haft),
 * und jeder Laden kann nur einmal pro Spieltag ueberfallen werden. Ein Laden allein reicht also nie zum Reichwerden.</p>
 */
public final class ShopRobberyRules {

    /** Anteil jedes Verkaufs, der in die Kasse fliesst. */
    public static final double TILL_SHARE = 0.15;
    /** Mehr als das liegt nie in der Kasse. */
    public static final int TILL_CAP = 800;
    /** Unter dieser Beute lohnt sich der Ueberfall nicht (Kasse gilt als leer). */
    public static final int MIN_LOOT = 50;
    /** Pro Spieler: Pause zwischen zwei Ueberfaellen (5 Minuten). */
    public static final long PLAYER_COOLDOWN_TICKS = 6000L;

    private ShopRobberyRules() {
    }

    /** Neuer Kassenstand nach einem Verkauf von {@code price}. */
    public static int tillAfterSale(int till, int price) {
        if (price <= 0) return Math.min(TILL_CAP, Math.max(0, till));
        long next = (long) Math.max(0, till) + Math.round(price * TILL_SHARE);
        return (int) Math.min(TILL_CAP, next);
    }

    /** Beute bei einem Ueberfall; 0, wenn die Kasse praktisch leer ist. */
    public static int loot(int till) {
        int available = Math.min(TILL_CAP, Math.max(0, till));
        return available >= MIN_LOOT ? available : 0;
    }

    /** Ein Laden darf einmal pro Spieltag ueberfallen werden. */
    public static boolean shopReady(long lastRobberyDay, long currentDay) {
        return lastRobberyDay < 0 || currentDay > lastRobberyDay;
    }

    public static boolean playerReady(long lastRobberyTick, long nowTick) {
        return lastRobberyTick <= 0 || nowTick - lastRobberyTick >= PLAYER_COOLDOWN_TICKS;
    }
}
