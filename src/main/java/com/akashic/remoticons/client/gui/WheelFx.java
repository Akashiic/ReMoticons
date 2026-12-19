package com.akashic.remoticons.client.gui;

import java.util.Random;

import com.akashic.remoticons.anim.Ease;
import com.akashic.remoticons.anim.Particles;
import com.akashic.remoticons.anim.Spring;
import com.akashic.remoticons.wheel.WheelGeometry;
import com.akashic.remoticons.wheel.WheelLayout;

/**
 * The moving state of one wheel on screen: how lit each slot is, where the sliding selector is, the slots that just
 * popped, and the wheel's sparkles. Positions of particles are in units of the wheel's radius from its centre.
 */
public final class WheelFx {

    public static final int GOLD_LIGHT = 0xFFFFE7A3;
    public static final int WHITE_GOLD = 0xFFFFF6DC;

    private static final int SLOTS = WheelLayout.SLOTS;
    private static final double STEP = 360.0 / SLOTS;

    final double openedAt;
    final double[] lit = new double[SLOTS];
    final double[] popAt = new double[SLOTS];
    final Spring selector = new Spring(520, 0.85);
    double selectorAlpha;
    double centerLit;
    int highlighted = -1;
    final Particles dust = new Particles(80);
    final Particles burst = new Particles(160);
    private final Random random = new Random();
    private double dustDebt;
    double time;
    /** Ambient stardust and rim glint; off for the small wheel of the editor if wanted. */
    boolean ambient = true;

    public WheelFx(double now) {
        openedAt = now;
        time = now;
        for (int i = 0; i < SLOTS; i++) popAt[i] = -100;
    }

    /** Seconds since the wheel appeared. */
    double age() {
        return time - openedAt;
    }

    /**
     * @param hovered the slot (or centre) under the cursor
     * @param target  the slot to light: the hovered slot with an emote, or a drop target; -1 for none
     */
    public void update(double now, double dt, int hovered, int target) {
        time = now;
        for (int i = 0; i < SLOTS; i++) lit[i] = Ease.approach(lit[i], i == target ? 1 : 0, 16, dt);
        centerLit = Ease.approach(centerLit, hovered == WheelGeometry.CENTER ? 1 : 0, 12, dt);
        if (target >= 0) {
            double goal = target * STEP;
            if (selectorAlpha < 0.05 || highlighted < 0 && selectorAlpha < 0.3) selector.snap(goal);
            else selector.snap(selector.value); // keep momentum
            // Unwrap so the selector slides the short way round.
            double unwrapped = selector.value + Ease.angleDelta(selector.value, goal);
            selector.update(unwrapped, dt);
            if (target != highlighted) sparkTrail(target);
        }
        highlighted = target;
        selectorAlpha = Ease.approach(selectorAlpha, target >= 0 ? 1 : 0, target >= 0 ? 22 : 10, dt);

        if (ambient) {
            // Stardust drifting round the rim.
            dustDebt += dt * 14;
            while (dustDebt >= 1) {
                dustDebt -= 1;
                double a = random.nextDouble() * Math.PI * 2, r = 0.96 + random.nextDouble() * 0.22;
                Particles.Particle p = dust.add(
                    Math.sin(a) * r,
                    -Math.cos(a) * r,
                    0,
                    -0.02 - random.nextDouble() * 0.03,
                    1.6 + random.nextDouble() * 1.6,
                    0.01 + random.nextDouble() * 0.015,
                    random.nextInt(3) == 0 ? WHITE_GOLD : GOLD_LIGHT);
                p.orbit = 6 + random.nextDouble() * 8;
                p.phase = random.nextDouble() * 10;
            }
        }
        dust.update(dt);
        burst.update(dt);
    }

    /** A few sparks thrown off where the selector lands. */
    private void sparkTrail(int slot) {
        double a = Math.toRadians(slot * STEP);
        for (int k = 0; k < 5; k++) {
            double r = 0.55 + random.nextDouble() * 0.35;
            double side = (random.nextDouble() - 0.5) * Math.toRadians(STEP * 0.8);
            Particles.Particle p = burst.add(
                Math.sin(a + side) * r,
                -Math.cos(a + side) * r,
                Math.sin(a) * 0.25,
                -Math.cos(a) * 0.25,
                0.35 + random.nextDouble() * 0.25,
                0.02 + random.nextDouble() * 0.015,
                GOLD_LIGHT);
            p.drag = 0.05;
            p.phase = random.nextDouble() * 10;
        }
    }

    /** The slot jumps (an emote dropped or swapped in), with a ring of sparks. */
    public void pop(int slot) {
        if (slot < 0) return;
        popAt[slot] = time;
        double cx = WheelGeometry.slotX(slot, SLOTS, WheelRenderer.LABEL),
            cy = WheelGeometry.slotY(slot, SLOTS, WheelRenderer.LABEL);
        burst(cx, cy, 22, 0.9, GOLD_LIGHT);
    }

    /** Sparks flying out of a point (wheel radius units). */
    public void burst(double x, double y, int count, double speed, int color) {
        for (int k = 0; k < count; k++) {
            double a = random.nextDouble() * Math.PI * 2, v = speed * (0.35 + random.nextDouble() * 0.65);
            double j = random.nextDouble() * 0.06, ja = random.nextDouble() * Math.PI * 2;
            Particles.Particle p = burst.add(
                x + Math.cos(ja) * j,
                y + Math.sin(ja) * j,
                Math.cos(a) * v,
                Math.sin(a) * v,
                0.45 + random.nextDouble() * 0.4,
                0.012 + random.nextDouble() * 0.018,
                random.nextInt(4) == 0 ? WHITE_GOLD : color);
            p.drag = 0.02;
            p.gravity = 0.4;
            p.phase = random.nextDouble() * 10;
        }
    }

    /** Grey dust where an emote was taken off the wheel. */
    public void poof(int slot) {
        if (slot < 0) return;
        double cx = WheelGeometry.slotX(slot, SLOTS, WheelRenderer.LABEL),
            cy = WheelGeometry.slotY(slot, SLOTS, WheelRenderer.LABEL);
        for (int k = 0; k < 14; k++) {
            double a = random.nextDouble() * Math.PI * 2, v = 0.25 * random.nextDouble();
            Particles.Particle p = burst.add(cx, cy, Math.cos(a) * v, Math.sin(a) * v - 0.15, 0.5, 0.025, 0xFFB8B2A6);
            p.drag = 0.1;
            p.phase = random.nextDouble() * 10;
        }
    }

    /** Extra scale of a slot's icon after a pop: a springy jump that settles. */
    double popScale(int slot) {
        double t = time - popAt[slot];
        if (t < 0 || t > 0.8) return 1;
        return 1 + 0.45 * Math.exp(-t * 7) * Math.cos(t * 22);
    }

    /** How far each slot's icon has popped in when the wheel opens (staggered round the wheel). */
    double intro(int slot) {
        return Ease.outBack(Ease.progress(time, openedAt, 0.06 + slot * 0.022, 0.26));
    }
}
