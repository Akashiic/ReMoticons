package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.akashic.remoticons.engine.Seal;

class SealTest {

    private static final String HASH = "0123456789abcdef0123456789abcdef01234567";
    private static final byte[] FILE = "{\"animations\":{\"animation.remoticons.wave\":{}}}"
        .getBytes(StandardCharsets.UTF_8);

    private static Seal.Key[] pair() throws GeneralSecurityException {
        Seal.Half client = Seal.half(), server = Seal.half();
        return new Seal.Key[] { server.agree(client.publicKey()), client.agree(server.publicKey()) };
    }

    @Test
    void bothSidesAgreeAndThePieceComesBack() throws GeneralSecurityException {
        Seal.Key[] k = pair();
        byte[] sealed = k[0].seal(FILE, HASH, 100, 0);
        assertEquals(FILE.length + Seal.OVERHEAD, sealed.length);
        assertArrayEquals(FILE, k[1].open(sealed, HASH, 100, 0));
        assertArrayEquals(new byte[0], k[1].open(k[0].seal(new byte[0], HASH, 0, 0), HASH, 0, 0));
    }

    @Test
    void theSealedPieceShowsNothingOfTheFile() throws GeneralSecurityException {
        Seal.Key[] k = pair();
        byte[] sealed = k[0].seal(FILE, HASH, 100, 0);
        String text = new String(sealed, StandardCharsets.ISO_8859_1);
        assertFalse(text.contains("animation"), "the file's text must not show");
        // the same piece sealed twice looks different (a fresh nonce each time)
        assertFalse(Arrays.equals(sealed, k[0].seal(FILE, HASH, 100, 0)));
    }

    @Test
    void anotherConnectionCannotOpenIt() throws GeneralSecurityException {
        Seal.Key[] k = pair(), other = pair();
        byte[] sealed = k[0].seal(FILE, HASH, 100, 0);
        assertThrows(GeneralSecurityException.class, () -> other[1].open(sealed, HASH, 100, 0));
    }

    @Test
    void aChangedOrMovedPieceIsRefused() throws GeneralSecurityException {
        Seal.Key[] k = pair();
        byte[] sealed = k[0].seal(FILE, HASH, 100, 0);
        byte[] changed = sealed.clone();
        changed[20] ^= 1;
        assertThrows(GeneralSecurityException.class, () -> k[1].open(changed, HASH, 100, 0));
        assertThrows(GeneralSecurityException.class, () -> k[1].open(sealed, HASH, 100, 30_000));
        assertThrows(GeneralSecurityException.class, () -> k[1].open(sealed, HASH, 101, 0));
        assertThrows(
            GeneralSecurityException.class,
            () -> k[1].open(sealed, "1123456789abcdef0123456789abcdef01234567", 100, 0));
        assertThrows(GeneralSecurityException.class, () -> k[1].open(new byte[5], HASH, 100, 0));
    }

    @Test
    void theSecretIsAlwaysTheGroupsLength() {
        assertArrayEquals(new byte[] { 0, 0, 1, 2 }, Seal.fixed(new byte[] { 1, 2 }, 4));
        assertArrayEquals(new byte[] { 0, 0, 1, 2 }, Seal.fixed(new byte[] { 0, 0, 0, 1, 2 }, 4));
        assertArrayEquals(new byte[] { 9, 8, 7, 6 }, Seal.fixed(new byte[] { 9, 8, 7, 6 }, 4));
        assertThrows(IllegalArgumentException.class, () -> Seal.fixed(new byte[] { 1, 2, 3, 4, 5 }, 4));
    }

    @Test
    void weakOrBrokenPublicKeysAreRefused() {
        Seal.Half h = Seal.half();
        assertThrows(GeneralSecurityException.class, () -> h.agree(new byte[0]));
        assertThrows(GeneralSecurityException.class, () -> h.agree(new byte[] { 0 }));
        assertThrows(GeneralSecurityException.class, () -> h.agree(new byte[] { 1 }));
        assertThrows(GeneralSecurityException.class, () -> h.agree(new byte[Seal.MAX_PUBLIC + 1]));
        byte[] pMinus1 = BigInteger.ONE.shiftLeft(2048)
            .subtract(BigInteger.ONE)
            .toByteArray(); // larger than p - 2
        assertThrows(GeneralSecurityException.class, () -> h.agree(pMinus1));
        assertEquals(true, h.publicKey().length <= Seal.MAX_PUBLIC);
    }
}
