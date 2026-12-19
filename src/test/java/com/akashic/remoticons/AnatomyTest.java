package com.akashic.remoticons;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileReader;
import java.io.Reader;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.akashic.remoticons.body.Bone;
import com.akashic.remoticons.body.BoneNames;
import com.akashic.remoticons.body.Pose;
import com.akashic.remoticons.body.Retarget;
import com.akashic.remoticons.body.Rig;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class AnatomyTest {

    /** Bone names of futura3d's built-in default model (builtin/default/models/main.json) and what they are. */
    private static final Object[][] YSM_DEFAULT = { { "Root", Bone.ROOT }, { "UpperBody", Bone.BODY },
        { "UpBody", Bone.BODY }, { "Head", Bone.HEAD }, { "AllHead", Bone.HEAD }, { "MHead", Bone.HEAD },
        { "RightArm", Bone.RIGHT_ARM }, { "LeftArm", Bone.LEFT_ARM }, { "RightForeArm", Bone.RIGHT_FOREARM },
        { "LeftForeArm", Bone.LEFT_FOREARM }, { "RightHand", Bone.RIGHT_HAND }, { "LeftHand", Bone.LEFT_HAND },
        { "RightLeg", Bone.RIGHT_LEG }, { "LeftLeg", Bone.LEFT_LEG }, { "RightLowerLeg", Bone.RIGHT_LOWER_LEG },
        { "LeftLowerLeg", Bone.LEFT_LOWER_LEG }, { "RightFoot", Bone.RIGHT_FOOT }, { "LeftFoot", Bone.LEFT_FOOT },
        // the model's own bones, not ours
        { "Hair", null }, { "Skirt", null }, { "RightHandLocator", null }, { "AllBody", null }, { "Arm", null },
        { "Leg", null }, { "DownBody", null } };

    @Test
    void readsTheYsmDefaultModelsBones() {
        for (Object[] row : YSM_DEFAULT) assertEquals(row[1], BoneNames.resolve((String) row[0]), (String) row[0]);
    }

    @Test
    void readsEverySpelling() {
        for (String n : new String[] { "right_arm", "rightArm", "RightArm", "bipedRightArm", "right-arm", "RIGHT_ARM" })
            assertEquals(Bone.RIGHT_ARM, BoneNames.resolve(n), n);
        assertEquals(Bone.BODY, BoneNames.resolve("body"));
        assertEquals(Bone.LEFT_LOWER_LEG, BoneNames.resolve("left_lower_leg"));
        assertNull(BoneNames.resolve(null));
        assertNull(BoneNames.resolve("tail"));
    }

    @Test
    void everyBoneReadsBackFromItsOwnNames() {
        for (Bone b : Bone.values()) {
            assertEquals(b, Bone.byId(b.id()));
            assertEquals(b, BoneNames.resolve(b.id()));
            assertEquals(b, BoneNames.resolve(Rig.YSM.boneName(b)));
            String vanilla = Rig.VANILLA.boneName(b);
            if (vanilla != null) assertEquals(b, BoneNames.resolve(vanilla));
        }
    }

    @Test
    void theHierarchyIsTheYsmOne() {
        assertNull(Bone.ROOT.parent());
        assertEquals(Bone.BODY, Bone.HEAD.parent());
        assertEquals(Bone.BODY, Bone.RIGHT_ARM.parent());
        assertEquals(Bone.ROOT, Bone.RIGHT_LEG.parent(), "the legs do not hang from the chest");
        assertEquals(Bone.RIGHT_ARM, Bone.RIGHT_FOREARM.parent());
        for (Bone b : Bone.values()) {
            if (b.parent() != null) assertTrue(
                b.parent()
                    .ordinal() < b.ordinal(),
                "parents come first: " + b);
            assertEquals(b.detail(), !Rig.VANILLA.has(b), b.id());
            assertTrue(Rig.YSM.has(b));
        }
        assertArrayEquals(new float[] { 0, 12, 0 }, Bone.BODY.pivot(), "the body bends at the waist");
    }

    @Test
    void aPoseGoesToFuturaUnderTheModelsNames() {
        Pose p = new Pose().rotate("right_arm", -150, 0, 10)
            .rotate("head", 20, 0, 0)
            .rotate("RightForeArm", -30, 0, 0)
            .rotate("Tail", 0, 15, 0);
        Retarget.Ysm y = Retarget.toYsm(p);
        assertEquals(Arrays.asList("Head", "RightArm", "RightForeArm", "Tail"), Arrays.asList(y.bones));
        assertArrayEquals(new float[] { 20, 0, 0, -150, 0, 10, -30, 0, 0, 0, 15, 0 }, y.degrees, 0f);
        assertFalse(y.droppedOffset);
        assertTrue(Retarget.toYsm(new Pose().offset(0, -10, 0)).droppedOffset);
    }

    @Test
    void aVanillaPlayerKeepsTheSixParts() {
        Pose p = new Pose().rotate(Bone.BODY, 10, 0, 0)
            .rotate(Bone.RIGHT_FOREARM, -30, 0, 0)
            .rotateExtra("Hair", 5, 0, 0);
        assertEquals(Arrays.asList(Bone.BODY), Retarget.vanillaBones(p));
        float[] r = Retarget.toBipedRadians(new float[] { 90, 90, 90 });
        float q = (float) (Math.PI / 2);
        assertArrayEquals(new float[] { -q, -q, q }, r, 1e-6f);
    }

    @Test
    void refusesWhatIsNotANumber() {
        assertThrows(IllegalArgumentException.class, () -> new Pose().rotate(Bone.HEAD, Float.NaN, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Pose().rotateExtra("", 0, 0, 0));
    }

    @Test
    void theBlockbenchTemplateHasTheseBones() throws Exception {
        JsonObject geo;
        try (Reader r = new FileReader("docs/emote-rig/remoticons_player.geo.json")) {
            geo = new JsonParser().parse(r)
                .getAsJsonObject();
        }
        JsonArray bones = geo.getAsJsonArray("minecraft:geometry")
            .get(0)
            .getAsJsonObject()
            .getAsJsonArray("bones");
        assertEquals(Bone.values().length, bones.size());
        for (JsonElement e : bones) {
            JsonObject o = e.getAsJsonObject();
            Bone b = Bone.byId(
                o.get("name")
                    .getAsString());
            JsonArray pivot = o.getAsJsonArray("pivot");
            for (int i = 0; i < 3; i++) assertEquals(
                b.pivot()[i],
                pivot.get(i)
                    .getAsFloat(),
                1e-6f,
                b.id());
            String parent = o.has("parent") ? o.get("parent")
                .getAsString() : null;
            assertEquals(
                b.parent() == null ? null
                    : b.parent()
                        .id(),
                parent,
                b.id());
        }
    }
}
