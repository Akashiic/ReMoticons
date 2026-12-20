package com.akashic.remoticons.client.engine;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import com.akashic.remoticons.Net;
import com.akashic.remoticons.ReMoticons;
import com.akashic.remoticons.emote.Emote;
import com.akashic.remoticons.emote.EmoteRegistry;
import com.akashic.remoticons.engine.AnimationFile;
import com.akashic.remoticons.engine.Download;
import com.akashic.remoticons.engine.EmoteDef;
import com.akashic.remoticons.engine.EmoteFormatException;
import com.akashic.remoticons.engine.EmoteLibrary;
import com.akashic.remoticons.engine.Seal;
import com.akashic.remoticons.engine.Wire;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

/**
 * The emote engine on the client: says hello to the server (with its half of the connection's key, see {@link Seal}),
 * takes its catalog, fetches the emote files it lacks, sealed with that key, and keeps who is playing what. The files
 * are kept <b>in memory only</b>, for the connection: nothing of an emote is written to the player's disk (the disk
 * cache of older versions, {@code .minecraft/remoticons/cache/}, is deleted at start). Drawing is {@link EmoteRender};
 * the local player's side (stop on moving, held in
 * place) is {@link LocalPlayer}; the button of interactions is {@link JoinPrompt}. Client thread.
 */
public final class ClientEngine {

    public static final ClientEngine INSTANCE = new ClientEngine();

    private boolean helloSent;
    private int hellos;
    private int inWorld;
    private boolean serverHasEngine;
    private final Map<String, Wire.Entry> catalog = new LinkedHashMap<>();
    private final Map<String, EmoteDef> defs = new HashMap<>();
    private final Map<String, ResourceLocation> icons = new HashMap<>();
    /** This connection's half of the key (made at the first hello) and the key, once the catalog came. */
    private Seal.Half half;
    private Seal.Key key;
    /** The files that came, by SHA-1, for this connection only; and the ones asked for and not here yet. */
    private final Map<String, byte[]> files = new HashMap<>();
    private final Set<String> wanted = new HashSet<>();
    /** The icon file each emote's texture was made from. */
    private final Map<String, String> iconFiles = new HashMap<>();
    /** The most bytes of emote files kept in memory, with the ones on the way (the server sends at most 32 MB). */
    private static final long MAX_MEMORY = 48L * 1024 * 1024;
    /** The most hashes in one request (a packet to the server holds at most 32767 bytes). */
    private static final int WANT_CHUNK = 500;
    private final Download download = new Download();
    final Map<Integer, Playing> playing = new HashMap<>();
    /** What the server lets this player use: every emote, or these ids (nothing until it says). */
    private boolean ownsAll;
    private final Set<String> owned = new HashSet<>();
    /** The emote the editor's preview shows on the player (drawn in screens only), and since when. */
    private String preview;
    private double previewStart;
    private long ticks;

    private ClientEngine() {}

    /** Whether the server runs the emote engine (it sent its catalog). */
    public boolean serverHasEngine() {
        return serverHasEngine;
    }

    /** The client tick count, with the partial tick, for animation time. */
    double now(float partial) {
        return ticks + partial;
    }

    /** The emote with that id, once its file is here; null otherwise. */
    EmoteDef def(String id) {
        return defs.get(id);
    }

    /** The icon the server sent for an emote, or null. */
    public ResourceLocation icon(String id) {
        return icons.get(id);
    }

    /** The emote a player is playing, or null. */
    Playing playing(int entity) {
        return playing.get(entity);
    }

    /** Whether the server lets this player use the emote (the others are shown locked). */
    public boolean owns(String id) {
        return ownsAll || owned.contains(id);
    }

    /** Whether the server lets this player use every emote (an operator, or one given them all). */
    public boolean ownsAll() {
        return ownsAll;
    }

    /**
     * Shows an emote on the local player where a screen draws him (the editor's preview), from its start and over
     * again; null stops it. The world still shows what the server says he plays.
     */
    public void preview(String id) {
        preview = id;
        previewStart = now(0);
    }

    /** Whether the emote's file is here, so a preview can show it. */
    public boolean ready(String id) {
        return defs.containsKey(id);
    }

