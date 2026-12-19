package com.akashic.remoticons.anim;

/** Seconds for the UI animations. Can be frozen to a given time, to film the screens frame by frame. */
public final class Clock {

    private static volatile double frozen = Double.NaN;

    private Clock() {}

    public static double now() {
        double f = frozen;
        return Double.isNaN(f) ? System.nanoTime() / 1e9 : f;
    }

    /** Freezes the clock at {@code seconds}; {@code Double.NaN} lets it run again. */
    public static void freeze(double seconds) {
        frozen = seconds;
    }
}
