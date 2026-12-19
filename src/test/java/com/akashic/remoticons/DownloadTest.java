package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.akashic.remoticons.engine.Download;
import com.akashic.remoticons.engine.Download.Result;
import com.akashic.remoticons.engine.EmoteLibrary;
import com.akashic.remoticons.engine.Seal;
import com.akashic.remoticons.engine.Wire;

class DownloadTest {

    private static final long ROOM = 48L << 20;

    private static Seal.Key[] pair() throws GeneralSecurityException {
        Seal.Half c = Seal.half(), s = Seal.half();
        return new Seal.Key[] { s.agree(c.publicKey()), c.agree(s.publicKey()) };
    }

    private static byte[] file(int n) {
        byte[] b = new byte[n];
        new Random(n).nextBytes(b);
        return b;
    }

    /** The piece at {@code off}, sealed as the server sends it. */
    private static Wire.Blob piece(Seal.Key server, byte[] f, int off) {
        String hash = EmoteLibrary.sha1(f);
        byte[] p = Arrays.copyOfRange(f, off, Math.min(f.length, off + Wire.BLOB_PIECE));
        return new Wire.Blob(hash, f.length, off, server.seal(p, hash, f.length, off));
    }

    @Test
    void piecesInAnyOrderMakeTheFile() throws GeneralSecurityException {
        Seal.Key[] k = pair();
        byte[] f = file(75_000); // three pieces
        Download d = new Download();
        assertEquals(Result.PIECE, d.take(k[1], piece(k[0], f, 60_000), ROOM));
        assertEquals(Result.PIECE, d.take(k[1], piece(k[0], f, 0), ROOM));
        assertEquals(Result.PIECE, d.take(k[1], piece(k[0], f, 0), ROOM), "a piece twice counts once");
        assertEquals(Result.DONE, d.take(k[1], piece(k[0], f, 30_000), ROOM));
        assertArrayEquals(f, d.done());
        assertEquals(0, d.bytes(), "nothing left on the way");
    }

    @Test
    void anEmptyAndAOnePieceFileComeInOnePiece() throws GeneralSecurityException {
        Seal.Key[] k = pair();
        Download d = new Download();
        assertEquals(Result.DONE, d.take(k[1], piece(k[0], new byte[0], 0), ROOM));
        assertEquals(0, d.done().length);
        byte[] f = file(100);
        assertEquals(Result.DONE, d.take(k[1], piece(k[0], f, 0), ROOM));
        assertArrayEquals(f, d.done());
    }

    @Test
    void piecesThatDoNotFitAreDropped() throws GeneralSecurityException {
        Seal.Key[] k = pair(), other = pair();
        byte[] f = file(40_000);
        String h = EmoteLibrary.sha1(f);
        Download d = new Download();
        assertEquals(Result.BAD, d.take(k[1], piece(other[0], f, 0), ROOM), "sealed for another connection");
        Wire.Blob p = piece(k[0], f, 0);
        assertEquals(Result.BAD, d.take(k[1], new Wire.Blob(h, f.length, 30_000, p.data), ROOM), "moved");
        assertEquals(Result.BAD, d.take(k[1], new Wire.Blob(h, f.length, 15, p.data), ROOM), "off the grid");
        assertEquals(Result.BAD, d.take(k[1], new Wire.Blob(h, -1, 0, p.data), ROOM));
        assertEquals(Result.BAD, d.take(k[1], new Wire.Blob(h, Wire.MAX_FILE + 1, 0, p.data), ROOM), "too big");
        assertEquals(Result.BAD, d.take(k[1], new Wire.Blob(h, f.length, 60_000, p.data), ROOM), "past the end");
        // a piece of the right place but the wrong length (the server lied about the total when sealing)
        byte[] shortPiece = Arrays.copyOf(f, 10);
        assertEquals(
            Result.BAD,
            d.take(k[1], new Wire.Blob(h, f.length, 0, k[0].seal(shortPiece, h, f.length, 0)), ROOM));
        assertFalse(d.has(h), "nothing kept from refused pieces");
    }

    @Test
    void aFileOverTheMemoryLeftIsRefused() throws GeneralSecurityException {
        Seal.Key[] k = pair();
        byte[] f = file(40_000);
        Download d = new Download();
        assertEquals(Result.FULL, d.take(k[1], piece(k[0], f, 0), 39_999));
        assertEquals(Result.PIECE, d.take(k[1], piece(k[0], f, 0), 40_000));
        byte[] g = file(41_000);
        assertEquals(Result.FULL, d.take(k[1], piece(k[0], g, 0), 80_000), "the first file on the way counts");
    }

    @Test
    void aFileNotMatchingItsNameIsDamaged() throws GeneralSecurityException {
        Seal.Key[] k = pair();
        byte[] f = file(100);
        String wrong = EmoteLibrary.sha1(file(101));
        Download d = new Download();
        Wire.Blob b = new Wire.Blob(wrong, f.length, 0, k[0].seal(f, wrong, f.length, 0));
        assertEquals(Result.DAMAGED, d.take(k[1], b, ROOM));
    }
}
