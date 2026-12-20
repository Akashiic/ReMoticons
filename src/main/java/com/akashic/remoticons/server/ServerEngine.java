package com.akashic.remoticons.server;

import java.io.File;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;

import com.akashic.remoticons.Net;
import com.akashic.remoticons.ReMoticons;
import com.akashic.remoticons.engine.EmoteLibrary;
import com.akashic.remoticons.engine.Placement;
import com.akashic.remoticons.engine.Seal;
import com.akashic.remoticons.engine.Sessions;
import com.akashic.remoticons.engine.Unlocks;
import com.akashic.remoticons.engine.Wire;
import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

/**
 * The emote engine on the server (dedicated or the integrated one of singleplayer): reads the emotes folder, sends
 * the catalog and the files to clients that have ReMoticons (each file sealed with a key of that connection alone,
 * see {@link Seal}), takes their requests to the {@link Sessions} and keeps
 * every client in range told who plays what. Server thread only (FML hands the channel's packets to it there).
 */
public final class ServerEngine {

    private static ServerEngine current;

    private final MinecraftServer server;
    private final File folder;
    private EmoteLibrary library = EmoteLibrary.empty();
    private final Sessions sessions = new Sessions(ServerConfig.RULES);
    private final UnlockStore unlocks;
    /** Players whose client said hello, by UUID (the entity id changes on respawn). */
    private final Map<UUID, Client> clients = new HashMap<>();
    /** Keys agreed with each player since he joined: a key costs the server some milliseconds, so they are few. */
    private final Map<UUID, Integer> handshakes = new HashMap<>();
    private static final int MAX_HANDSHAKES = 5;
    /** Players whose client speaks another protocol (logged once). */
    private final Set<UUID> mismatched = new HashSet<>();
    private final Map<Integer, EntityPlayerMP> byEntity = new HashMap<>();
    private long byEntityTick = -1;
    private long tick;

    /** A client with ReMoticons. */
    private static final class Client {

        int entity;
        /** The world it was last told about (what it drew was dropped when it changed). */
        int dimension;
        /** The client's half of the key, as it sent it, and the server's half and the key of this connection. */
        final byte[] clientKey;
        final Seal.Half half;
        final Seal.Key key;
        /** What it was last told: emoting entity to the session version it saw. */
        final Map<Integer, Long> told = new HashMap<>();
        /** Pieces of files still to send. */
        final Deque<Object[]> uploads = new ArrayDeque<>();
        /** Files already queued for it (each is sent once), and the bytes queued since it joined. */
        final Set<String> queued = new HashSet<>();
        long queuedBytes;
        /** When it was last sent the catalog in answer to a hello. */
        long catalogTick = Long.MIN_VALUE;
        /** What it was last told it may use (null: nothing yet). */
        Wire.Owned owned;

        Client(byte[] clientKey, Seal.Half half, Seal.Key key) {
            this.clientKey = clientKey;
            this.half = half;
            this.key = key;
        }

        Wire.Catalog catalog(EmoteLibrary library) {
            return new Wire.Catalog(half.publicKey(), library.catalog());
        }
    }

    private ServerEngine(MinecraftServer server) {
        this.server = server;
        this.folder = server.getFile(ServerConfig.folder);
        this.unlocks = new UnlockStore(server.getFile(ServerConfig.unlocksFile));
    }

    /** The engine of the running server, or null. */
    public static ServerEngine current() {
        return current;
    }

    public static void start(MinecraftServer server) {
        current = new ServerEngine(server);
        current.reload();
        ServerEngine e = current;
        BukkitTeleports.start(
            entity -> current == e && e.sessions.carried(entity),
            entity -> e.effects.notice(entity, "carried_teleport", ""),
            entity -> e.sessions.carrierMoved(entity, e.tick));
    }

    public static void stop() {
        current = null;
    }

    /** Reads the folder again and sends the new catalog to everyone. */
    public EmoteLibrary reload() {
        library = EmoteLibrary.scan(folder);
        for (String w : library.warnings()) ReMoticons.LOG.warn("Emotes: {}", w);
        ReMoticons.LOG.info(
            "Emotes: {} read from {}",
            library.emotes()
                .size(),
            folder.getAbsolutePath());
        for (Object o : server.getConfigurationManager().playerEntityList) {
            EntityPlayerMP p = (EntityPlayerMP) o;
            Client c = clients.get(p.getUniqueID());
            if (c == null) continue;
            // pieces of the old files: the client asks again for what it still lacks
            c.uploads.clear();
            c.queued.clear();
            c.queuedBytes = 0;
            send(p, c.catalog(library));
            c.owned = null;
            owned(p, c);
        }
        return library;
    }

