package com.akashic.remoticons.anim;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** A small particle system for the UI's sparkles, stardust and bursts. Positions are in any unit the caller picks. */
public final class Particles {

    public static final class Particle {

        public double x, y, vx, vy;
        public double age, life;
        public double size;
        public int color;
        /** Seconds of phase for the twinkle, so neighbours do not blink together. */
        public double phase;
        /** Velocity kept per second (1 = none lost). */
        public double drag = 1;
        public double gravity;
        /** Degrees per second around the origin (stardust orbiting the wheel). */
        public double orbit;

        /** 0 at birth, 1 at death. */
        public double t() {
            return life <= 0 ? 1 : age / life;
        }

        /** Fades in over the first 15% and out over the last 40% of its life. */
        public double fade() {
            double t = t();
            return Math.min(1, t / 0.15) * Math.min(1, (1 - t) / 0.4);
        }
    }

    private final List<Particle> list = new ArrayList<>();
    private final int max;

    public Particles(int max) {
        this.max = max;
    }

    public Particle add(double x, double y, double vx, double vy, double life, double size, int color) {
        if (list.size() >= max) list.remove(0);
        Particle p = new Particle();
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.life = life;
        p.size = size;
        p.color = color;
        list.add(p);
        return p;
    }

    public void update(double dt) {
        for (Iterator<Particle> it = list.iterator(); it.hasNext();) {
            Particle p = it.next();
            p.age += dt;
            if (p.age >= p.life) {
                it.remove();
                continue;
            }
            if (p.orbit != 0) {
                double a = Math.toRadians(p.orbit * dt), c = Math.cos(a), s = Math.sin(a);
                double x = p.x * c - p.y * s, y = p.x * s + p.y * c;
                p.x = x;
                p.y = y;
            }
            double keep = Math.pow(p.drag, dt);
            p.vx *= keep;
            p.vy = p.vy * keep + p.gravity * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
        }
    }

    public List<Particle> all() {
        return list;
    }

    public int size() {
        return list.size();
    }

    public void clear() {
        list.clear();
    }
}
