package de.rolandsw.schedulemc.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every POLICE_* option must be read by game code (not only shown in the config screen). */
@DisplayName("Police config options")
class PoliceConfigCoverageTest {

    /** Vehicles, roadblocks, sirens, traffic and flanking are TODO (plan phases 5-7). */
    private static final Set<String> DEFERRED = Set.of(
        "POLICE_VEHICLE_PURSUIT_ENABLED", "POLICE_VEHICLE_SPEED_MULTIPLIER", "POLICE_SIREN_ENABLED",
        "POLICE_SIREN_SOUND_RADIUS", "POLICE_ROADBLOCK_ENABLED", "POLICE_MAX_ROADBLOCKS",
        "POLICE_ROADBLOCK_DURATION_SECONDS", "POLICE_TRAFFIC_VIOLATIONS_ENABLED", "POLICE_SPEED_LIMIT_DEFAULT",
        "POLICE_FLANKING_ENABLED");

    private static List<String> options() throws IOException {
        String src = Files.readString(Path.of("src/main/java/de/rolandsw/schedulemc/config/ModConfigHandler.java"));
        Matcher m = Pattern.compile("public final ForgeConfigSpec\\.\\w+ (POLICE_[A-Z_]+);").matcher(src);
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        while (m.find()) out.add(m.group(1));
        return out;
    }

    private static String gameCode() throws IOException {
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            return files.filter(p -> p.toString().endsWith(".java"))
                .filter(p -> !p.getFileName().toString().equals("ModConfigHandler.java"))
                .filter(p -> !p.getFileName().toString().equals("PoliceConfigScreen.java"))
                .map(p -> { try { return Files.readString(p); } catch (IOException e) { throw new RuntimeException(e); } })
                .collect(Collectors.joining("\n"));
        }
    }

    private static boolean used(String code, String option) {
        return Pattern.compile("\\." + option + "\\b").matcher(code).find();
    }

    @Test
    void everyOptionIsReadExceptDeferred() throws IOException {
        String code = gameCode();
        List<String> opts = options();
        assertTrue(opts.size() > 20, "option scan broken");
        for (String o : opts) {
            if (DEFERRED.contains(o)) continue;
            assertTrue(used(code, o), o + " is never read");
        }
    }

    @Test
    void deferredOptionsAreStillUnread() throws IOException {
        String code = gameCode();
        for (String o : DEFERRED) {
            assertTrue(!used(code, o), o + " is read now: remove it from DEFERRED");
        }
    }
}
