package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.config.ModConfigHandler;

import java.util.function.Predicate;

/**
 * Skins der Polizei: normale Beamte (Wache und Director) und SWAT.
 *
 * <p>Die PNG-Dateien liegen unter {@code src/main/resources/assets/schedulemc/skins/} (Namen in der Config:
 * {@code officer_skin} und {@code swat_skin}, Standard {@value #DEFAULT_OFFICER} und {@value #DEFAULT_SWAT}).
 * Solange eine Datei fehlt, gilt die Rueckfall-Kette: SWAT-Skin, dann Beamten-Skin, dann der Skin einer Wach-Polizei
 * in der Naehe, dann {@code default.png}. Es muss also nichts weiter angepasst werden, wenn die Dateien eingefuegt werden.
 * Format: 64x64, klassisches Steve-Layout, nur die Grundschicht (siehe {@code docs/POLICE_SKINS.md}).</p>
 */
public final class PoliceSkins {

    public static final String DEFAULT_OFFICER = "police_officer.png";
    public static final String DEFAULT_SWAT = "police_swat.png";

    private PoliceSkins() {
    }

    /** Gueltiger Skin-Dateiname: nur eine PNG-Datei im Skin-Ordner, kein Pfad. */
    public static boolean validName(String name) {
        return name != null && name.length() > 4 && name.endsWith(".png")
            && !name.contains("/") && !name.contains("\\") && !name.contains("..");
    }

    /** Erste vorhandene Datei aus {@code candidates}, sonst {@code fallback}. */
    public static String resolve(Predicate<String> exists, String fallback, String... candidates) {
        for (String candidate : candidates) {
            if (validName(candidate) && exists.test(candidate)) return candidate;
        }
        return fallback;
    }

    /** Ist der Skin nur ein Platzhalter (Standard/Steve/Alex/leer), den ein Polizei-Skin ersetzen darf? */
    public static boolean isGenericSkin(String skin) {
        return skin == null || skin.isBlank() || "steve".equals(skin) || "alex".equals(skin) || "default.png".equals(skin);
    }

    /** Beamten-Skin (Director-Streifen), sonst {@code fallback}. */
    public static String officer(String fallback) {
        return resolve(PoliceSkins::packaged, fallback, ModConfigHandler.COMMON.POLICE_OFFICER_SKIN.get());
    }

    /** SWAT-Skin, sonst Beamten-Skin, sonst {@code fallback}. */
    public static String swat(String fallback) {
        return resolve(PoliceSkins::packaged, fallback, ModConfigHandler.COMMON.POLICE_SWAT_SKIN.get(),
            ModConfigHandler.COMMON.POLICE_OFFICER_SKIN.get());
    }

    /** Skin fuer eine per Spawner gesetzte Wach-Polizei: ein Platzhalter wird durch den Beamten-Skin ersetzt. */
    public static String forStationPolice(String chosen) {
        return isGenericSkin(chosen) ? officer(chosen) : chosen;
    }

    private static boolean packaged(String name) {
        return PoliceSkins.class.getResource("/assets/schedulemc/skins/" + name) != null;
    }
}
