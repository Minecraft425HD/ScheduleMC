package de.rolandsw.schedulemc.npc.life.witness;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Jeder CrimeType braucht einen Ausloeser im Code. Ausnahmen sind bewusst zurueckgestellt (TODO). */
@DisplayName("CrimeType-Ausloeser")
class CrimeTriggerCoverageTest {

    /**
     * E5: PvP-Verbrechen und Verkehr/Fahrzeuge sind laut Entscheidung 2026-12-13 TODO.
     * SHOPLIFTING und ROBBERY: es gibt keine Ladendiebstahl- oder Raub-Mechanik (nur Taschendiebstahl bei NPCs).
     */
    private static final Set<CrimeType> DEFERRED = EnumSet.of(CrimeType.GANG_VIOLENCE, CrimeType.TRAFFIC_VIOLATION,
        CrimeType.SHOPLIFTING, CrimeType.ROBBERY);

    @Test
    void everyCrimeTypeHasATrigger() throws IOException {
        Path root = Path.of("src/main/java");
        String all;
        try (Stream<Path> files = Files.walk(root)) {
            all = files.filter(p -> p.toString().endsWith(".java"))
                .filter(p -> !p.getFileName().toString().equals("CrimeType.java"))
                .map(p -> {
                    try { return Files.readString(p); } catch (IOException e) { throw new RuntimeException(e); }
                })
                .collect(Collectors.joining("\n"));
        }
        for (CrimeType type : CrimeType.values()) {
            if (DEFERRED.contains(type)) continue;
            assertTrue(all.contains("CrimeType." + type.name()), "no trigger for " + type);
        }
    }

    @Test
    void deferredTypesAreStillUnused() throws IOException {
        // Wird ein zurueckgestellter Typ verdrahtet, muss er aus DEFERRED entfernt werden.
        Path root = Path.of("src/main/java");
        String all;
        try (Stream<Path> files = Files.walk(root)) {
            all = files.filter(p -> p.toString().endsWith(".java"))
                .filter(p -> !p.getFileName().toString().equals("CrimeType.java"))
                .map(p -> {
                    try { return Files.readString(p); } catch (IOException e) { throw new RuntimeException(e); }
                })
                .collect(Collectors.joining("\n"));
        }
        for (CrimeType type : DEFERRED) {
            assertTrue(!all.contains("CrimeType." + type.name()), type + " is wired: remove it from DEFERRED");
        }
    }
}
