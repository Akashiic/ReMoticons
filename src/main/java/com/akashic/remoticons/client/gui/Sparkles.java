package com.akashic.remoticons.client.gui;

import com.akashic.remoticons.anim.Particles;

/** Draws particles as twinkling four-pointed sparkles, in light (additive blending). */
final class Sparkles {

    private Sparkles() {}

    /** Particles are in units of {@code scale} around (cx, cy). */
    static void draw(Particles ps, double cx, double cy, double scale, double time) {
        if (ps.size() == 0) return;
        Draw.additive(true);
        boolean tex = Ui.has(Ui.SPARKLE);
        for (Particles.Particle p : ps.all()) {
            double tw = 0.65 + 0.35 * Math.sin(time * 9 + p.phase);
            double a = p.fade() * tw;
            if (a <= 0.01) continue;
            double x = cx + p.x * scale, y = cy + p.y * scale, r = p.size * scale * (0.8 + 0.2 * tw);
            int col = Draw.fade(p.color, a);
            if (tex) {
                Draw.glColor(col);
                Draw.tinted(Ui.SPARKLE, x - r, y - r, 2 * r, 2 * r);
            } else {
                Draw.sparkle(x, y, r, col);
            }
            Draw.glow(x, y, r * 1.6, Draw.fade(col, 0.15));
        }
        Draw.additive(false);
        org.lwjgl.opengl.GL11.glColor4f(1, 1, 1, 1);
    }
}
