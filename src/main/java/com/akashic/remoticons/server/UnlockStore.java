package com.akashic.remoticons.server;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import com.akashic.remoticons.ReMoticons;
import com.akashic.remoticons.engine.Unlocks;

/**
 * The {@link Unlocks} of this server, kept in their file ({@link ServerConfig#unlocksFile}). The file is read again
 * when it changed on disk since this server last read or wrote it, so a few servers behind the same proxy can share
 * one file, and an admin can edit it by hand. Server thread only.
 */
final class UnlockStore {

    private final File file;
    private Unlocks unlocks = new Unlocks();
    private long stamp = Long.MIN_VALUE;
    /** When the file was last looked at on disk (it is asked for every few ticks per player). */
    private long checkedAt = Long.MIN_VALUE;
    /** The last read failed: writing now would wipe the file with what is in memory, so nothing is written. */
    private boolean unreadable;

    UnlockStore(File file) {
        this.file = file;
    }

    File file() {
        return file;
    }

    /** The unlocks, read again first if the file changed (looked at on disk once a second at most). */
    Unlocks get() {
        long ms = System.currentTimeMillis();
        if (ms - checkedAt < 1000 && ms >= checkedAt) return unlocks;
        return fresh();
    }

    /** The unlocks, read again first if the file changed, looked at now (before a command changes them). */
    Unlocks fresh() {
        checkedAt = System.currentTimeMillis();
        long now = file.isFile() ? file.lastModified() ^ file.length() : 0;
        if (now != stamp) read(now);
        return unlocks;
    }

    private void read(long now) {
        if (!file.isFile()) {
            stamp = now;
            unreadable = false;
            unlocks = new Unlocks();
            return;
        }
        List<String> warnings = new ArrayList<>();
        try (Reader r = new InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8)) {
            Unlocks u = Unlocks.read(r, warnings);
            for (String w : warnings) ReMoticons.LOG.warn("{}: {}", file.getName(), w);
            unlocks = u;
            stamp = now;
            unreadable = false;
        } catch (IOException e) {
            // keep what was read before; tried again at the next look, and nothing is written over the file meanwhile
            if (!unreadable) ReMoticons.LOG.error(
                "Could not read {}: {}; the last unlocks read are kept and the file is not written",
                file,
                e.toString());
            unreadable = true;
        }
    }

    /** Whether a change can be saved (false while the file cannot be read: saving would erase it). */
    boolean writable() {
        return !unreadable;
    }

    /** Writes the unlocks (after a change made on {@link #get()}'s object), through a temporary file. */
    boolean save() {
        if (unreadable) {
            ReMoticons.LOG.error("Not writing {}: it could not be read, writing would erase it", file);
            return false;
        }
        File dir = file.getAbsoluteFile()
            .getParentFile();
        if (dir != null) dir.mkdirs();
        File tmp = new File(dir, file.getName() + ".tmp");
        try {
            try (Writer w = new OutputStreamWriter(Files.newOutputStream(tmp.toPath()), StandardCharsets.UTF_8)) {
                unlocks.write(w);
            }
            try {
                Files.move(
                    tmp.toPath(),
                    file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicNotSupported) {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            stamp = file.lastModified() ^ file.length();
            return true;
        } catch (IOException e) {
            ReMoticons.LOG.error("Could not write {}: {}", file, e.toString());
            return false;
        }
    }
}
