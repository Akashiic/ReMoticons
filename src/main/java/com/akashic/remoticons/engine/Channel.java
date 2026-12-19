package com.akashic.remoticons.engine;

import java.util.Arrays;

/**
 * One channel of one bone in an emote (its rotation, or the root's position): keyframes in seconds, each with the
 * value it is entered with ({@code pre}) and left with ({@code post}, a jump when they differ), eased linearly, by
 * Catmull-Rom or not at all ({@code step}) towards the next. Immutable.
 */
public final class Channel {

    public enum Lerp {
        LINEAR,
        CATMULLROM,
        STEP
    }

    private final float[] times;
    private final float[][] pre;
    private final float[][] post;
    private final Lerp[] lerps;

    /** Keyframes sorted by time; {@code pre} and {@code post} hold three numbers each. */
    Channel(float[] times, float[][] pre, float[][] post, Lerp[] lerps) {
        if (times.length == 0 || pre.length != times.length
            || post.length != times.length
            || lerps.length != times.length) throw new IllegalArgumentException("bad keyframes");
        for (int i = 1; i < times.length; i++) {
            if (!(times[i] > times[i - 1])) throw new IllegalArgumentException("keyframes out of order");
        }
        this.times = times.clone();
        this.pre = pre.clone();
        this.post = post.clone();
        this.lerps = lerps.clone();
    }

    /** A channel that holds one value. */
    static Channel constant(float[] v) {
        return new Channel(new float[] { 0 }, new float[][] { v }, new float[][] { v }, new Lerp[] { Lerp.LINEAR });
    }

    /** The time of the last keyframe. */
    public float end() {
        return times[times.length - 1];
    }

    public int size() {
        return times.length;
    }

    /** The value at {@code t} seconds, into {@code out} (three numbers). */
    public void sample(float t, float[] out) {
        int n = times.length;
        if (n == 1) {
            copy(post[0], out);
            return;
        }
        if (t <= times[0]) {
            copy(t < times[0] ? pre[0] : post[0], out);
            return;
        }
        if (t >= times[n - 1]) {
            copy(post[n - 1], out);
            return;
        }
        int i = Arrays.binarySearch(times, t);
        if (i >= 0) {
            copy(post[i], out);
            return;
        }
        int a = -i - 2; // the keyframe before t
        int b = a + 1;
        float u = (t - times[a]) / (times[b] - times[a]);
        float[] from = post[a], to = pre[b];
        Lerp lerp = lerps[a];
        if (lerp == Lerp.STEP) {
            copy(from, out);
            return;
        }
        if (lerp == Lerp.CATMULLROM || lerps[b] == Lerp.CATMULLROM) {
            float[] before = a > 0 ? post[a - 1] : from;
            float[] after = b + 1 < n ? pre[b + 1] : to;
            for (int k = 0; k < 3; k++) out[k] = catmullRom(before[k], from[k], to[k], after[k], u);
            return;
        }
        for (int k = 0; k < 3; k++) out[k] = from[k] + (to[k] - from[k]) * u;
    }

    static float catmullRom(float p0, float p1, float p2, float p3, float t) {
        float t2 = t * t, t3 = t2 * t;
        return 0.5f
            * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3);
    }

    private static void copy(float[] from, float[] to) {
        to[0] = from[0];
        to[1] = from[1];
        to[2] = from[2];
    }
}
