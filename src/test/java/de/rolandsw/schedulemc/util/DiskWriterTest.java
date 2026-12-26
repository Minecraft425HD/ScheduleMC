package de.rolandsw.schedulemc.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiskWriterTest {

    @TempDir
    Path folder;

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private long backups() throws IOException {
        try (var files = Files.walk(folder)) {
            return files.filter(path -> path.getFileName().toString().contains(".backup_")).count();
        }
    }

    @Test
    void manySavesInARowMakeOneBackupOfTheStateBefore() throws IOException {
        File file = folder.resolve("data.json").toFile();
        DiskWriter.write(file, bytes("first"), true, null);
        assertEquals(0, backups(), "nothing to keep before the first write");

        for (int i = 0; i < 20; i++) {
            DiskWriter.write(file, bytes("change " + i), true, null);
        }

        assertEquals(1, backups());
        assertEquals("change 19", Files.readString(file.toPath()));
    }
}
