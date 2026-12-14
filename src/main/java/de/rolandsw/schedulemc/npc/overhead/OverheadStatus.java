package de.rolandsw.schedulemc.npc.overhead;

/** Statusanzeigen ueber dem Kopf (dauerhaft solange der Server sie erneuert). Reiner Enum ohne Minecraft-Klassen. */
public enum OverheadStatus {
    CALLING_POLICE("overhead.status.calling_police", Style.ALERT),
    RELOADING("overhead.status.reloading", Style.NORMAL),
    SURRENDERING("overhead.status.surrendering", Style.WARNING);

    /** Farb-/Rahmenstil der Anzeige. */
    public enum Style { NORMAL, WARNING, ALERT, RADIO }

    private final String key;
    private final Style style;

    OverheadStatus(String key, Style style) {
        this.key = key;
        this.style = style;
    }

    public String key() {
        return key;
    }

    public Style style() {
        return style;
    }
}
