package de.rolandsw.schedulemc.mission;

/**
 * Kategorie einer Spieler-Mission.
 */
public enum MissionCategory {
    MAIN("Main missions", "gui.missions.tab_main"),
    SIDE("Side missions", "gui.missions.tab_side");

    private final String displayName;
    private final String translationKey;

    MissionCategory(String displayName, String translationKey) {
        this.displayName = displayName;
        this.translationKey = translationKey;
    }

    public String getDisplayName() { return displayName; }
    public String getTranslationKey() { return translationKey; }
}
