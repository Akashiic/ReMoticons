package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.akashic.remoticons.body.Bone;
import com.akashic.remoticons.body.Pose;
import com.akashic.remoticons.engine.Animation;
import com.akashic.remoticons.engine.AnimationFile;
import com.akashic.remoticons.engine.EmoteDef;
import com.akashic.remoticons.engine.EmoteFormatException;
import com.akashic.remoticons.engine.EmoteLibrary;
import com.akashic.remoticons.engine.Placement;
import com.akashic.remoticons.engine.Wire;

class EngineTest {

    static final String WAVE = "{\"format_version\":\"1.8.0\",\"animations\":{\"animation.remoticons.wave\":{"
        + "\"animation_length\":1.0,\"bones\":{"
        + "\"right_arm\":{\"rotation\":{\"0.0\":[0,0,0],\"0.5\":[-160,0,20],\"1.0\":[0,0,0]}},"
        + "\"head\":{\"rotation\":[\"10\",0,0]},"
        + "\"root\":{\"position\":{\"0.0\":[0,0,0],\"0.5\":{\"pre\":[0,4,0],\"post\":[0,8,0]},\"1.0\":[0,0,0]}},"
        + "\"right_forearm\":{\"rotation\":{\"0.0\":{\"post\":[0,0,0],\"lerp_mode\":\"step\"},\"1.0\":[-90,0,0]}}"
        + "}}}}";

    static final String CARRY = "{\"format_version\":\"1.8.0\",\"animations\":{"
        + "\"animation.remoticons.carry@carrier\":{\"loop\":true,\"animation_length\":2,"
        + "\"bones\":{\"right_arm\":{\"rotation\":[-60,0,0]}}},"
        + "\"animation.remoticons.carry@carried\":{\"loop\":true,\"animation_length\":2,"
        + "\"bones\":{\"root\":{\"position\":[0,10,-12],\"rotation\":[0,90,0]}}},"
        + "\"animation.remoticons.carry@wait\":{\"loop\":true,\"animation_length\":1,"
        + "\"bones\":{\"left_arm\":{\"rotation\":{\"0\":[0,0,0],\"0.5\":[0,0,-40],\"1\":[0,0,0]}}}},"
        + "\"animation.player.dance\":{\"loop\":\"hold_on_last_frame\",\"bones\":{\"body\":{\"rotation\":{"
        + "\"0\":[0,0,0],\"2\":{\"post\":[0,30,0],\"lerp_mode\":\"catmullrom\"}}},"
        + "\"left_leg\":{\"rotation\":[\"math.sin(query.anim_time*90)*30\",0,0]}}}}}";

    @Test
    void readsKeyframes() throws EmoteFormatException {
        AnimationFile f = AnimationFile.parse(WAVE);
        Animation a = f.animations()
            .get("animation.remoticons.wave");
        assertEquals(1.0f, a.length());
        assertEquals(Animation.Loop.ONCE, a.loop());
        Pose p = a.sample(0.25f);
        assertArrayEquals(new float[] { -80, 0, 10 }, p.rotation(Bone.RIGHT_ARM), 1e-4f, "linear half way");
        assertArrayEquals(new float[] { 10, 0, 0 }, p.rotation(Bone.HEAD), 0f, "a constant, from text");
        assertArrayEquals(new float[] { 0, 2, 0 }, p.offset(), 1e-4f, "root moves the player");
        assertArrayEquals(
            new float[] { 0, 4, 0 },
            a.sample(0.4999f)
                .offset(),
            1e-2f,
            "pre on the way in");
        assertArrayEquals(
            new float[] { 0, 8, 0 },
            a.sample(0.5f)
                .offset(),
            0f,
            "post from the key on");
        assertArrayEquals(
            new float[] { 0, 0, 0 },
            a.sample(0.9f)
                .rotation(Bone.RIGHT_FOREARM),
            0f,
            "step holds");
        assertArrayEquals(
            new float[] { 0, 0, 0 },
            a.sample(5)
                .rotation(Bone.RIGHT_ARM),
            0f);
        assertTrue(a.finished(1.0f));
        assertFalse(a.finished(0.99f));
        assertTrue(
            f.warnings()
                .isEmpty(),
            f.warnings()
                .toString());
    }

