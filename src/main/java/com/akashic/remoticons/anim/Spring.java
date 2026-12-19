package com.akashic.remoticons.anim;

/**
 * A critically damped spring: follows a target with momentum, without overshooting at {@code damping = 1} (less
 * than 1 wobbles). Used for the wheel's selector and for the emote carried by the mouse.
 */
public final class Spring {

    public double value, velocity;
    private final double stiffness, damping;

    public Spring(double stiffness, double damping) {
        this.stiffness = stiffness;
        this.damping = damping;
    }

    public void snap(double v) {
        value = v;
        velocity = 0;
    }

    public void update(double target, double dt) {
        // Small fixed steps keep the integration stable when a frame is long.
        double w = Math.sqrt(stiffness);
        while (dt > 0) {
            double h = Math.min(dt, 1 / 240.0);
            double a = stiffness * (target - value) - 2 * damping * w * velocity;
            velocity += a * h;
            value += velocity * h;
            dt -= h;
        }
    }
}
