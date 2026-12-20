package com.akashic.remoticons.engine;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The emotes of a server: every {@code .animation.json} under a folder, subfolders included (in name order, so the
 * order is the same on every start), with an optional icon {@code <id>.png} and an optional {@code <id>.emote.json}
 * ({@code {"name": "Dançar"}}; {@code "carry": true} makes a two-role emote a carry, {@link EmoteDef#carry()}) anywhere
 * in the same tree, or, for a file with one emote, beside it with the file's own
 * name ({@code colo.animation.json}, {@code colo.emote.json}, {@code colo.png}). Files are kept as bytes by their
 * SHA-1, which is what
 * clients cache them by. An id found twice keeps the first; problems go to {@link #warnings}, never stop the rest.
 * No Minecraft classes.
 */
public final class EmoteLibrary {

    public static final long MAX_FILE = 512 * 1024, MAX_ICON = 64 * 1024, MAX_TOTAL = 32L * 1024 * 1024;
    public static final int MAX_EMOTES = 1024, MAX_DEPTH = 16;

    /** One emote and where its data is. */
    public static final class Loaded {

        public final EmoteDef def;
        public final String name;
        public final String fileHash;
        public final String iconHash;
        public final String path;

        Loaded(EmoteDef def, String name, String fileHash, String iconHash, String path) {
            this.def = def;
            this.name = name;
            this.fileHash = fileHash;
            this.iconHash = iconHash;
            this.path = path;
        }
    }

    private final Map<String, Loaded> emotes;
    private final Map<String, byte[]> blobs;
    private final List<String> warnings;

    private EmoteLibrary(Map<String, Loaded> emotes, Map<String, byte[]> blobs, List<String> warnings) {
        this.emotes = Collections.unmodifiableMap(emotes);
        this.blobs = Collections.unmodifiableMap(blobs);
        this.warnings = Collections.unmodifiableList(warnings);
    }

    public static EmoteLibrary empty() {
        return new EmoteLibrary(new LinkedHashMap<>(), new HashMap<>(), new ArrayList<>());
    }

    /** The emotes by id, in the order they were found. */
    public Map<String, Loaded> emotes() {
        return emotes;
    }

    public Loaded get(String id) {
        return id == null ? null : emotes.get(id);
    }

    /** A file or icon by its hash, or null. */
    public byte[] blob(String hash) {
        return hash == null ? null : blobs.get(hash);
    }

    /** The bytes of every file and icon together. */
    public long totalBytes() {
        long n = 0;
        for (byte[] b : blobs.values()) n += b.length;
        return n;
    }

    public List<String> warnings() {
        return warnings;
    }

    /** The catalog clients receive. */
    public List<Wire.Entry> catalog() {
        List<Wire.Entry> out = new ArrayList<>();
        for (Loaded l : emotes.values()) {
            out.add(
                new Wire.Entry(
                    l.def.id(),
                    l.name,
                    l.fileHash,
                    l.iconHash,
                    l.def.interaction() ? l.def.roles()
                        .size() : 1,
                    l.def.carry(),
                    l.def.forced()));
        }
        return out;
    }

    /** Reads the folder (created when missing). */
    public static EmoteLibrary scan(File root) {
        List<String> warnings = new ArrayList<>();
        if (!root.isDirectory() && !root.mkdirs()) {
            warnings.add("could not create " + root);
            return new EmoteLibrary(new LinkedHashMap<>(), new HashMap<>(), warnings);
        }
        List<File> anims = new ArrayList<>();
        Map<String, File> icons = new HashMap<>(), metas = new HashMap<>();
        walk(root, 0, anims, icons, metas, warnings);
        Map<String, Loaded> emotes = new LinkedHashMap<>();
        Map<String, byte[]> blobs = new HashMap<>();
        long total = 0;
        for (File f : anims) {
            String rel = relative(root, f);
            if (f.length() > MAX_FILE) {
                warnings.add(rel + ": larger than " + MAX_FILE / 1024 + " KB, left out");
                continue;
            }
            byte[] bytes;
            List<EmoteDef> defs;
            try {
                bytes = Files.readAllBytes(f.toPath());
                AnimationFile file = AnimationFile.parse(new String(bytes, StandardCharsets.UTF_8));
                for (String w : file.warnings()) warnings.add(rel + ": " + w);
                List<String> w = new ArrayList<>();
                defs = EmoteDef.fromFile(file, w);
                for (String s : w) warnings.add(rel + ": " + s);
            } catch (IOException | EmoteFormatException e) {
                warnings.add(rel + ": " + e.getMessage());
                continue;
            }
            if (total + bytes.length > MAX_TOTAL) {
                warnings.add(rel + ": the emotes passed " + MAX_TOTAL / 1024 / 1024 + " MB, left out");
                continue;
            }
            String hash = sha1(bytes);
            boolean used = false;
            for (EmoteDef d : defs) {
                if (emotes.containsKey(d.id())) {
                    warnings.add(rel + ": " + d.id() + " is already in " + emotes.get(d.id()).path + ", left out");
                    continue;
                }
                if (emotes.size() >= MAX_EMOTES) {
                    warnings.add(rel + ": more than " + MAX_EMOTES + " emotes, " + d.id() + " left out");
                    continue;
                }
                String iconHash = "";
                // <id>.png anywhere, else, for a file with one emote, the one beside it with the file's own name
                File icon = icons.get(d.id());
                if (icon == null && defs.size() == 1) icon = sibling(f, ".png");
                if (icon != null) {
                    try {
                        if (icon.length() > MAX_ICON) {
                            warnings.add(relative(root, icon) + ": icon larger than " + MAX_ICON / 1024 + " KB");
                        } else {
                            byte[] png = Files.readAllBytes(icon.toPath());
                            iconHash = sha1(png);
                            if (!blobs.containsKey(iconHash)) total += png.length;
                            blobs.put(iconHash, png);
                        }
                    } catch (IOException e) {
                        warnings.add(relative(root, icon) + ": " + e.getMessage());
                    }
                }
                File meta = metas.get(d.id());
                if (meta == null && defs.size() == 1) meta = sibling(f, ".emote.json");
                Meta m = meta(meta, warnings, root);
                EmoteDef def = d;
                if (m.carry) {
                    String problem = d.carryProblem();
                    if (problem != null) warnings.add(rel + ": " + d.id() + ": " + problem + "; played as a scene");
                    def = d.withCarry(true);
                }
                if (m.forced) {
                    if (!d.interaction())
                        warnings.add(rel + ": " + d.id() + ": \"forcar\" needs an emote of two roles or more; ignored");
                    def = def.withForced(true);
                }
                emotes.put(d.id(), new Loaded(def, m.name, hash, iconHash, rel));
                used = true;
            }
            if (used && !blobs.containsKey(hash)) {
                blobs.put(hash, bytes);
                total += bytes.length;
            }
        }
        return new EmoteLibrary(emotes, blobs, warnings);
    }

    private static void walk(File dir, int depth, List<File> anims, Map<String, File> icons, Map<String, File> metas,
        List<String> warnings) {
        File[] files = dir.listFiles();
        if (files == null) return;
        Arrays.sort(
            files,
            (a, b) -> a.getName()
                .compareTo(b.getName()));
        for (File f : files) {
            String n = f.getName()
                .toLowerCase(Locale.ROOT);
            if (n.startsWith(".")) continue;
            if (f.isDirectory()) {
                if (depth < MAX_DEPTH) walk(f, depth + 1, anims, icons, metas, warnings);
                continue;
            }
            if (n.endsWith(".animation.json")) {
                anims.add(f);
            } else if (n.endsWith(".emote.json")) {
                putFirst(metas, EmoteDef.sanitize(n.substring(0, n.length() - ".emote.json".length())), f);
            } else if (n.endsWith(".png")) {
                putFirst(icons, EmoteDef.sanitize(n.substring(0, n.length() - ".png".length())), f);
            }
        }
    }

    /** {@code dance.animation.json} → {@code dance<ext>} in the same folder, or null. */
    private static File sibling(File animation, String ext) {
        String n = animation.getName();
        String stem = n.substring(0, n.length() - ".animation.json".length());
        File[] files = animation.getParentFile()
            .listFiles();
        if (files == null) return null;
        for (File g : files) {
            if (g.isFile() && g.getName()
                .equalsIgnoreCase(stem + ext)) return g;
        }
        return null;
    }

    private static void putFirst(Map<String, File> map, String key, File f) {
        if (!map.containsKey(key)) map.put(key, f);
    }

    /** What {@code <id>.emote.json} says. */
    private static final class Meta {

        /** The name the wheel shows, or "" (the client then makes one from the id). */
        String name = "";
        /** {@code "carry": true}: see {@link EmoteDef#carry()}. */
        boolean carry;
        /** {@code "forcar": true} (or {@code "force": true}): see {@link EmoteDef#forced()}. */
        boolean forced;
    }

    /** Reads {@code <id>.emote.json} ({@code {"name": "Colo", "carry": true}}); empty without one. */
    private static Meta meta(File meta, List<String> warnings, File root) {
        Meta m = new Meta();
        if (meta == null) return m;
        try {
            if (meta.length() > 16 * 1024) throw new IOException("too large");
            JsonElement e = new JsonParser()
                .parse(new String(Files.readAllBytes(meta.toPath()), StandardCharsets.UTF_8));
            if (e == null || !e.isJsonObject()) {
                warnings.add(relative(root, meta) + ": not a JSON object");
                return m;
            }
            JsonObject o = e.getAsJsonObject();
            JsonElement n = o.get("name");
            if (n != null && n.isJsonPrimitive()) {
                String s = n.getAsString()
                    .trim();
                m.name = s.length() > 64 ? s.substring(0, 64) : s;
            } else {
                warnings.add(relative(root, meta) + ": no \"name\"");
            }
            m.carry = flag(o.get("carry"));
            m.forced = flag(o.get("forcar")) || flag(o.get("force"));
        } catch (IOException | RuntimeException x) {
            warnings.add(relative(root, meta) + ": " + x.getMessage());
        }
        return m;
    }

    private static boolean flag(JsonElement e) {
        return e != null && e.isJsonPrimitive()
            && e.getAsJsonPrimitive()
                .isBoolean()
            && e.getAsBoolean();
    }

    private static String relative(File root, File f) {
        String r = root.getAbsoluteFile()
            .toURI()
            .relativize(
                f.getAbsoluteFile()
                    .toURI())
            .getPath();
        return r.isEmpty() ? f.getName() : r;
    }

    /** The SHA-1 of the bytes, in lower case hex. */
    public static String sha1(byte[] bytes) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-1")
                .digest(bytes);
            StringBuilder b = new StringBuilder(40);
            for (byte x : d) b.append(String.format("%02x", x & 0xff));
            return b.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