    @Test
    void readsRolesLoopsAndWaits() throws EmoteFormatException {
        AnimationFile f = AnimationFile.parse(CARRY);
        List<String> w = new ArrayList<>();
        List<EmoteDef> defs = EmoteDef.fromFile(f, w);
        assertEquals(2, defs.size());
        EmoteDef carry = defs.get(0);
        assertEquals("carry", carry.id());
        assertTrue(carry.interaction());
        assertEquals(Arrays.asList("carrier", "carried"), carry.roles());
        assertNotNull(carry.waiting());
        assertTrue(carry.endless());
        EmoteDef dance = defs.get(1);
        assertEquals("dance", dance.id(), "the id is what follows the last dot");
        assertFalse(dance.interaction());
        assertEquals(
            Animation.Loop.HOLD,
            dance.main()
                .loop());
        assertEquals(2f, dance.length(), "without animation_length, the last key");
        float[] v = dance.main()
            .sample(1)
            .rotation(Bone.BODY);
        assertTrue(v[1] > 0 && v[1] < 30, "catmull-rom between the keys: " + v[1]);
        assertEquals(
            1,
            f.warnings()
                .size(),
            "the expression is read as 0 and reported");
        Animation carried = carry.animation("carried");
        assertArrayEquals(new float[] { 0, 90, 0 }, carried.rootRotation(0), 0f);
        assertArrayEquals(new float[] { 0, 10, -12 }, carried.rootOffset(0), 0f);
    }

    @Test
    void refusesBrokenFiles() {
        assertThrows(EmoteFormatException.class, () -> AnimationFile.parse("not json {"));
        assertThrows(EmoteFormatException.class, () -> AnimationFile.parse("{\"animations\":{}}"));
        assertThrows(
            EmoteFormatException.class,
            () -> AnimationFile.parse("{\"animations\":{\"a\":{\"bones\":{\"head\":{\"rotation\":[1,2]}}}}}"));
        assertThrows(
            EmoteFormatException.class,
            () -> AnimationFile
                .parse("{\"animations\":{\"a\":{\"bones\":{\"head\":{\"rotation\":{\"x\":[1,2,3]}}}}}}"));
        assertEquals("high_five", EmoteDef.sanitize("High Five"));
        assertEquals("a_b", EmoteDef.sanitize("a/b"));
    }

    @Test
    void readsTheServerFolder(@TempDir Path dir) throws IOException {
        File root = dir.resolve("remoticons/emotes_server")
            .toFile();
        EmoteLibrary empty = EmoteLibrary.scan(root);
        assertTrue(root.isDirectory(), "created when missing");
        assertTrue(
            empty.emotes()
                .isEmpty());
        write(root, "danca/wave.animation.json", WAVE);
        write(root, "duplas/carinho/carry.animation.json", CARRY);
        write(root, "zz/again.animation.json", WAVE.replace("0.5", "0.6")); // the same id again: left out
        write(root, "quebrado.animation.json", "{");
        write(root, "icones/wave.png", "not really a png");
        write(root, "nomes/carry.emote.json", "{\"name\": \"Carregar no colo\"}");
        write(root, ".escondido/x.animation.json", WAVE.replace("wave", "hidden"));
        EmoteLibrary l = EmoteLibrary.scan(root);
        assertEquals(
            Arrays.asList("wave", "carry", "dance"),
            new ArrayList<>(
                l.emotes()
                    .keySet()));
        assertEquals("Carregar no colo", l.get("carry").name);
        assertEquals("", l.get("wave").name);
        assertEquals("danca/wave.animation.json", l.get("wave").path);
        assertNotNull(l.blob(l.get("wave").iconHash));
        assertEquals("", l.get("carry").iconHash);
        assertEquals(l.get("carry").fileHash, l.get("dance").fileHash, "one file, two emotes");
        assertNotNull(l.blob(l.get("carry").fileHash));
        assertTrue(
            l.warnings()
                .stream()
                .anyMatch(s -> s.startsWith("quebrado")));
        assertTrue(
            l.warnings()
                .stream()
                .anyMatch(s -> s.contains("already in danca/wave.animation.json")));
        Wire.Entry carry = l.catalog()
            .get(1);
        assertEquals(2, carry.roles);
        assertFalse(carry.carry);
    }