    public EmoteLibrary library() {
        return library;
    }

    public File folder() {
        return folder;
    }

    // -- the world, as the sessions see it ---------------------------------------------------------------------------

    private EntityPlayerMP player(int entity) {
        if (byEntityTick != tick) {
            byEntityTick = tick;
            byEntity.clear();
            for (Object o : server.getConfigurationManager().playerEntityList) {
                EntityPlayerMP p = (EntityPlayerMP) o;
                byEntity.put(p.getEntityId(), p);
            }
        }
        EntityPlayerMP p = byEntity.get(entity);
        return p != null && !p.isDead && p.getEntityId() == entity ? p : null;
    }

    private static Sessions.Actor actor(EntityPlayerMP p) {
        return p == null ? null : new Sessions.Actor() {

            @Override
            public int entity() {
                return p.getEntityId();
            }

            @Override
            public int dimension() {
                return p.dimension;
            }

            @Override
            public double x() {
                return p.posX;
            }

            @Override
            public double y() {
                return p.posY - p.yOffset;
            }

            @Override
            public double z() {
                return p.posZ;
            }

            @Override
            public float yaw() {
                return p.rotationYaw;
            }

            @Override
            public boolean free() {
                return alive() && p.ridingEntity == null && !p.isPlayerSleeping();
            }

            @Override
            public boolean alive() {
                return !p.isDead && p.getHealth() > 0;
            }

            @Override
            public int vehicle() {
                return p.ridingEntity == null ? -1 : p.ridingEntity.getEntityId();
            }
        };
    }

