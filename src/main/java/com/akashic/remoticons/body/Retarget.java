package com.akashic.remoticons.body;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Turns a {@link Pose} into what each skeleton takes.
 *
 * <p>
 * For a YSM model, {@link #toYsm} gives the arrays of 3D Futura Engine's {@code FuturaModels.setBonePose} (API 6):
 * bone names and degrees as Blockbench shows them, the same convention as the emote files, so the numbers pass
 * through as they are. {@code root} is left out: the whole player is moved and turned around his draw (the engine's
 * {@code EmoteRender}), for a model and for the vanilla player alike; {@link Ysm#droppedOffset} says the pose has a
 * root position that this call alone would not show.
 *
 * <p>
 * For the vanilla player, {@link #toBipedRadians} turns a rotation into {@code ModelRenderer}'s
 * {@code rotateAngleX/Y/Z}: the same numbers in radians (the biped is drawn under {@code scale(-1, -1, 1)} with its x
 * mirrored, and the two cancel out; 3D Futura Engine's {@code ArmPoses} turns biped angles into its own the same
 * way). {@link BipedSolver} does the rest of the vanilla player.
 */
public final class Retarget {

    /** What {@code setBonePose} accepts at most. */
    public static final int MAX_YSM_BONES = 48;

    private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);

    private Retarget() {}

    /** The pose for {@code FuturaModels.setBonePose}. */
    public static final class Ysm {

        public final String[] bones;
        public final float[] degrees;
        /** Whether the pose moved the whole player, which this call cannot show. */
        public final boolean droppedOffset;

        Ysm(String[] bones, float[] degrees, boolean droppedOffset) {
            this.bones = bones;
            this.degrees = degrees;
            this.droppedOffset = droppedOffset;
        }
    }

    public static Ysm toYsm(Pose pose) {
        List<String> names = new ArrayList<>();
        List<float[]> values = new ArrayList<>();
        for (Map.Entry<Bone, float[]> e : pose.rotations()
            .entrySet()) {
            if (e.getKey() == Bone.ROOT) continue;
            names.add(Rig.YSM.boneName(e.getKey()));
            values.add(e.getValue());
        }
        for (Map.Entry<String, float[]> e : pose.extras()
            .entrySet()) {
            if (names.size() >= MAX_YSM_BONES) break;
            if (names.contains(e.getKey())) continue;
            names.add(e.getKey());
            values.add(e.getValue());
        }
        float[] degrees = new float[names.size() * 3];
        for (int i = 0; i < values.size(); i++) System.arraycopy(values.get(i), 0, degrees, i * 3, 3);
        return new Ysm(names.toArray(new String[0]), degrees, pose.moved());
    }

    /** A rotation in Blockbench degrees as {@code ModelRenderer.rotateAngleX/Y/Z}. */
    public static float[] toBipedRadians(float[] degrees) {
        return new float[] { degrees[0] * DEG_TO_RAD, degrees[1] * DEG_TO_RAD, degrees[2] * DEG_TO_RAD };
    }

    /**
     * The bones of the pose a vanilla player can show; the detail bones and the model's own bones are left out (the
     * arm or leg carries the whole limb).
     */
    public static List<Bone> vanillaBones(Pose pose) {
        List<Bone> out = new ArrayList<>();
        for (Bone b : pose.rotations()
            .keySet()) if (Rig.VANILLA.has(b)) out.add(b);
        return out;
    }
}