    @Test
    void carryIsSaidInTheEmoteJson(@TempDir Path dir) throws IOException {
        File root = dir.toFile();
        write(root, "duplas/colo.animation.json", CARRY);
        write(root, "duplas/carry.emote.json", "{\"name\": \"Colo\", \"carry\": true}");
        write(root, "solo/wave.animation.json", WAVE);
        write(root, "solo/wave.emote.json", "{\"name\": \"Acenar\", \"carry\": true}");
        EmoteLibrary l = EmoteLibrary.scan(root);
        assertTrue(l.get("carry").def.carry());
        assertEquals("carrier", l.get("carry").def.carrier());
        assertEquals("Colo", l.get("carry").name);
        assertFalse(l.get("wave").def.carry(), "one role cannot carry");
        assertTrue(
            l.warnings()
                .stream()
                .anyMatch(s -> s.contains("wave: \"carry\" needs exactly two roles")),
            l.warnings()
                .toString());
        Wire.Entry e = l.catalog()
            .get(0);
        assertTrue(e.carry);
        Wire.Catalog c = (Wire.Catalog) Wire
            .decodeFromServer(Wire.encode(new Wire.Catalog(new byte[] { 5 }, l.catalog())));
        assertTrue(c.entries.get(0).carry);
        assertFalse(c.entries.get(1).carry);
    }

    @Test
    void forcarIsSaidInTheEmoteJson(@TempDir Path dir) throws IOException {
        File root = dir.toFile();
        write(root, "duplas/colo.animation.json", CARRY);
        write(root, "duplas/carry.emote.json", "{\"name\": \"Contato\", \"forcar\": true}");
        write(root, "duplas/dance.emote.json", "{\"name\": \"Dança\", \"forcar\": true}");
        EmoteLibrary l = EmoteLibrary.scan(root);
        assertTrue(l.get("carry").def.forced());
        assertFalse(l.get("carry").def.carry());
        assertFalse(l.get("dance").def.forced(), "one role cannot be forced");
        assertTrue(
            l.warnings()
                .stream()
                .anyMatch(s -> s.contains("dance: \"forcar\" needs")),
            l.warnings()
                .toString());
        Wire.Catalog c = (Wire.Catalog) Wire
            .decodeFromServer(Wire.encode(new Wire.Catalog(new byte[] { 5 }, l.catalog())));
        assertTrue(c.entries.get(0).forced);
        assertFalse(c.entries.get(0).carry);
        assertFalse(c.entries.get(1).forced);
    }

    @Test
    void namesAndIconsBesideTheFileCount(@TempDir Path dir) throws IOException {
        File root = dir.toFile();
        // the file is named in Portuguese, the emote inside is "wave": the name and icon beside it still apply
        write(root, "solo/acenar.animation.json", WAVE);
        write(root, "solo/acenar.emote.json", "{\"name\": \"Acenar\"}");
        write(root, "solo/acenar.png", "png");
        // a file with two emotes: a file-named meta would be ambiguous, so it is not used
        write(root, "duplas/varios.animation.json", CARRY);
        write(root, "duplas/varios.emote.json", "{\"name\": \"Vários\"}");
        EmoteLibrary l = EmoteLibrary.scan(root);
        assertEquals("Acenar", l.get("wave").name);
        assertNotNull(l.blob(l.get("wave").iconHash));
        assertEquals("", l.get("carry").name);
        assertEquals("", l.get("dance").name);
    }