    private final Sessions.World world = new Sessions.World() {

        @Override
        public Sessions.Actor actor(int entity) {
            return ServerEngine.actor(player(entity));
        }

        @Override
        public boolean fits(int dimension, double x, double y, double z) {
            WorldServer w = server.worldServerForDimension(dimension);
            if (w == null) return false;
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - 0.3, y + 0.01, z - 0.3, x + 0.3, y + 1.79, z + 0.3);
            return w.func_147461_a(box)
                .isEmpty();
        }
    };

    private final Sessions.Effects effects = new Sessions.Effects() {

        @Override
        public void place(Sessions.Actor a, double x, double y, double z, float yaw) {
            EntityPlayerMP p = player(a.entity());
            if (p == null) return;
            p.fallDistance = 0;
            BukkitTeleports.ours++;
            try {
                p.playerNetServerHandler.setPlayerLocation(x, y, z, yaw, p.rotationPitch);
            } finally {
                BukkitTeleports.ours--;
            }
        }

        @Override
        public void notice(int entity, String key, String arg) {
            EntityPlayerMP p = player(entity);
            if (p != null && clients.containsKey(p.getUniqueID())) send(p, new Wire.Notice(key, arg));
        }

        @Override
        public void mount(Sessions.Actor rider, Sessions.Actor carrier) {
            EntityPlayerMP r = player(rider.entity()), c = player(carrier.entity());
            if (r == null || c == null) return;
            r.fallDistance = 0;
            // EntityPlayerMP.mountEntity also tells the rider's own client; the others learn it from the tracker
            r.mountEntity(c);
        }

        @Override
        public void dismount(int rider, int carrier) {
            BukkitTeleports.ours++;
            try {
                down(rider, carrier);
            } finally {
                BukkitTeleports.ours--;
            }
        }

        private void down(int rider, int carrier) {
            EntityPlayerMP r = player(rider), c = player(carrier);
            if (r == null) return;
            if (c != null && r.ridingEntity == c) r.mountEntity(null);
            if (c == null || c.dimension != r.dimension || r.isDead || r.getDistanceSqToEntity(c) > 9) return;
            // down in front of the carrier, facing him; at his feet when there is no room in front
            double feet = c.posY - c.yOffset;
            double[] at = Placement.ahead(c.posX, c.posZ, c.rotationYaw, 0.7);
            if (!world.fits(c.dimension, at[0], feet, at[1])) at = new double[] { c.posX, c.posZ };
            r.fallDistance = 0;
            r.playerNetServerHandler.setPlayerLocation(at[0], feet, at[1], c.rotationYaw + 180, r.rotationPitch);
        }

        @Override
        public boolean bring(Sessions.Actor rider, Sessions.Actor carrier) {
            EntityPlayerMP r = player(rider.entity()), c = player(carrier.entity());
            if (r == null || c == null) return false;
            r.fallDistance = 0;
            // on Crucible through Bukkit: every world, and the other plugins (a protected region) may say no
            Boolean done = BukkitTeleports.bring(r.getUniqueID(), c.getUniqueID());
            boolean ok = done != null ? done : bringForge(r, c);
            if (ok) ReMoticons.LOG.info(
                "{} brought along to {} (carry emote, after a teleport)",
                r.getCommandSenderName(),
                c.getCommandSenderName());
            return ok;
        }
    };

    /** Without Bukkit: the one carried is moved to the carrier, to his world first when it is another. */
    private boolean bringForge(EntityPlayerMP r, EntityPlayerMP c) {
        BukkitTeleports.ours++;
        try {
            if (r.ridingEntity != null) r.mountEntity(null);
            double x = c.posX, y = c.posY - c.yOffset, z = c.posZ;
            float yaw = c.rotationYaw;
            if (r.dimension != c.dimension) {
                WorldServer to = server.worldServerForDimension(c.dimension);
                if (to == null) return false;
                server.getConfigurationManager()
                    .transferPlayerToDimension(r, c.dimension, new Teleporter(to) {

                        @Override
                        public void placeInPortal(Entity e, double px, double py, double pz, float pyaw) {
                            e.setLocationAndAngles(x, y, z, yaw, e.rotationPitch);
                            e.motionX = e.motionY = e.motionZ = 0;
                        }

                        @Override
                        public boolean placeInExistingPortal(Entity e, double px, double py, double pz, float pyaw) {
                            placeInPortal(e, px, py, pz, pyaw);
                            return true;
                        }

                        @Override
                        public boolean makePortal(Entity e) {
                            return true;
                        }

                        @Override
                        public void removeStalePortalLocations(long time) {}
                    });
                if (r.dimension != c.dimension) return false;
            }
            r.playerNetServerHandler.setPlayerLocation(x, y, z, yaw, r.rotationPitch);
            return true;
        } finally {
            BukkitTeleports.ours--;
        }
    }

    // -- messages ------------------------------------------------------------------------------------------------

    private void send(EntityPlayerMP p, Wire.Message m) {
        Net.channel()
            .sendTo(Net.packet(m), p);
    }

    void received(EntityPlayerMP p, Wire.Message m) {
        int e = p.getEntityId();
        if (m instanceof Wire.Hello) {
            hello(p, (Wire.Hello) m);
            return;
        }
        Client c = clients.get(p.getUniqueID());
        if (c == null) return;
        if (m instanceof Wire.Want) {
            // each file once per catalog, and no more bytes in all than twice the whole library and a margin: a client
            // cannot make the server send the same file over and over
            long budget = 2 * library.totalBytes() + Wire.MAX_FILE;
            for (String hash : ((Wire.Want) m).hashes) {
                byte[] b = library.blob(hash);
                if (b == null || c.queued.contains(hash) || c.queuedBytes + b.length > budget) continue;
                c.queued.add(hash);
                c.queuedBytes += b.length;
                for (int off = 0; off < b.length || off == 0; off += Wire.BLOB_PIECE) {
                    c.uploads.add(new Object[] { hash, b, off });
                    if (b.length == 0) break;
                }
            }
        } else if (m instanceof Wire.Use) {
            EmoteLibrary.Loaded l = library.get(((Wire.Use) m).emote);
            if (l != null && !mayUse(p, l.def.id())) {
                send(p, new Wire.Notice("locked", l.def.id()));
                return;
            }
            sessions.use(actor(p), l == null ? null : l.def, tick, effects);
        } else if (m instanceof Wire.StopMine) {
            sessions.stop(e, effects);
        } else if (m instanceof Wire.Join) {
            Sessions.Session s = sessions.of(((Wire.Join) m).entity);
            if (ServerConfig.joinNeedsUnlock && s != null && !mayUse(p, s.emote.id())) {
                send(p, new Wire.Notice("locked", s.emote.id()));
                return;
            }
            sessions.join(actor(p), ((Wire.Join) m).entity, world, tick, effects);
        } else if (m instanceof Wire.Grab) {
            Sessions.Session session = sessions.of(e);
            if (session == null || !session.waiting()) return;
            boolean carry = session.emote.carry();
            if (carry && !mayGrab(p)) {
                send(p, new Wire.Notice("grab_denied", ""));
                return;
            }
            int target = ((Wire.Grab) m).entity;
            EntityPlayerMP other = player(target);
            boolean operator = !carry && isOp(p);
            if (!carry) {
                if (!operator) {
                    send(p, new Wire.Notice("grab_denied", ""));
                    return;
                }
                if (other == null || !clients.containsKey(other.getUniqueID())) {
                    send(p, new Wire.Notice("grab_gone", ""));
                    return;
                }
                if (ServerConfig.joinNeedsUnlock && !mayUse(other, session.emote.id())) {
                    send(p, new Wire.Notice("grab_locked", ""));
                    return;
                }
            }
            if (sessions.grab(actor(p), target, world, tick, effects, operator)) {
                effects.notice(target, carry ? "grabbed" : "forced_join", p.getCommandSenderName());
                ReMoticons.LOG.info(
                    "{} added {} to {} by click",
                    p.getCommandSenderName(),
                    other == null ? target : other.getCommandSenderName(),
                    session.emote.id());
            }
        }
    }

    /**
     * A client says it has ReMoticons. The same hello again (the client repeats it until the catalog comes) gets the
     * catalog again; a new key starts the connection over, a few times at most.
     */
    private void hello(EntityPlayerMP p, Wire.Hello h) {
        UUID id = p.getUniqueID();
        if (h.protocol != Wire.PROTOCOL) {
            if (!mismatched.add(id)) return; // said once per login
            ReMoticons.LOG.info(
                "{} has ReMoticons with emote protocol {} (this server: {}): no emotes for him",
                p.getCommandSenderName(),
                h.protocol,
                Wire.PROTOCOL);
            return;
        }
        Client old = clients.get(id);
        if (old != null && Arrays.equals(old.clientKey, h.clientKey)) {
            // the client repeats its hello until the catalog comes: answer again, but not more than every 5 s
            if (tick - old.catalogTick < 100) return;
            old.catalogTick = tick;
            send(p, old.catalog(library));
            old.owned = null;
            owned(p, old);
            return;
        }
        int n = handshakes.getOrDefault(id, 0);
        if (n >= MAX_HANDSHAKES) return;
        handshakes.put(id, n + 1);
        Seal.Half half = Seal.half();
        Seal.Key key;
        try {
            key = half.agree(h.clientKey);
        } catch (GeneralSecurityException ex) {
            ReMoticons.LOG.info("{} sent an unusable emote key: {}", p.getCommandSenderName(), ex.getMessage());
            return;
        }
        Client c = new Client(h.clientKey.clone(), half, key);
        c.entity = p.getEntityId();
        c.dimension = p.dimension;
        c.catalogTick = tick;
        clients.put(id, c); // a client that starts over gets everyone's emotes again (its told list is empty)
        send(p, c.catalog(library));
        owned(p, c);
    }

    // -- who may use what ----------------------------------------------------------------------------------------

    /** Operators (and the owner of a singleplayer world) use every emote. */
    boolean isOp(EntityPlayerMP p) {
        if (server.isSinglePlayer() && p.getCommandSenderName()
            .equals(server.getServerOwner())) return true;
        return server.getConfigurationManager()
            .func_152596_g(p.getGameProfile());
    }

    private boolean hasAll(EntityPlayerMP p, Unlocks u) {
        return !ServerConfig.locked || isOp(p)
            || u.hasAll(p.getUniqueID())
            || BukkitPerms.has(p.getUniqueID(), "remoticons.todos");
    }

    private static boolean holds(EntityPlayerMP p, Unlocks u, String emote) {
        return u.has(p.getUniqueID(), emote) || BukkitPerms.has(p.getUniqueID(), "remoticons.emote." + emote);
    }

    /** Whether the player may start this emote. */
    /** Whether he may pick another player up with a click ({@link ServerConfig#grab}). */
    boolean mayGrab(EntityPlayerMP p) {
        if ("everyone".equals(ServerConfig.grab)) return true;
        if (!"permission".equals(ServerConfig.grab)) return false;
        return isOp(p) || BukkitPerms.has(p.getUniqueID(), "remoticons.carregar.forcar");
    }

    boolean mayUse(EntityPlayerMP p, String emote) {
        Unlocks u = unlocks.get();
        return hasAll(p, u) || holds(p, u, emote);
    }

    /** What the player may use, of this catalog (the file and "all" looked at once, not once an emote). */
    private Wire.Owned ownedBy(EntityPlayerMP p) {
        Unlocks u = unlocks.get();
        if (hasAll(p, u)) return new Wire.Owned(true, new ArrayList<>());
        List<String> ids = new ArrayList<>();
        for (String id : library.emotes()
            .keySet()) if (holds(p, u, id)) ids.add(id);
        return new Wire.Owned(false, ids);
    }

    /** Tells the client what it may use, if that changed since it was last told. */
    private void owned(EntityPlayerMP p, Client c) {
        Wire.Owned now = ownedBy(p);
        Wire.Owned was = c.owned;
        if (was != null && was.all == now.all && was.ids.equals(now.ids)) return;
        c.owned = now;
        send(p, now);
    }

    /** Tells an online player what he may use now (after a command changed it). */
    void refresh(UUID player) {
        for (Object o : server.getConfigurationManager().playerEntityList) {
            EntityPlayerMP p = (EntityPlayerMP) o;
            Client c = clients.get(p.getUniqueID());
            if (c != null && p.getUniqueID()
                .equals(player)) owned(p, c);
        }
    }

    /** The unlocks, for the commands: change them, then {@link #saveUnlocks()} and {@link #refresh}. */
    public Unlocks unlocks() {
        return unlocks.fresh();
    }

    /** Whether the unlocks file can be written now (false while it cannot be read: writing would erase it). */
    public boolean unlocksWritable() {
        return unlocks.writable();
    }

    /** Writes the unlocks; false when that failed (see the server log). */
    public boolean saveUnlocks() {
        return unlocks.save();
    }

    public File unlocksFile() {
        return unlocks.file();
    }

    /**
     * The player a command names: online by name, a UUID as it is, or a name some player had on this server (Forge's
     * username cache, then the unlocks file). Never asks Mojang: Minecraft's own profile lookup does, on the server
     * thread, and on an offline-mode backend (behind Velocity) it falls back to an offline UUID when Mojang does not
     * answer, which would give the emote to nobody. Null when unknown, or when two players had that name.
     */
    public GameProfile profile(String arg) {
        EntityPlayerMP online = server.getConfigurationManager()
            .func_152612_a(arg);
        if (online != null) return online.getGameProfile();
        if (arg.length() == 36) {
            try {
                UUID id = UUID.fromString(arg);
                if (id.toString()
                    .equalsIgnoreCase(arg)) return new GameProfile(id, knownName(id));
            } catch (IllegalArgumentException notAUuid) {
                // a name, then
            }
        }
        UUID found = null;
        for (Map.Entry<UUID, String> e : net.minecraftforge.common.UsernameCache.getMap()
            .entrySet()) {
            if (!arg.equalsIgnoreCase(e.getValue())) continue;
            if (found != null && !found.equals(e.getKey())) return null; // two players had that name
            found = e.getKey();
        }
        if (found == null) for (Map.Entry<UUID, Unlocks.Entry> e : unlocks.get()
            .players()
            .entrySet()) {
                if (!arg.equalsIgnoreCase(
                    e.getValue()
                        .name()))
                    continue;
                if (found != null && !found.equals(e.getKey())) return null;
                found = e.getKey();
            }
        return found == null ? null : new GameProfile(found, knownName(found));
    }

    private String knownName(UUID id) {
        String name = net.minecraftforge.common.UsernameCache.getLastKnownUsername(id);
        if (name == null) {
            Unlocks.Entry e = unlocks.get()
                .players()
                .get(id);
            name = e == null ? "" : e.name();
        }
        return name == null || name.isEmpty() ? id.toString() : name;
    }

    /** Whether this player is an operator, for the command that shows what someone has. */
    public boolean isOp(GameProfile profile) {
        return server.getConfigurationManager()
            .func_152596_g(profile);
    }

    // -- every tick ----------------------------------------------------------------------------------------------

    void tick() {
        tick++;
        sessions.tick(tick, world, effects);
        if (tick % 100 == 0) BukkitTeleports.check();
        for (Object o : server.getConfigurationManager().playerEntityList) {
            EntityPlayerMP viewer = (EntityPlayerMP) o;
            Client c = clients.get(viewer.getUniqueID());
            if (c == null) continue;
            if (c.entity != viewer.getEntityId()) {
                // respawned: a new entity, and the client dropped what it was drawing
                c.entity = viewer.getEntityId();
                c.told.clear();
            }
            if (c.dimension != viewer.dimension) {
                // another world (a teleport keeps the entity id): told again what is played around him
                c.dimension = viewer.dimension;
                c.told.clear();
            }
            tell(viewer, c);
            upload(viewer, c);
            // op status, permissions and the unlocks file can change without a command of ours: looked at every 5 s
            if ((tick + viewer.getEntityId()) % 100 == 0) owned(viewer, c);
        }
    }

    /** Sends a client the emotes that started or changed near him, and the ends of the ones he saw. */
    private void tell(EntityPlayerMP viewer, Client c) {
        Map<Integer, Long> seen = c.told;
        Set<Integer> now = new HashSet<>();
        double range = ServerConfig.viewRange;
        for (int e : sessions.playing()) {
            Sessions.Session s = sessions.of(e);
            EntityPlayerMP p = player(e);
            if (s == null || p == null || p.dimension != viewer.dimension) continue;
            if (p != viewer && p.getDistanceSqToEntity(viewer) > range * range) continue;
            now.add(e);
            Long v = seen.get(e);
            if (v != null && v == s.version()) continue;
            seen.put(e, s.version());
            send(
                viewer,
                new Wire.Play(
                    e,
                    s.emote.id(),
                    s.roleOf(e),
                    (int) Math.min(Integer.MAX_VALUE, tick - s.since()),
                    s.x,
                    s.y,
                    s.z,
                    s.yaw,
                    s.waiting()));
        }
        for (Iterator<Integer> it = seen.keySet()
            .iterator(); it.hasNext();) {
            int e = it.next();
            if (now.contains(e)) continue;
            it.remove();
            send(viewer, new Wire.Stop(e));
        }
    }

    /** At most 64 KB a tick to each client (1.2 MB a second). */
    private void upload(EntityPlayerMP p, Client c) {
        Deque<Object[]> q = c.uploads;
        for (int i = 0; i < 2 && !q.isEmpty(); i++) {
            Object[] piece = q.poll();
            byte[] b = (byte[]) piece[1];
            int off = (Integer) piece[2];
            int len = Math.min(Wire.BLOB_PIECE, b.length - off);
            byte[] data = new byte[Math.max(0, len)];
            System.arraycopy(b, off, data, 0, data.length);
            String hash = (String) piece[0];
            send(p, new Wire.Blob(hash, b.length, off, c.key.seal(data, hash, b.length, off)));
        }
    }

    void left(EntityPlayerMP p) {
        sessions.stop(p.getEntityId(), effects);
        clients.remove(p.getUniqueID());
        handshakes.remove(p.getUniqueID());
        mismatched.remove(p.getUniqueID());
    }

    /** Lists the emotes, for the command. */
    public List<String> describe() {
        List<String> out = new ArrayList<>();
        for (EmoteLibrary.Loaded l : library.emotes()
            .values()) {
            out.add(
                l.def.id() + (l.def.interaction() ? " (" + l.def.roles()
                    .size() + " jogadores)" : "") + " - " + l.path);
        }
        return out;
    }

    /** FML handlers, registered once on both sides (they do nothing without a running engine). */
    public static final class Events {

        @SubscribeEvent
        public void onPacket(FMLNetworkEvent.ServerCustomPacketEvent event) {
            ServerEngine s = current;
            if (s == null || !(event.handler instanceof NetHandlerPlayServer)) return;
            EntityPlayerMP player = ((NetHandlerPlayServer) event.handler).playerEntity;
            if (player == null) return;
            Wire.Message m;
            try {
                m = Wire.decodeFromClient(Net.payload(event.packet));
            } catch (IOException e) {
                ReMoticons.LOG
                    .debug("Unreadable emote packet from {}: {}", player.getCommandSenderName(), e.toString());
                return;
            }
            s.received(player, m);
        }

        @SubscribeEvent
        public void onTick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.END && current != null) current.tick();
        }

        @SubscribeEvent
        public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            if (current != null && event.player instanceof EntityPlayerMP) current.left((EntityPlayerMP) event.player);
        }

        @SubscribeEvent
        public void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
            if (current == null) return;
            int e = event.player.getEntityId();
            // a carry follows its carrier to another world (and brings back a carried player who was moved away)
            if (current.sessions.carrying(e) || current.sessions.carried(e)) return;
            current.sessions.stop(e, current.effects);
        }

        public static void register() {
            Events e = new Events();
            Net.channel()
                .register(e);
            FMLCommonHandler.instance()
                .bus()
                .register(e);
        }
    }
}
