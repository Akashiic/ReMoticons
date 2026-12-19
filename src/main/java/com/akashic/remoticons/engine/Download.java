package com.akashic.remoticons.engine;

import java.security.GeneralSecurityException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The files on their way from the server, put together piece by piece in memory: each {@link Wire.Blob} is opened
 * with the connection's key, checked against where it says it goes, and the file is given out once every piece came
 * and its SHA-1 matches. A piece that does not fit is dropped without touching what came before. No Minecraft classes:
 * tested alone.
 */
public final class Download {

    /** What a piece did. */
    public enum Result {
        /** Taken; the file still lacks pieces. */
        PIECE,
        /** The last piece: the file is in {@link #done()}. */
        DONE,
        /** Dropped: out of bounds, not openable with the key, or the wrong length. */
        BAD,
        /** Dropped: the file would pass the memory left. */
        FULL,
        /** Every piece came but the file is not the one named (its SHA-1 differs). */
        DAMAGED
    }

    private final Map<String, byte[]> files = new HashMap<>();
    private final Map<String, Set<Integer>> pieces = new HashMap<>();
    private byte[] done;

    /**
     * Takes a piece.
     *
     * @param room the bytes of memory the files on the way may use in all
     */
    public Result take(Seal.Key key, Wire.Blob b, long room) {
        done = null;
        if (b.total < 0 || b.total > Wire.MAX_FILE || b.offset < 0 || b.offset % Wire.BLOB_PIECE != 0)
            return Result.BAD;
        if (b.offset > 0 && b.offset >= b.total) return Result.BAD;
        int expected = Math.min(Wire.BLOB_PIECE, b.total - b.offset);
        byte[] piece;
        try {
            piece = key.open(b.data, b.hash, b.total, b.offset);
        } catch (GeneralSecurityException e) {
            return Result.BAD;
        }
        if (piece.length != expected) return Result.BAD;
        byte[] buf = files.get(b.hash);
        if (buf == null || buf.length != b.total) {
            forget(b.hash);
            if (bytes() + b.total > room) return Result.FULL;
            files.put(b.hash, buf = new byte[b.total]);
            pieces.put(b.hash, new HashSet<>());
        }
        System.arraycopy(piece, 0, buf, b.offset, piece.length);
        Set<Integer> got = pieces.get(b.hash);
        got.add(b.offset);
        int needed = Math.max(1, (b.total + Wire.BLOB_PIECE - 1) / Wire.BLOB_PIECE);
        if (got.size() < needed) return Result.PIECE;
        forget(b.hash);
        if (!EmoteLibrary.sha1(buf)
            .equals(b.hash)) return Result.DAMAGED;
        done = buf;
        return Result.DONE;
    }

    /** The file the last {@link Result#DONE} finished. */
    public byte[] done() {
        return done;
    }

    /** Bytes held by files on the way. */
    public long bytes() {
        long n = 0;
        for (byte[] b : files.values()) n += b.length;
        return n;
    }

    /** Whether a file is on the way. */
    public boolean has(String hash) {
        return files.containsKey(hash);
    }

    public void forget(String hash) {
        files.remove(hash);
        pieces.remove(hash);
    }

    public void clear() {
        files.clear();
        pieces.clear();
        done = null;
    }
}
