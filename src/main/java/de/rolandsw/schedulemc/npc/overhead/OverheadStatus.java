package de.rolandsw.schedulemc.npc.overhead;

/** Statusanzeigen ueber dem Kopf (dauerhaft solange der Server sie erneuert). Reiner Enum ohne Minecraft-Klassen. */
public enum OverheadStatus {
    CALLING_POLICE("overhead.status.calling_police", Style.ALERT),
    RELOADING("overhead.status.reloading", Style.NORMAL),
    SURRENDERING("overhead.status.surrendering", Style.WARNING),
    SLEEPING("overhead.status.sleeping", Style.NORMAL),
    FLEEING("overhead.status.fleeing", Style.WARNING),
    ALERTING("overhead.status.alerting", Style.ALERT),
    TRADING("overhead.status.trading", Style.NORMAL),
    EMOTION_ANGRY("overhead.status.angry", Style.WARNING),
    EMOTION_AFRAID("overhead.status.afraid", Style.WARNING),
    EMOTION_SUSPICIOUS("overhead.status.suspicious", Style.NORMAL),
    ARRESTING("overhead.status.arresting", Style.ALERT),
    QUEST_AVAILABLE("overhead.status.quest_available", Style.QUEST),
    QUEST_READY("overhead.status.quest_ready", Style.QUEST);

    /** Farb-/Rahmenstil der Anzeige. */
    public enum Style { NORMAL, WARNING, ALERT, RADIO, QUEST }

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
