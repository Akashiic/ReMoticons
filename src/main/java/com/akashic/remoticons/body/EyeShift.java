package com.akashic.remoticons.body;

/**
 * Where an emote puts the player's eyes, so the camera can follow the body (sitting, kneeling, bowing): the eyes ride
 * the {@code root} (its position and turn, as {@code EmoteRender} draws them) and the {@code body} bone, which bends at
 * the waist and carries the head (YSM anatomy). The head's own turn is left out: the camera keeps the player's look.
 *
 * <p>
 * Frames as the draw has them: the scene frame is the world turned by {@code 180 - yaw} about Y (the player's forward
 * is -Z there); the root moves by {@code (-x, y, z) / 16} and turns by z, then -y, then -x (GL order); the body bone
 * turns in the model's frame (Y down, X mirrored) as {@code ModelRenderer} does, by z, then y, then x, by the same
 * angle Blockbench shows (see {@link BipedSolver}). Pure.
 */
public final class EyeShift {

    /** The eyes above the feet (blocks), as Minecraft has them for a player. */
    public static final double EYES = 1.62;

    private static final double WAIST = Bone.BODY.pivot()[1] / 16.0;

    private EyeShift() {}

    /**
     * The eyes in the world, relative to the anchor the scene is drawn from.
     *
     * @param yaw     the scene's yaw (degrees): the emote's own facing
     * @param rootPos the root's position (pixels), or null
     * @param rootRot the root's turn (degrees), or null
     * @param bodyRot the body bone's turn (degrees), or null
     * @return x y z (blocks) from the anchor
     */
    public static double[] eyes(float yaw, float[] rootPos, float[] rootRot, float[] bodyRot) {
        // the eyes over the waist, in the model's frame (Y down), bent with the body
        double[] v = { 0, -(EYES - WAIST), 0 };
        if (bodyRot != null) {
            v = rotX(v, bodyRot[0]);
            v = rotY(v, bodyRot[1]);
            v = rotZ(v, bodyRot[2]);
        }
        // to the scene frame (X and Y mirrored), from the waist
        v = new double[] { -v[0], -v[1] + WAIST, v[2] };
        if (rootRot != null) {
            v = rotX(v, -rootRot[0]);
            v = rotY(v, -rootRot[1]);
            v = rotZ(v, rootRot[2]);
        }
        if (rootPos != null) {
            v[0] += -rootPos[0] / 16.0;
            v[1] += rootPos[1] / 16.0;
            v[2] += rootPos[2] / 16.0;
        }
        return rotY(v, 180 - yaw);
    }

    /** GL's turn about X by {@code deg}: y' = y cos - z sin, z' = y sin + z cos. */
    static double[] rotX(double[] v, double deg) {
        double a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a);
        return new double[] { v[0], v[1] * c - v[2] * s, v[1] * s + v[2] * c };
    }

    /** GL's turn about Y: x' = x cos + z sin, z' = -x sin + z cos. */
    static double[] rotY(double[] v, double deg) {
        double a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a);
        return new double[] { v[0] * c + v[2] * s, v[1], -v[0] * s + v[2] * c };
    }

    /** GL's turn about Z: x' = x cos - y sin, y' = x sin + y cos. */
    static double[] rotZ(double[] v, double deg) {
        double a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a);
        return new double[] { v[0] * c - v[1] * s, v[0] * s + v[1] * c, v[2] };
    }
}
