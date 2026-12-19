package com.akashic.remoticons.anim;

/** Easing curves on [0, 1]; inputs outside it are clamped. */
public final class Ease {

    private Ease() {}

    public static double clamp01(double t) {
        return t < 0 ? 0 : t > 1 ? 1 : t;
    }

    /** Progress of an animation that starts {@code delay} seconds after {@code start} and lasts {@code length}. */
    public static double progress(double now, double start, double delay, double length) {
        return clamp01((now - start - delay) / length);
    }

    public static double outCubic(double t) {
        t = clamp01(t);
        double u = 1 - t;
        return 1 - u * u * u;
    }

    public static double inCubic(double t) {
        t = clamp01(t);
        return t * t * t;
    }

    public static double inOutSine(double t) {
        return -(Math.cos(Math.PI * clamp01(t)) - 1) / 2;
    }

    /** Overshoots a little past 1 before settling: the "pop" of things appearing. */
    public static double outBack(double t) {
        t = clamp01(t);
        double c1 = 1.70158, c3 = c1 + 1;
        double u = t - 1;
        return 1 + c3 * u * u * u + c1 * u * u;
    }

    /** A springy settle, for things landing (an emote dropped on the wheel). */
    public static double outElastic(double t) {
        t = clamp01(t);
        if (t == 0 || t == 1) return t;
        return Math.pow(2, -10 * t) * Math.sin((t * 10 - 0.75) * (2 * Math.PI / 3)) + 1;
    }

    public static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /**
     * Moves {@code value} towards {@code target}, frame-rate independent: after {@code 1 / rate} seconds about 63% of
     * the way is covered.
     */
    public static double approach(double value, double target, double rate, double dt) {
        return target + (value - target) * Math.exp(-rate * dt);
    }

    /** The shortest signed difference from angle a to angle b, in degrees, in (-180, 180]. */
    public static double angleDelta(double a, double b) {
        double d = ((b - a) % 360 + 360) % 360;
        return d > 180 ? d - 360 : d;
    }
}
