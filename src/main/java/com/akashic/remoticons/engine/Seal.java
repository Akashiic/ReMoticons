package com.akashic.remoticons.engine;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.interfaces.DHPublicKey;
import javax.crypto.spec.DHParameterSpec;
import javax.crypto.spec.DHPublicKeySpec;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * The lock on the emote files the server sends: every connection agrees on its own key (Diffie-Hellman, RFC 3526
 * group 14, a fresh pair on each side for each connection) and every piece of a file goes AES-128-GCM sealed, bound
 * to the file and the place it goes. Someone reading the traffic sees no emote, and the client keeps the files in
 * memory only, so none is left on the player's disk.
 *
 * <p>
 * Only what the JDK has on Java 8 and on Java 21 alike: finite-field Diffie-Hellman and AES-GCM from SunJCE (Java 8's
 * elliptic curves need a native library some builds lack, and AES-256 needed the unlimited policy before 8u161). No
 * Minecraft classes: tested alone.
 */
public final class Seal {

    /** RFC 3526, 2048-bit MODP group 14, generator 2. */
    private static final BigInteger P = new BigInteger(
        "FFFFFFFFFFFFFFFFC90FDAA22168C234C4C6628B80DC1CD129024E088A67CC74020BBEA63B139B22514A08798E3404DD"
            + "EF9519B3CD3A431B302B0A6DF25F14374FE1356D6D51C245E485B576625E7EC6F44C42E9A637ED6B0BFF5CB6F406B7ED"
            + "EE386BFB5A899FA5AE9F24117C4B1FE649286651ECE45B3DC2007CB8A163BF0598DA48361C55D39A69163FA8FD24CF5F"
            + "83655D23DCA3AD961C62F356208552BB9ED529077096966D670C354E4ABC9804F1746C08CA18217C32905E462E36CE3B"
            + "E39E772C180E86039B2783A2EC07A28FB5C55DF06F4C52C9DE2BCBF6955817183995497CEA956AE515D2261898FA0510"
            + "15728E5A8AACAA68FFFFFFFFFFFFFFFF",
        16);
    private static final BigInteger G = BigInteger.valueOf(2);
    /** The longest public key on the wire (the group is 2048 bits: 256 bytes, one more for the sign). */
    public static final int MAX_PUBLIC = 257;
    /** Bytes a sealed piece has more than the piece: the nonce and the tag. */
    public static final int OVERHEAD = 12 + 16;

    private static final byte[] LABEL = "remoticons/seal/v1".getBytes(StandardCharsets.UTF_8);
    private static final SecureRandom RANDOM = new SecureRandom();

    private Seal() {}

    /** One side's half of a connection's key: made fresh for each connection, never kept. */
    public static final class Half {

        private final KeyPair pair;

        private Half(KeyPair pair) {
            this.pair = pair;
        }

        /** The public number to send to the other side. */
        public byte[] publicKey() {
            return ((DHPublicKey) pair.getPublic()).getY()
                .toByteArray();
        }

        /**
         * The connection's key, from the other side's public number.
         *
         * @throws GeneralSecurityException when that number is not a valid one of the group
         */
        public Key agree(byte[] otherPublic) throws GeneralSecurityException {
            if (otherPublic == null || otherPublic.length == 0 || otherPublic.length > MAX_PUBLIC)
                throw new GeneralSecurityException("bad public key length");
            BigInteger y = new BigInteger(1, otherPublic);
            // 2 <= y <= p - 2: 0, 1 and p - 1 would give a key anyone can guess
            if (y.compareTo(BigInteger.valueOf(2)) < 0 || y.compareTo(P.subtract(BigInteger.valueOf(2))) > 0)
                throw new GeneralSecurityException("public key out of range");
            PublicKey other = KeyFactory.getInstance("DH")
                .generatePublic(new DHPublicKeySpec(y, P, G));
            KeyAgreement ka = KeyAgreement.getInstance("DH");
            ka.init(pair.getPrivate());
            ka.doPhase(other, true);
            byte[] raw = ka.generateSecret();
            // always the group's 256 bytes, big-endian: a JDK that left out a leading zero would agree on another key
            byte[] secret = fixed(raw, 256);
            Arrays.fill(raw, (byte) 0);
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            sha.update(LABEL);
            sha.update(secret);
            byte[] digest = sha.digest();
            Arrays.fill(secret, (byte) 0);
            Key k = new Key(Arrays.copyOf(digest, 16));
            Arrays.fill(digest, (byte) 0);
            return k;
        }
    }

    /** Makes a fresh half. */
    public static Half half() {
        try {
            KeyPairGenerator g = KeyPairGenerator.getInstance("DH");
            g.initialize(new DHParameterSpec(P, G), RANDOM);
            return new Half(g.generateKeyPair());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Diffie-Hellman is missing from this Java", e);
        }
    }

    /** The key both sides of a connection agreed on. */
    public static final class Key {

        private final SecretKeySpec aes;

        private Key(byte[] bytes) {
            aes = new SecretKeySpec(bytes, "AES");
            Arrays.fill(bytes, (byte) 0);
        }

        /** Seals a piece of a file: nonce, then the sealed bytes with their tag. */
        public byte[] seal(byte[] piece, String hash, int total, int offset) {
            try {
                byte[] nonce = new byte[12];
                RANDOM.nextBytes(nonce);
                Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
                c.init(Cipher.ENCRYPT_MODE, aes, new GCMParameterSpec(128, nonce));
                c.updateAAD(place(hash, total, offset));
                byte[] sealed = c.doFinal(piece);
                byte[] out = new byte[nonce.length + sealed.length];
                System.arraycopy(nonce, 0, out, 0, nonce.length);
                System.arraycopy(sealed, 0, out, nonce.length, sealed.length);
                return out;
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException("AES-GCM is missing from this Java", e);
            }
        }

        /**
         * Opens a sealed piece.
         *
         * @throws GeneralSecurityException when it was sealed with another key, for another place, or changed
         */
        public byte[] open(byte[] sealed, String hash, int total, int offset) throws GeneralSecurityException {
            if (sealed == null || sealed.length < OVERHEAD) throw new GeneralSecurityException("too short");
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, aes, new GCMParameterSpec(128, sealed, 0, 12));
            c.updateAAD(place(hash, total, offset));
            return c.doFinal(sealed, 12, sealed.length - 12);
        }
    }

    /** The number in {@code b} as exactly {@code n} big-endian bytes. */
    public static byte[] fixed(byte[] b, int n) {
        int from = 0;
        while (from < b.length - n && b[from] == 0) from++;
        int len = b.length - from;
        if (len > n) throw new IllegalArgumentException("number longer than " + n + " bytes");
        byte[] out = new byte[n];
        System.arraycopy(b, from, out, n - len, len);
        return out;
    }

    /** What a piece is bound to: the file, its length and where the piece goes in it. */
    private static byte[] place(String hash, int total, int offset) {
        byte[] h = hash.getBytes(StandardCharsets.UTF_8);
        return ByteBuffer.allocate(h.length + 8)
            .put(h)
            .putInt(total)
            .putInt(offset)
            .array();
    }
}
