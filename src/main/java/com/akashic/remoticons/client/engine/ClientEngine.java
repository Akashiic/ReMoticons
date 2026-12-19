package com.akashic.remoticons.client.engine;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import com.akashic.remoticons.Net;
import com.akashic.remoticons.ReMoticons;
import com.akashic.remoticons.emote.Emote;
import com.akashic.remoticons.emote.EmoteRegistry;
import com.akashic.remoticons.engine.AnimationFile;
import com.akashic.remoticons.engine.EmoteDef;
import com.akashic.remoticons.engine.EmoteFormatException;
import com.akashic.remoticons.engine.EmoteLibrary;
import com.akashic.remoticons.engine.Wire;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

/**
 * The emote engine on the client: says hello to the server, takes its catalog, fetches the emote files it lacks
 * (kept in {@code .minecraft/remoticons/cache/} by their SHA-1, so a file comes down once for every server that has
 * it), and keeps who is playing what. Drawing is {@link EmoteRender}; the local player's side (stop on moving, held in
 * place) is {@link LocalPlayer}; the button of interactions is {@link JoinPrompt}. Client thread.
 */
public final class ClientEngine {

    public static final ClientEngine INSTANCE = new ClientEngine();

    private static final int MAX_BLOB = 1024 * 1024;

    private boolean helloSent;
    private int hellos;
    private int inWorld;
    private boolean serverHasEngine;
    private final Map<String, Wire.Entry> catalog = new LinkedHashMap<>();
    private final Map<String, EmoteDef> defs = new HashMap<>();
    private final Map<String, ResourceLocation> icons = new HashMap<>();
    private final Map<String, byte[]> incoming = new HashMap<>();
    private final Map<String, Set<Integer>> pieces = new HashMap<>();
    final Map<Integer, Playing> playing = new HashMap<>();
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

    // -- the player's own requests ---------------------------------------------------------------------------------

    /** Asks the server to play an emote. */
    public void use(Emote emote) {
        if (!serverHasEngine) {
            notice("no_server", "");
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
        } else if (m instanceof Wire.Notice) {
            Wire.Notice n = (Wire.Notice) m;
            notice(n.key, n.arg);
        }
    }

    private void catalog(Wire.Catalog c) {
        serverHasEngine = true;
        catalog.clear();
        defs.clear();
        List<Emote> emotes = new ArrayList<>();
        Set<String> want = new HashSet<>();
        for (Wire.Entry e : c.entries) {
            catalog.put(e.id, e);
            emotes.add(new Emote(e.id, e.name, e.roles));
            if (!cached(e.file)) want.add(e.file);
            if (!e.icon.isEmpty() && !icons.containsKey(e.id) && !cached(e.icon)) want.add(e.icon);
        }
        EmoteRegistry.replace(emotes);
        Set<String> loaded = new HashSet<>();
        for (Wire.Entry e : c.entries) {
            if (!want.contains(e.file) && loaded.add(e.file)) load(e.file);
            if (!e.icon.isEmpty() && !want.contains(e.icon)) loadIcon(e.icon);
        }
        if (!want.isEmpty()) send(new Wire.Want(new ArrayList<>(want)));
        ReMoticons.LOG.info("The server has {} emotes; {} files to fetch", c.entries.size(), want.size());
    }

    private void blob(Wire.Blob b) {
        if (b.total < 0 || b.total > MAX_BLOB || b.offset < 0 || b.offset + b.data.length > b.total) return;
        byte[] buf = incoming.get(b.hash);
        if (buf == null || buf.length != b.total) {
            incoming.put(b.hash, buf = new byte[b.total]);
            pieces.put(b.hash, new HashSet<>());
        }
        System.arraycopy(b.data, 0, buf, b.offset, b.data.length);
        Set<Integer> got = pieces.get(b.hash);
        got.add(b.offset);
        int needed = Math.max(1, (b.total + Wire.BLOB_PIECE - 1) / Wire.BLOB_PIECE);
        if (got.size() < needed) return;
        incoming.remove(b.hash);
        pieces.remove(b.hash);
        if (!EmoteLibrary.sha1(buf)
            .equals(b.hash)) {
            ReMoticons.LOG.warn("An emote file came damaged ({}); left out", b.hash);
            return;
        }
        try {
            File f = cacheFile(b.hash);
            f.getParentFile()
                .mkdirs();
            Files.write(f.toPath(), buf);
        } catch (IOException e) {
            ReMoticons.LOG.warn("Could not keep emote file {}: {}", b.hash, e.getMessage());
        }
        if (load(b.hash, buf) == 0) loadIcon(b.hash, buf);
    }

    // -- the cache -------------------------------------------------------------------------------------------------

    private static File cacheFile(String hash) {
        return new File(Minecraft.getMinecraft().mcDataDir, "remoticons/cache/" + hash);
    }

    private static boolean valid(String hash) {
        return hash.length() == 40 && hash.matches("[0-9a-f]+");
    }

    private static boolean cached(String hash) {
        return valid(hash) && cacheFile(hash).isFile();
    }

    private static byte[] read(String hash) {
        try {
            byte[] b = Files.readAllBytes(cacheFile(hash).toPath());
            if (EmoteLibrary.sha1(b)
                .equals(hash)) return b;
        } catch (IOException ignored) {}
        return null;
    }

    private void load(String hash) {
        byte[] b = read(hash);
        if (b == null) {
            send(new Wire.Want(java.util.Collections.singletonList(hash)));
            return;
        }
        load(hash, b);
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
                    defs.put(d.id(), d.withCarry(e.carry));
                    n++;
                }
            }
            return n;
        } catch (EmoteFormatException e) {
            ReMoticons.LOG.warn("Emote file {} could not be read: {}", hash, e.getMessage());
            return 0;
        }
    }

    private void loadIcon(String hash) {
        byte[] b = read(hash);
        if (b != null) loadIcon(hash, b);
    }

    private void loadIcon(String hash, byte[] png) {
        BufferedImage img;
        try {
            img = ImageIO.read(new ByteArrayInputStream(png));
        } catch (IOException e) {
            img = null;
        }
        if (img == null) return;
        for (Wire.Entry e : catalog.values()) {
            if (!e.icon.equals(hash) || icons.containsKey(e.id)) continue;
            icons.put(
                e.id,
                Minecraft.getMinecraft()
                    .getTextureManager()
                    .getDynamicTextureLocation("remoticons_" + e.id, new DynamicTexture(img)));
        }
    }

    // -- the connection --------------------------------------------------------------------------------------------

    private void reset() {
        helloSent = false;
        hellos = 0;
        inWorld = 0;
        serverHasEngine = false;
        catalog.clear();
        defs.clear();
        incoming.clear();
        pieces.clear();
        playing.clear();
        Carry.clear();
        EmoteRegistry.replace(new ArrayList<>());
        Minecraft mc = Minecraft.getMinecraft();
        for (ResourceLocation r : icons.values()) mc.getTextureManager()
            .deleteTexture(r);
        icons.clear();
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
        ticks++;
        // Hello once the world is up, again a few times until the server answers (a server without the engine never
        // does, and that is fine). Sent at the very first tick, the integrated server's side of the connection may
        // still be in FML's handshake and drop it.
        inWorld++;
        if (!serverHasEngine && hellos < 5 && inWorld >= 20 + hellos * 100) {
            hellos++;
            helloSent = true;
            send(new Wire.Hello(Wire.PROTOCOL));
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
            Events e = new Events();
            Net.channel()
                .register(e);
            FMLCommonHandler.instance()
                .bus()
                .register(e);
        }
    }

    private volatile boolean disconnected;
}