    /** What a screen draws the local player playing: the editor's preview, or else what he plays. */
    Playing inScreen(int entity) {
        Minecraft mc = Minecraft.getMinecraft();
        if (preview == null || mc.thePlayer == null || entity != mc.thePlayer.getEntityId()) return playing.get(entity);
        EmoteDef def = defs.get(preview);
        if (def == null) return playing.get(entity);
        String role = def.interaction() ? def.roles()
            .get(0) : "";
        Playing p = new Playing(entity, preview, role, previewStart, 0, 0, 0, 0, false);
        // over again: a loop goes on by itself, the rest starts over a second after it ended
        double now = now(0);
        if (p.over(def, now - 20)) {
            previewStart = now;
            p = new Playing(entity, preview, role, previewStart, 0, 0, 0, 0, false);
        }
        return p;
    }

    // -- the player's own requests ---------------------------------------------------------------------------------

    /** Asks the server to play an emote. */
    public void use(Emote emote) {
        if (!serverHasEngine) {
            notice("no_server", "");
            return;
        }
        if (!owns(emote.id())) {
            notice("locked", emote.id());
            return;
        }
        send(new Wire.Use(emote.id()));
    }

    void stopMine() {
        if (!serverHasEngine) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null) {
            Playing p = playing.get(mc.thePlayer.getEntityId());
            if (p != null && !p.stopping()) p.stopped = now(0); // at once, without waiting for the server
        }
        send(new Wire.StopMine());
    }

    void join(int entity) {
        if (serverHasEngine) send(new Wire.Join(entity));
    }

    /**
     * Waiting in a carry emote, the local player clicked another player: the server decides whether he picks him up.
     */
    void grab(int entity) {
        if (serverHasEngine) send(new Wire.Grab(entity));
    }

    private void send(Wire.Message m) {
        Net.channel()
            .sendToServer(Net.packet(m));
    }

    // -- the server's messages -------------------------------------------------------------------------------------

    void received(Wire.Message m) {
        if (m instanceof Wire.Catalog) {
            catalog((Wire.Catalog) m);
        } else if (m instanceof Wire.Blob) {
            blob((Wire.Blob) m);
        } else if (m instanceof Wire.Play) {
            Wire.Play p = (Wire.Play) m;
            playing.put(
                p.entity,
                new Playing(p.entity, p.emote, p.role, ticks - p.elapsedTicks, p.x, p.y, p.z, p.yaw, p.waiting));
        } else if (m instanceof Wire.Stop) {
            Playing p = playing.get(((Wire.Stop) m).entity);
            if (p != null && !p.stopping()) p.stopped = now(0);
        } else if (m instanceof Wire.Owned) {
            Wire.Owned o = (Wire.Owned) m;
            ownsAll = o.all;
            owned.clear();
            owned.addAll(o.ids);
        } else if (m instanceof Wire.Notice) {
            Wire.Notice n = (Wire.Notice) m;
            notice(n.key, n.arg);
        }
    }

    private void catalog(Wire.Catalog c) {
        if (half == null) return; // no hello of ours in this connection
        try {
            key = half.agree(c.serverKey);
        } catch (GeneralSecurityException e) {
            ReMoticons.LOG.warn("The server's emote key is unusable ({}); no emotes", e.getMessage());
            return;
        }
        serverHasEngine = true;
        catalog.clear();
        defs.clear();
        // pieces on the way were sealed for the catalog before; what is still missing is asked for again below
        download.clear();
        wanted.clear();
        List<Emote> emotes = new ArrayList<>();
        List<Wire.Entry> entries = c.entries.size() > EmoteLibrary.MAX_EMOTES
            ? c.entries.subList(0, EmoteLibrary.MAX_EMOTES)
            : c.entries;
        // a texture made from an icon the emote no longer has is dropped
        for (Wire.Entry e : entries) {
            String had = iconFiles.get(e.id);
            if (had != null && !had.equals(e.icon)) dropIcon(e.id);
        }
        for (Wire.Entry e : entries) {
            catalog.put(e.id, e);
            emotes.add(new Emote(e.id, e.name, e.roles));
            if (valid(e.file) && !files.containsKey(e.file)) wanted.add(e.file);
            if (valid(e.icon) && !icons.containsKey(e.id) && !files.containsKey(e.icon)) wanted.add(e.icon);
        }
        // emotes of the old catalog that are gone lose their textures
        for (String id : new ArrayList<>(icons.keySet())) if (!catalog.containsKey(id)) dropIcon(id);
        EmoteRegistry.replace(emotes);
        // files of the old catalog that the new one no longer names are dropped
        Set<String> named = new HashSet<>();
        for (Wire.Entry e : entries) {
            named.add(e.file);
            named.add(e.icon);
        }
        files.keySet()
            .retainAll(named);
        Set<String> loaded = new HashSet<>();
        for (Wire.Entry e : entries) {
            byte[] f = files.get(e.file);
            if (f != null && loaded.add(e.file)) load(e.file, f);
            byte[] i = e.icon.isEmpty() ? null : files.get(e.icon);
            if (i != null) loadIcon(e.icon, i);
        }
        List<String> ask = new ArrayList<>(wanted);
        for (int i = 0; i < ask.size(); i += WANT_CHUNK)
            send(new Wire.Want(new ArrayList<>(ask.subList(i, Math.min(ask.size(), i + WANT_CHUNK)))));
        ReMoticons.LOG.info("The server has {} emotes; {} files to fetch", entries.size(), wanted.size());
    }

    private void blob(Wire.Blob b) {
        if (key == null || !wanted.contains(b.hash)) return;
        long kept = 0;
        for (byte[] f : files.values()) kept += f.length;
        switch (download.take(key, b, MAX_MEMORY - kept)) {
            case DONE:
                wanted.remove(b.hash);
                byte[] buf = download.done();
                files.put(b.hash, buf);
                if (load(b.hash, buf) == 0) loadIcon(b.hash, buf);
                break;
            case DAMAGED:
                wanted.remove(b.hash);
                ReMoticons.LOG.warn("An emote file came damaged ({}); left out", b.hash);
                break;
            case FULL:
                wanted.remove(b.hash);
                ReMoticons.LOG
                    .warn("The server's emotes passed {} MB in memory; {} left out", MAX_MEMORY >> 20, b.hash);
                break;
            case BAD:
                ReMoticons.LOG.debug("An emote piece was dropped ({})", b.hash);
                break;
            default:
                break;
        }
    }

    // -- the files -------------------------------------------------------------------------------------------------

    private void dropIcon(String id) {
        ResourceLocation r = icons.remove(id);
        iconFiles.remove(id);
        if (r != null) Minecraft.getMinecraft()
            .getTextureManager()
            .deleteTexture(r);
    }

    private static boolean valid(String hash) {
        return hash != null && hash.length() == 40 && hash.matches("[0-9a-f]+");
    }

    /** Reads an emote file into the emotes of the catalog that use it; how many it gave. */
    private int load(String hash, byte[] bytes) {
        boolean wanted = false;
        for (Wire.Entry e : catalog.values()) wanted |= e.file.equals(hash);
        if (!wanted) return 0;
        try {
            AnimationFile file = AnimationFile.parse(new String(bytes, StandardCharsets.UTF_8));
            int n = 0;
            for (EmoteDef d : EmoteDef.fromFile(file, new ArrayList<>())) {
                Wire.Entry e = catalog.get(d.id());
                if (e != null && e.file.equals(hash)) {
                    defs.put(
                        d.id(),
                        d.withCarry(e.carry)
                            .withForced(e.forced));
                    n++;
                }
            }
            return n;
        } catch (EmoteFormatException e) {
            ReMoticons.LOG.warn("Emote file {} could not be read: {}", hash, e.getMessage());
            return 0;
        }
    }

    private void loadIcon(String hash, byte[] png) {
        BufferedImage img;
        try {
            // read from memory: ImageIO would otherwise be free to keep a temporary copy on disk
            img = ImageIO.read(new MemoryCacheImageInputStream(new ByteArrayInputStream(png)));
        } catch (IOException e) {
            img = null;
        }
        if (img == null) return;
        for (Wire.Entry e : catalog.values()) {
            if (!e.icon.equals(hash) || icons.containsKey(e.id)) continue;
            iconFiles.put(e.id, hash);
            icons.put(
                e.id,
                Minecraft.getMinecraft()
                    .getTextureManager()
                    .getDynamicTextureLocation("remoticons_" + e.id, new DynamicTexture(img)));
        }
    }

    // -- the connection --------------------------------------------------------------------------------------------

    private void reset() {
        controller = null;
        half = null;
        key = null;
        files.clear();
        wanted.clear();
        helloSent = false;
        hellos = 0;
        inWorld = 0;
        serverHasEngine = false;
        ownsAll = false;
        owned.clear();
        preview = null;
        catalog.clear();
        defs.clear();
        download.clear();
        playing.clear();
        Carry.clear();
        EmoteRegistry.replace(new ArrayList<>());
        Minecraft mc = Minecraft.getMinecraft();
        for (ResourceLocation r : icons.values()) mc.getTextureManager()
            .deleteTexture(r);
        icons.clear();
        iconFiles.clear();
    }

    void notice(String key, String arg) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.ingameGUI == null) return;
        Emote e = EmoteRegistry.get(arg);
        String name = e != null ? com.akashic.remoticons.client.Emotes.name(e) : arg;
        mc.ingameGUI.func_110326_a(I18n.format("remoticons.notice." + key, name), false);
    }

    private void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) {
            if (helloSent || serverHasEngine) reset();
            return;
        }
        // A proxy (Velocity, BungeeCord) moving the player to another server does not close the connection: the
        // client only gets a new "join game", which makes a new player controller (a respawn or a change of world
        // does not). The new server knows nothing of this client, so everything starts over: a new key, a new hello,
        // its own catalog. A server without ReMoticons then leaves the wheel empty, as it should.
        if (controller != mc.playerController) {
            if (controller != null) {
                ReMoticons.LOG.info("Joined another server through the proxy; the emotes start over");
                reset();
            }
            controller = mc.playerController;
        }
        ticks++;
        // Hello once the world is up, again a few times until the server answers (a server without the engine never
        // does, and that is fine). Sent at the very first tick, the integrated server's side of the connection may
        // still be in FML's handshake and drop it.
        inWorld++;
        if (!serverHasEngine && hellos < 5 && inWorld >= 20 + hellos * 100) {
            hellos++;
            helloSent = true;
            if (half == null) half = Seal.half();
            send(new Wire.Hello(Wire.PROTOCOL, half.publicKey()));
        }
        double now = now(0);
        playing.values()
            .removeIf(p -> p.over(defs.get(p.emote), now));
        Carry.sync(playing, defs);
    }

    /** FML handlers. */
    public static final class Events {

        @SubscribeEvent
        public void onPacket(FMLNetworkEvent.ClientCustomPacketEvent event) {
            Wire.Message m;
            try {
                m = Wire.decodeFromServer(Net.payload(event.packet));
            } catch (IOException e) {
                return;
            }
            INSTANCE.received(m);
        }

        @SubscribeEvent
        public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
            INSTANCE.disconnected = true;
        }

        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.START) return;
            if (INSTANCE.disconnected) {
                INSTANCE.disconnected = false;
                INSTANCE.reset();
            }
            INSTANCE.tick();
        }

        public static void register() {
            purgeOldCache();
            Events e = new Events();
            Net.channel()
                .register(e);
            FMLCommonHandler.instance()
                .bus()
                .register(e);
        }
    }

    private volatile boolean disconnected;
    /** The player controller of the server joined last (see {@link #tick()}). */
    private Object controller;

    /**
     * Deletes the emote files older versions kept on disk ({@code .minecraft/remoticons/cache/}, files named by their
     * SHA-1), then the folders if they are left empty. Nothing else is touched.
     */
    static void purgeOldCache() {
        File root = new File(Minecraft.getMinecraft().mcDataDir, "remoticons");
        File cache = new File(root, "cache");
        File[] list = cache.listFiles();
        if (list == null) return;
        int n = 0;
        for (File f : list) if (f.isFile() && valid(f.getName()) && f.delete()) n++;
        String[] left = cache.list();
        if (left != null && left.length == 0) cache.delete();
        left = root.list();
        if (left != null && left.length == 0) root.delete();
        if (n > 0) ReMoticons.LOG.info("Deleted {} emote files kept on disk by an older ReMoticons", n);
    }
}
