package de.rolandsw.schedulemc.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Die Textform einer UUID, einmal gebildet. Besitz- und Zugriffspruefungen vergleichen gespeicherte Texte und
 * laufen sehr oft; {@link UUID#toString()} wuerde dabei jedes Mal neuen Text anlegen.
 */
public final class UuidText {

    /** One entry per player or NPC ever asked about. */
    private static final Map<UUID, String> TEXTS = new ConcurrentHashMap<>();

    private UuidText() {
    }

    public static String of(UUID id) {
        String text = TEXTS.get(id);
        return text != null ? text : TEXTS.computeIfAbsent(id, UUID::toString);
    }
}
