package de.rolandsw.schedulemc.util;

import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Writes data files (backup, temporary file, atomic move) without holding up the server tick.
 *
 * <p>Called from the thread of a running server the write happens on one background thread, in the order of the
 * calls; several writes of the same file that are still waiting become one. Everywhere else, including the
 * server shutting down, the file is written before the method returns.</p>
 */
public final class DiskWriter {

    private static final Logger LOGGER = LogUtils.getLogger();

    private record Job(Supplier<byte[]> content, boolean backup, File previousCopy, Consumer<Exception> onError) {
    }

    private static final Map<File, Job> PENDING = new ConcurrentHashMap<>();
    /** A few backups must reach back further than a few seconds: at most one per file in this time. */
    private static final long BACKUP_INTERVAL_MILLIS = 30 * 60 * 1000L;
    private static final Map<File, Long> LAST_BACKUP = new ConcurrentHashMap<>();
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "ScheduleMC-Disk");
        thread.setDaemon(true);
        thread.setPriority(Thread.NORM_PRIORITY - 1);
        return thread;
    });

    private DiskWriter() {
    }

    /**
     * @param onError told about a failed background write; a direct write throws instead
     */
    public static void write(File target, byte[] content, boolean backup, @Nullable Consumer<Exception> onError)
            throws IOException {
        write(target, () -> content, backup, null, onError);
    }

    /**
     * Like {@link #write(File, byte[], boolean, Consumer)}, but the content is produced by the writing thread.
     * The supplier must therefore only read data that no longer changes (a copy).
     *
     * @param previousCopy where the file being replaced is copied to first, or null
     */
    public static void write(File target, Supplier<byte[]> content, boolean backup, @Nullable File previousCopy,
                             @Nullable Consumer<Exception> onError) throws IOException {
        File file = target.getAbsoluteFile();
        if (!inBackground()) {
            flush(); // an older waiting write must not overwrite this one
            writeNow(file, content.get(), backup, previousCopy);
            return;
        }
        if (PENDING.put(file, new Job(content, backup, previousCopy, onError)) == null) {
            IO.execute(() -> drain(file));
        }
    }

    /** Whether a write of this file has been accepted but not finished. */
    public static boolean isPending(File target) {
        return PENDING.containsKey(target.getAbsoluteFile());
    }

    /** Returns after everything handed over so far is on disk. */
    public static void flush() {
        try {
            do { // a write that received newer content queues itself again, behind our marker
                IO.submit(() -> {
                }).get();
            } while (!PENDING.isEmpty());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException e) {
            LOGGER.error("Waiting for pending writes failed", e);
        }
    }

    private static boolean inBackground() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isRunning() && server.isSameThread();
    }

    private static void drain(File file) {
        Job job = PENDING.get(file);
        if (job == null) {
            return;
        }
        try {
            writeNow(file, job.content().get(), job.backup(), job.previousCopy());
        } catch (Exception first) {
            LOGGER.warn("Could not write {}, trying again: {}", file, first.toString());
            try {
                writeNow(file, job.content().get(), false, job.previousCopy());
            } catch (Exception e) {
                LOGGER.error("CRITICAL: could not write {}", file, e);
                if (job.onError() != null) {
                    job.onError().accept(e);
                }
            }
        }
        // newer content that arrived while writing gets its own turn
        if (!PENDING.remove(file, job)) {
            IO.execute(() -> drain(file));
        }
    }

    private static boolean isBackupDue(File file) {
        Long last = LAST_BACKUP.get(file);
        return last == null || System.currentTimeMillis() - last >= BACKUP_INTERVAL_MILLIS;
    }

    private static void writeNow(File file, byte[] content, boolean backup, @Nullable File previousCopy)
            throws IOException {
        File parent = file.getParentFile();
        if (parent != null) {
            Files.createDirectories(parent.toPath());
        }
        if (backup && file.exists() && file.length() > 0 && isBackupDue(file)) {
            BackupManager.createBackup(file);
            LAST_BACKUP.put(file, System.currentTimeMillis());
        }
        File temp = new File(parent, file.getName() + ".tmp");
        Files.write(temp.toPath(), content);
        if (previousCopy != null && file.exists()) {
            Files.copy(file.toPath(), previousCopy.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
