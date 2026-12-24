package de.rolandsw.schedulemc.weapon.upgrade;

public enum FireModeUpgradeType {
    SINGLE_PRECISION("single_precision", -1),
    BURST("burst", 1),
    AUTO("auto", 2);

    private final String displayName;
    private final int modeIndex;

    FireModeUpgradeType(String displayName, int modeIndex) {
        this.displayName = displayName;
        this.modeIndex = modeIndex;
    }

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component displayName() {
        return net.minecraft.network.chat.Component.translatable("enum.fire_mode_upgrade." + displayName);
    }

    public String getDisplayName() {
        return displayName().getString();
    }
    public int getModeIndex() { return modeIndex; }
}
