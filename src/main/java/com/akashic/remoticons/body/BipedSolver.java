package com.akashic.remoticons.body;

/**
 * Plays a {@link Pose} on the vanilla player ({@code ModelBiped}, the "R6"), which has six loose parts and no
 * elbows or knees, as near as it can come to the YSM skeleton the emotes are made on (the "R15"):
 * <ul>
 * <li>a rotation in Blockbench degrees is {@code ModelRenderer.rotateAngleX/Y/Z} in radians as it is: the biped is
 * drawn under {@code scale(-1, -1, 1)} with its x mirrored, which cancels out (3D Futura Engine's {@code ArmPoses}
 * does the same, the other way);</li>
 * <li>the {@code body} bends at the waist and carries the head and the arms, as in YSM: their pivots are moved and
 * their rotations put under the body's;</li>
 * <li>a forearm or a lower leg, which the biped does not have, turns the whole arm or leg by half its own rotation, so
 * the limb points between the upper and the lower part (a bent elbow raises the arm a little); hands and feet are
 * left out.</li>
 * </ul>
 * Parts are in {@code ModelRenderer} space: pixels, y down, from 24 pixels above the feet. No Minecraft classes.
 */
public final class BipedSolver {

    /** The six parts, in this order in the arrays. */
    public static final int HEAD = 0, BODY = 1, RIGHT_ARM = 2, LEFT_ARM = 3, RIGHT_LEG = 4, LEFT_LEG = 5, PARTS = 6;

    private static final Bone[] OWN = { Bone.HEAD, Bone.BODY, Bone.RIGHT_ARM, Bone.LEFT_ARM, Bone.RIGHT_LEG,
        Bone.LEFT_LEG };
    private static final Bone[] FOLDED = { null, null, Bone.RIGHT_FOREARM, Bone.LEFT_FOREARM, Bone.RIGHT_LOWER_LEG,
        Bone.LEFT_LOWER_LEG };
    /** The waist, where YSM's body pivots, in model space. */
    static final float[] WAIST = { 0, 12, 0 };
    private static final float DEG = (float) (Math.PI / 180);

    private BipedSolver() {}

    /**
     * Poses the parts. {@code parts[i]} holds the part's rotation point (x y z) and angles (x y z, radians) as
     * vanilla left them; on return, as the emote wants them, blended by {@code weight} (0: vanilla, 1: the emote).
     * Parts the pose does not drive keep vanilla's rotation, but still follow a bent body.
     */
    public static void solve(Pose pose, float weight, float[][] parts) {
        if (weight <= 0) return;
        float w = Math.min(1, weight);
        float[][] target = new float[PARTS][];
        for (int i = 0; i < PARTS; i++) {
            float[] own = pose.rotation(OWN[i]);
            float[] fold = FOLDED[i] == null ? null : pose.rotation(FOLDED[i]);
            if (own == null && fold == null) continue;
            float[] base = own != null ? radians(own) : new float[] { parts[i][3], parts[i][4], parts[i][5] };
            float[] m = matrix(base);
            if (fold != null) {
                float[] f = radians(fold);
                m = mul(m, matrix(new float[] { f[0] * 0.5f, f[1] * 0.5f, f[2] * 0.5f }));
            }
            target[i] = euler(m);
        }
        float[] body = pose.rotation(Bone.BODY);
        for (int i = 0; i < PARTS; i++) {
            float[] p = parts[i];
            float[] angles = target[i] != null ? target[i] : new float[] { p[3], p[4], p[5] };
            float[] point = { p[0], p[1], p[2] };
            if (body != null && i != RIGHT_LEG && i != LEFT_LEG) {
                float[] rb = matrix(radians(body));
                // the body's own box turns about the waist too
                float[] rel = { point[0] - WAIST[0], point[1] - WAIST[1], point[2] - WAIST[2] };
                float[] moved = apply(rb, rel);
                point = new float[] { WAIST[0] + moved[0], WAIST[1] + moved[1], WAIST[2] + moved[2] };
                angles = i == BODY ? radians(body) : euler(mul(rb, matrix(angles)));
            }
            for (int k = 0; k < 3; k++) {
                p[k] += (point[k] - p[k]) * w;
                p[3 + k] = blendAngle(p[3 + k], angles[k], w);
            }
        }
    }

    static float[] radians(float[] degrees) {
        return new float[] { degrees[0] * DEG, degrees[1] * DEG, degrees[2] * DEG };
    }

    private static float blendAngle(float from, float to, float w) {
        float d = to - from;
        while (d > Math.PI) d -= (float) (2 * Math.PI);
        while (d < -Math.PI) d += (float) (2 * Math.PI);
        return from + d * w;
    }

    /** {@code ModelRenderer}'s rotation: z, then y, then x, as it calls {@code glRotatef}: Rz * Ry * Rx, row major. */
    static float[] matrix(float[] a) {
        double cx = Math.cos(a[0]), sx = Math.sin(a[0]);
        double cy = Math.cos(a[1]), sy = Math.sin(a[1]);
        double cz = Math.cos(a[2]), sz = Math.sin(a[2]);
        return new float[] { (float) (cy * cz), (float) (cz * sx * sy - cx * sz), (float) (cx * cz * sy + sx * sz),
            (float) (cy * sz), (float) (cx * cz + sx * sy * sz), (float) (-cz * sx + cx * sy * sz), (float) -sy,
            (float) (cy * sx), (float) (cx * cy) };
    }

    /** The angles of a rotation matrix made by {@link #matrix}. */
    static float[] euler(float[] m) {
        double sy = -m[6];
        if (sy > 0.99999) {
            return new float[] { 0, (float) (Math.PI / 2), (float) Math.atan2(-m[1], m[4]) };
        }
        if (sy < -0.99999) {
            return new float[] { 0, (float) (-Math.PI / 2), (float) Math.atan2(-m[1], m[4]) };
        }
        return new float[] { (float) Math.atan2(m[7], m[8]), (float) Math.asin(sy), (float) Math.atan2(m[3], m[0]) };
    }

    static float[] mul(float[] a, float[] b) {
        float[] r = new float[9];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            r[i * 3 + j] = a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j];
        }
        return r;
    }

    static float[] apply(float[] m, float[] v) {
        return new float[] { m[0] * v[0] + m[1] * v[1] + m[2] * v[2], m[3] * v[0] + m[4] * v[1] + m[5] * v[2],
            m[6] * v[0] + m[7] * v[1] + m[8] * v[2] };
    }
}
