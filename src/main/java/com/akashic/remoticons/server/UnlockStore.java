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

    UnlockStore(File file) {
        this.file = file;
    }

    File file() {
        return file;
    }

    /** The unlocks, read again first if the file changed. */
    Unlocks get() {
        long now = file.isFile() ? file.lastModified() ^ file.length() : 0;
        if (now != stamp) {
            stamp = now;
            unlocks = read();
        }
        return unlocks;
    }

    private Unlocks read() {
        if (!file.isFile()) return new Unlocks();
        List<String> warnings = new ArrayList<>();
        try (Reader r = new InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8)) {
            Unlocks u = Unlocks.read(r, warnings);
            for (String w : warnings) ReMoticons.LOG.warn("{}: {}", file.getName(), w);
            return u;
        } catch (IOException e) {
            ReMoticons.LOG.error("Could not read {}: {}; nobody has emotes until it is fixed", file, e.toString());
            return new Unlocks();
        }
    }

    /** Writes the unlocks (after a change made on {@link #get()}'s object), through a temporary file. */
    void save() {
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
        } catch (IOException e) {
            ReMoticons.LOG.error("Could not write {}: {}", file, e.toString());
        }
    }
}