    @Test
    void theProtocolRoundTrips() throws IOException {
        Wire.Catalog c = (Wire.Catalog) Wire.decodeFromServer(
            Wire.encode(
                new Wire.Catalog(
                    new byte[] { 1, 2, 3 },
                    Arrays.asList(new Wire.Entry("wave", "Acenar", sha('a'), "", 1)))));
        assertEquals("Acenar", c.entries.get(0).name);
        assertArrayEquals(new byte[] { 1, 2, 3 }, c.serverKey);
        Wire.Hello h = (Wire.Hello) Wire
            .decodeFromClient(Wire.encode(new Wire.Hello(Wire.PROTOCOL, new byte[] { 4, 5 })));
        assertEquals(Wire.PROTOCOL, h.protocol);
        assertArrayEquals(new byte[] { 4, 5 }, h.clientKey);
        // a client of protocol 2 sent the number alone: still read, so the server can tell why it gets nothing
        Wire.Hello old = (Wire.Hello) Wire.decodeFromClient(new byte[] { Wire.HELLO, 0, 0, 0, 2 });
        assertEquals(2, old.protocol);
        assertEquals(0, old.clientKey.length);
        Wire.Play p = (Wire.Play) Wire
            .decodeFromServer(Wire.encode(new Wire.Play(7, "carry", "carried", 40, 1.5, 64, -3.25, 90, true)));
        assertEquals(7, p.entity);
        assertEquals("carried", p.role);
        assertEquals(-3.25, p.z);
        assertTrue(p.waiting);
        Wire.Blob b = (Wire.Blob) Wire
            .decodeFromServer(Wire.encode(new Wire.Blob(sha('b'), 10, 4, new byte[] { 1, 2 })));
        assertArrayEquals(new byte[] { 1, 2 }, b.data);
        assertEquals(9, ((Wire.Join) Wire.decodeFromClient(Wire.encode(new Wire.Join(9)))).entity);
        assertEquals(
            Arrays.asList("x"),
            ((Wire.Want) Wire.decodeFromClient(Wire.encode(new Wire.Want(Arrays.asList("x"))))).hashes);
        assertThrows(IOException.class, () -> Wire.decodeFromServer(new byte[] { 99 }));
    }

    @Test
    void placesTheSceneWhereTheAnchorLooks() {
        // yaw 0 looks to +z; Bedrock's front is -z and its right is -x
        assertArrayEquals(new double[] { 0, 0, 1 }, Placement.worldOffset(new float[] { 0, 0, -16 }, 0), 1e-9);
        assertArrayEquals(new double[] { -1, 0, 0 }, Placement.worldOffset(new float[] { -16, 0, 0 }, 0), 1e-9);
        // yaw 90 looks to -x
        assertArrayEquals(new double[] { -1, 0, 0 }, Placement.worldOffset(new float[] { 0, 0, -16 }, 90), 1e-9);
        assertArrayEquals(new double[] { 0, 0.5, 0 }, Placement.worldOffset(new float[] { 0, 8, 0 }, 37), 1e-9);
        assertEquals(-90f, Placement.roleYaw(180, 90));
        assertEquals(10f, Placement.wrap(370));
        // ahead: yaw 0 is +z, yaw 90 is -x
        assertArrayEquals(new double[] { 1, 3 }, Placement.ahead(1, 2, 0, 1), 1e-9);
        assertArrayEquals(new double[] { 0, 2 }, Placement.ahead(1, 2, 90, 1), 1e-9);
    }

    private static String sha(char c) {
        char[] s = new char[40];
        Arrays.fill(s, c);
        return new String(s);
    }

    private static void write(File root, String path, String text) throws IOException {
        File f = new File(root, path);
        f.getParentFile()
            .mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }
}
