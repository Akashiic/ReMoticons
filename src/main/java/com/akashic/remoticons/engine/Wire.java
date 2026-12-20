package com.akashic.remoticons.engine;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * The messages of the {@code remoticons} channel, as bytes. No Minecraft classes, so the protocol is tested alone.
 *
 * <p>
 * Server to client: {@link Catalog} (the emotes of the server and the server's half of the connection's key, sent on
 * join and on reload), {@link Blob} (a piece of an emote file or icon the client asked for, sealed with the
 * connection's key, see {@link Seal}), {@link Play} (a player starts an emote, or waits in one), {@link Stop},
 * {@link Notice} (a short message for the player), {@link Owned} (which emotes of the catalog the player may use;
 * protocol 4). Client to server: {@link Hello} (the client has ReMoticons and
 * sends its half of the key; until it says so the server sends it nothing), {@link Want} (files missing from its
 * cache), {@link Use}, {@link StopMine},
 * {@link Join} (holding the button over a player who waits in an interaction), {@link Grab} (the starter of a carry
 * emote, while he waits, clicking a player to pick him up).
 */
public final class Wire {

    /** Raised when the two sides do not speak the same protocol; the server then sends nothing to that client. */
    public static final int PROTOCOL = 6;
    /** The largest piece of a file in one {@link Blob}, before sealing. */
    public static final int BLOB_PIECE = 30_000;
    /** The largest file (an emote file or an icon) a client takes. */
    public static final int MAX_FILE = 1024 * 1024;

    private Wire() {}

    public interface Message {

        void write(DataOutputStream out) throws IOException;
    }

    // -- server to client --------------------------------------------------------------------------------------------

    public static final byte CATALOG = 1, BLOB = 2, PLAY = 3, STOP = 4, NOTICE = 5, OWNED = 6;
    // -- client to server --------------------------------------------------------------------------------------------
    public static final byte HELLO = 1, WANT = 2, USE = 3, STOP_MINE = 4, JOIN = 5, GRAB = 6;

    /** One emote of the catalog. */
    public static final class Entry {

        public final String id, name, file, icon;
        public final int roles;
        /** The second role rides the first ({@link EmoteDef#carry()}). Protocol 2. */
        public final boolean carry;
        /** Its starter may pull others in with a click ({@link EmoteDef#forced()}). Protocol 6. */
        public final boolean forced;

        public Entry(String id, String name, String file, String icon, int roles) {
            this(id, name, file, icon, roles, false, false);
        }

        public Entry(String id, String name, String file, String icon, int roles, boolean carry) {
            this(id, name, file, icon, roles, carry, false);
        }

        public Entry(String id, String name, String file, String icon, int roles, boolean carry, boolean forced) {
            this.forced = forced;
            this.id = id;
            this.name = name;
            this.file = file;
            this.icon = icon == null ? "" : icon;
            this.roles = roles;
            this.carry = carry;
        }
    }

    public static final class Catalog implements Message {

        /** The server's half of the key of this connection ({@link Seal.Half#publicKey()}). Protocol 3. */
        public final byte[] serverKey;
        public final List<Entry> entries;

        public Catalog(byte[] serverKey, List<Entry> entries) {
            this.serverKey = serverKey;
            this.entries = entries;
        }

        @Override
        public void write(DataOutputStream out) throws IOException {
            out.writeByte(CATALOG);
            out.writeInt(PROTOCOL);
            writeBytes(out, serverKey);
            out.writeInt(entries.size());
            for (Entry e : entries) {
                out.writeUTF(e.id);
                out.writeUTF(e.name);
                out.writeUTF(e.file);
                out.writeUTF(e.icon);
                out.writeByte(e.roles);
                out.writeBoolean(e.carry);
                out.writeBoolean(e.forced);
            }
        }
    }

    /**
     * The emotes of the catalog this player may use: every one ({@code all}: an operator, or a player given them all),
     * or the ids listed. Sent after each catalog and whenever it changes. The others show locked. Protocol 4.
     */
    public static final class Owned implements Message {

        public final boolean all;
        public final List<String> ids;

        public Owned(boolean all, List<String> ids) {
            this.all = all;
            this.ids = ids;
        }

        @Override
        public void write(DataOutputStream out) throws IOException {
            out.writeByte(OWNED);
            out.writeBoolean(all);
            out.writeInt(ids.size());
            for (String id : ids) out.writeUTF(id);
        }
    }

    /**
     * A piece of a file: {@code total} and {@code offset} count the file's own bytes, {@code data} is the piece sealed
     * ({@link Seal.Key#seal}, {@link Seal#OVERHEAD} bytes longer).
     */
    public static final class Blob implements Message {

        public final String hash;
        public final int total, offset;
        public final byte[] data;

        public Blob(String hash, int total, int offset, byte[] data) {
            this.hash = hash;
            this.total = total;
            this.offset = offset;
            this.data = data;
        }

        @Override
        public void write(DataOutputStream out) throws IOException {
            out.writeByte(BLOB);
            out.writeUTF(hash);
            out.writeInt(total);
            out.writeInt(offset);
            out.writeInt(data.length);
            out.write(data);
        }
    }

    /**
     * A player plays an emote: {@code role} ("" for a solo one), started {@code elapsedTicks} ago, around the anchor
     * (see {@link Placement}); {@code waiting} while he waits for others to join (the button shows over him).
     */
    public static final class Play implements Message {

        public final int entity;
        public final String emote, role;
        public final int elapsedTicks;
        public final double x, y, z;
        public final float yaw;
        public final boolean waiting;

        public Play(int entity, String emote, String role, int elapsedTicks, double x, double y, double z, float yaw,
            boolean waiting) {
            this.entity = entity;
            this.emote = emote;
            this.role = role;
            this.elapsedTicks = elapsedTicks;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.waiting = waiting;
        }

        @Override
        public void write(DataOutputStream out) throws IOException {
            out.writeByte(PLAY);
            out.writeInt(entity);
            out.writeUTF(emote);
            out.writeUTF(role);
            out.writeInt(elapsedTicks);
            out.writeDouble(x);
            out.writeDouble(y);
            out.writeDouble(z);
            out.writeFloat(yaw);
            out.writeBoolean(waiting);
        }
    }

    public static final class Stop implements Message {

        public final int entity;

        public Stop(int entity) {
            this.entity = entity;
        }

        @Override
        public void write(DataOutputStream out) throws IOException {
            out.writeByte(STOP);
            out.writeInt(entity);
        }
    }

    /** A language key under {@code remoticons.notice.} and its argument. */
    public static final class Notice implements Message {

        public final String key, arg;

        public Notice(String key, String arg) {
            this.key = key;
            this.arg = arg == null ? "" : arg;
        }

        @Override
        public void write(DataOutputStream out) throws IOException {
            out.writeByte(NOTICE);
            out.writeUTF(key);
            out.writeUTF(arg);
        }
    }

    public static final class Hello implements Message {

        public final int protocol;
        /** The client's half of the key ({@link Seal.Half#publicKey()}); empty from a client of another protocol. */
        public final byte[] clientKey;

        public Hello(int protocol, byte[] clientKey) {
            this.protocol = protocol;
            this.clientKey = clientKey == null ? new byte[0] : clientKey;
        }

        @Override
        public void write(DataOutputStream out) throws IOException {
            out.writeByte(HELLO);
            out.writeInt(protocol);
            writeBytes(out, clientKey);
        }
    }

    public static final class Want implements Message {

        public final List<String> hashes;

        public Want(List<String> hashes) {
            this.hashes = hashes;
        }

        @Override
        public void write(DataOutputStream out) throws IOException {
            out.writeByte(WANT);
            out.writeInt(hashes.size());
            for (String h : hashes) out.writeUTF(h);
        }
    }

    public static final class Use implements Message {

        public final String emote;

        public Use(String emote) {
            this.emote = emote;
        }

        @Override
        public void write(DataOutputStream out) throws IOException {
            out.writeByte(USE);
            out.writeUTF(emote);
        }
    }

    public static final class StopMine implements Message {

        @Override
        public void write(DataOutputStream out) throws IOException {
            out.writeByte(STOP_MINE);
        }
    }

    public static final class Join implements Message {

        public final int entity;

        public Join(int entity) {
            this.entity = entity;
        }

        @Override
        public void write(DataOutputStream out) throws IOException {
            out.writeByte(JOIN);
            out.writeInt(entity);
        }
    }

    /** The starter of a carry emote, while he waits, clicks a player to pick him up without his holding the button. */
    public static final class Grab implements Message {

        public final int entity;

        public Grab(int entity) {
            this.entity = entity;
        }

        @Override
        public void write(DataOutputStream out) throws IOException {
            out.writeByte(GRAB);
            out.writeInt(entity);
        }
    }

    public static byte[] encode(Message m) {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(b)) {
            m.write(out);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return b.toByteArray();
    }

    /** Reads a message the server sent. */
    public static Message decodeFromServer(byte[] bytes) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        byte type = in.readByte();
        switch (type) {
            case CATALOG: {
                int protocol = in.readInt();
                if (protocol != PROTOCOL)
                    throw new IOException("protocol " + protocol + ", this side speaks " + PROTOCOL);
                byte[] key = readBytes(in, Seal.MAX_PUBLIC);
                int n = count(in.readInt(), 4096);
                List<Entry> entries = new ArrayList<>(n);
                for (int i = 0; i < n; i++) {
                    entries.add(
                        new Entry(
                            in.readUTF(),
                            in.readUTF(),
                            in.readUTF(),
                            in.readUTF(),
                            in.readByte(),
                            in.readBoolean(),
                            in.readBoolean()));
                }
                return new Catalog(key, entries);
            }
            case BLOB: {
                String hash = in.readUTF();
                int total = in.readInt(), offset = in.readInt(), len = count(in.readInt(), BLOB_PIECE + Seal.OVERHEAD);
                byte[] data = new byte[len];
                in.readFully(data);
                return new Blob(hash, total, offset, data);
            }
            case PLAY:
                return new Play(
                    in.readInt(),
                    in.readUTF(),
                    in.readUTF(),
                    in.readInt(),
                    in.readDouble(),
                    in.readDouble(),
                    in.readDouble(),
                    in.readFloat(),
                    in.readBoolean());
            case STOP:
                return new Stop(in.readInt());
            case NOTICE:
                return new Notice(in.readUTF(), in.readUTF());
            case OWNED: {
                boolean all = in.readBoolean();
                int n = count(in.readInt(), 4096);
                List<String> ids = new ArrayList<>(n);
                for (int i = 0; i < n; i++) ids.add(in.readUTF());
                return new Owned(all, ids);
            }
            default:
                throw new IOException("unknown message " + type);
        }
    }

    /** Reads a message a client sent. */
    public static Message decodeFromClient(byte[] bytes) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        byte type = in.readByte();
        switch (type) {
            case HELLO: {
                int protocol = in.readInt();
                // an older client sends the number alone: read it, so the server can say why it gets no emotes
                return new Hello(protocol, protocol == PROTOCOL ? readBytes(in, Seal.MAX_PUBLIC) : null);
            }
            case WANT: {
                int n = count(in.readInt(), 4096);
                List<String> hashes = new ArrayList<>(n);
                for (int i = 0; i < n; i++) hashes.add(in.readUTF());
                return new Want(hashes);
            }
            case USE:
                return new Use(in.readUTF());
            case STOP_MINE:
                return new StopMine();
            case JOIN:
                return new Join(in.readInt());
            case GRAB:
                return new Grab(in.readInt());
            default:
                throw new IOException("unknown message " + type);
        }
    }

    private static void writeBytes(DataOutputStream out, byte[] b) throws IOException {
        out.writeShort(b.length);
        out.write(b);
    }

    private static byte[] readBytes(DataInputStream in, int max) throws IOException {
        byte[] b = new byte[count(in.readUnsignedShort(), max)];
        in.readFully(b);
        return b;
    }

    private static int count(int n, int max) throws IOException {
        if (n < 0 || n > max) throw new IOException("bad count " + n);
        return n;
    }
}
