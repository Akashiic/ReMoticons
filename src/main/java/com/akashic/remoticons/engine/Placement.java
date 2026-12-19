package com.akashic.remoticons.engine;

/**
 * Where an emote's scene is in the world. An emote is drawn around an anchor: a point on the ground and a yaw (the
 * player's own feet and facing for a solo emote, where the first player stood for an interaction). Each role's
 * {@code root} in the animation is its place in that scene, as Blockbench shows it (pixels, Bedrock's axes), with
 * the scene facing the anchor's yaw.
 *
 * <p>
 * The axes: Minecraft draws a living entity under {@code translate(x, y, z)}, {@code rotate(180 - yaw, 0, 1, 0)},
 * then {@code scale(-1, -1, 1)}; under the rotation (the entity's frame) a Bedrock point {@code (x, y, z)} in pixels is
 * {@code (-x, y, z) / 16}, and a Bedrock rotation {@code (x, y, z)} is {@code rotate(z, Z)}, {@code rotate(-y, Y)},
 * {@code rotate(-x, X)}. No Minecraft classes.
 */
public final class Placement {

    private Placement() {}

    /**
     * The world offset (blocks, x y z) of a point of the scene given in Bedrock pixels, for a scene facing
     * {@code yaw} (Minecraft's: 0 faces +z, 90 faces -x).
     */
    public static double[] worldOffset(float[] bedrockPixels, float yaw) {
        double ex = -bedrockPixels[0] / 16.0, ey = bedrockPixels[1] / 16.0, ez = bedrockPixels[2] / 16.0;
        double a = Math.toRadians(180 - yaw);
        double c = Math.cos(a), s = Math.sin(a);
        // glRotatef(a, 0, 1, 0): x' = x cos + z sin, z' = -x sin + z cos
        return new double[] { ex * c + ez * s, ey, -ex * s + ez * c };
    }

    /**
     * The yaw a role faces when its root is turned {@code rootYawDegrees} (Bedrock y) in a scene facing {@code yaw}.
     */
    public static float roleYaw(float yaw, float rootYawDegrees) {
        return wrap(yaw + rootYawDegrees);
    }

    /**
     * The point {@code blocks} ahead of {@code (x, z)} for something facing {@code yaw} (Minecraft's: 0 faces +z, 90
     * faces -x), as {@code {x, z}}.
     */
    public static double[] ahead(double x, double z, float yaw, double blocks) {
        double r = Math.toRadians(yaw);
        return new double[] { x - Math.sin(r) * blocks, z + Math.cos(r) * blocks };
    }

    /** An angle in degrees between -180 and 180. */
    public static float wrap(float degrees) {
        float d = degrees % 360;
        if (d >= 180) d -= 360;
        if (d < -180) d += 360;
        return d;
    }
}
