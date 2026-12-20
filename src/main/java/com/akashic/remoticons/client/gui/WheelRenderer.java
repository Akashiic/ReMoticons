package com.akashic.remoticons.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.akashic.remoticons.anim.Ease;
import com.akashic.remoticons.emote.Emote;
import com.akashic.remoticons.emote.EmoteRegistry;
import com.akashic.remoticons.wheel.WheelGeometry;
import com.akashic.remoticons.wheel.WheelLayout;

/** Draws the wheel: the one the key opens and the one in the editor. Sizes are fractions of the outer radius. */
public final class WheelRenderer {

    /** The slices run from here to {@link #SLICE_OUTER}. */
    public static final double SLICE_INNER = 0.40;
    public static final double SLICE_OUTER = 0.94;
    /** Radius of the centre button; also where the hit test starts choosing slots. */
    public static final double CENTER = 0.38;
    /** Distance from the centre of each slot's icon and name. */
    public static final double LABEL = 0.67;
    public static final double ICON = 0.24;

    public enum Center {
        /** The "Editar roda" button of the wheel opened by the key. */
        EDIT_BUTTON,
        /** The player's model, in the editor. */
        PLAYER
    }

    private WheelRenderer() {}

    private static final int SLOTS = WheelLayout.SLOTS;
    private static final double STEP = 360.0 / SLOTS;

    /**
     * @param dropTarget the slot a dragged emote would land in (editor), or -1
     * @param hidden     a slot whose emote is not drawn (being dragged), or -1
     */
    public static void draw(double cx, double cy, double r, WheelLayout layout, WheelFx fx, int dropTarget, int hidden,
        Center center, EntityLivingBase player, int mouseX, int mouseY) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        double time = fx.time;
        GL11.glColor4f(1, 1, 1, 1);

        // Behind: a breathing halo, and the turning rays behind the centre when it is lit.
        Draw.additive(true);
        double breathe = 0.5 + 0.5 * Math.sin(time * 1.6);
        if (fx.ambient) Draw.glowRing(cx, cy, r * 0.95, r * 1.16, Draw.fade(0xFFE9BE58, 0.07 + 0.05 * breathe));
        Draw.additive(false);

        // Base: rim, slices, separators, ornaments.
        if (Ui.has(Ui.WHEEL_BASE)) {
            double s = r * Ui.BASE_SIZE / Ui.BASE_RIM_RADIUS;
            Draw.texture(Ui.WHEEL_BASE, cx - s / 2, cy - s / 2, s, s);
        } else {
            Draw.disc(cx, cy + 2, r + 2, 0x60000000, 0x00000000);
            Draw.ring(cx, cy, SLICE_OUTER * r, r, Ui.GOLD);
            Draw.ring(cx, cy, r - 1, r, Ui.GOLD_DARK);
            Draw.ring(cx, cy, SLICE_OUTER * r - 1, SLICE_OUTER * r, Ui.GOLD_DARK);
            for (int i = 0; i < SLOTS; i++) {
                double a = i * STEP;
                Draw.sector(
                    cx,
                    cy,
                    SLICE_INNER * r,
                    SLICE_OUTER * r - 1,
                    a - STEP / 2,
                    a + STEP / 2,
                    Ui.CREAM_DARK,
                    Ui.CREAM);
            }
            for (int i = 0; i < SLOTS; i++) {
                double a = Math.toRadians(i * STEP + STEP / 2);
                Draw.line(
                    cx + Math.sin(a) * SLICE_INNER * r,
                    cy - Math.cos(a) * SLICE_INNER * r,
                    cx + Math.sin(a) * SLICE_OUTER * r,
                    cy - Math.cos(a) * SLICE_OUTER * r,
                    1,
                    Ui.GOLD);
            }
            Draw.ring(cx, cy, CENTER * r, SLICE_INNER * r + 1, Ui.GOLD);
            double o = Math.max(3, r * 0.05);
            Draw.sparkle(cx + r, cy, o, Ui.GOLD);
            Draw.sparkle(cx - r, cy, o, Ui.GOLD);
            Draw.sparkle(cx, cy + r, o, Ui.GOLD);
        }

        // A glint of light running round the gold rim every few seconds.
        if (fx.ambient) {
            double cycle = (fx.age() * 0.32 + 0.15) % 1.0;
            if (cycle < 0.55) {
                double a = cycle / 0.55 * 360 - 90;
                Draw.additive(true);
                for (int k = 0; k < 6; k++) {
                    double w = 4 + k * 3;
                    Draw.sector(cx, cy, r * 0.93, r * 1.005, a - w, a + w, Draw.fade(0xFFFFF1C8, 0.22 - k * 0.03));
                }
                Draw.additive(false);
            }
        }

        // The selector: the dark slice sliding to the slot under the mouse.
        if (fx.selectorAlpha > 0.01 && dropTarget < 0) {
            float keep = Draw.alpha;
            Draw.alpha = (float) (keep * Math.min(1, fx.selectorAlpha));
            slice(cx, cy, r, fx.selector.value, Ui.WHEEL_SLICE_HOVER, false, time);
            Draw.alpha = keep;
            // Light pooling at the outer edge of the selected slice.
            Draw.additive(true);
            double a = fx.selector.value;
            Draw.sector(
                cx,
                cy,
                r * 0.6,
                r * 0.93,
                a - STEP / 2 + 1,
                a + STEP / 2 - 1,
                0x00000000,
                Draw.fade(0xFF8FA6FF, 0.18 * fx.selectorAlpha));
            Draw.additive(false);
        }
        if (dropTarget >= 0) slice(cx, cy, r, dropTarget * STEP, Ui.WHEEL_SLICE_DROP, true, time);

        // Moon at the top, with a soft light around it.
        double m = r * 0.13;
        Draw.additive(true);
        Draw.glow(cx, cy - r, m * 2.2, Draw.fade(0xFFFFE08A, 0.22 + 0.12 * breathe));
        Draw.additive(false);
        if (Ui.has(Ui.WHEEL_MOON)) Draw.texture(Ui.WHEEL_MOON, cx - m, cy - r - m, 2 * m, 2 * m);
        else {
            Draw.disc(cx, cy - r, m * 0.8, Ui.NAVY);
            Draw.ring(cx, cy - r, m * 0.8, m * 0.8 + 1, Ui.GOLD);
            Draw.moon(cx - m * 0.1, cy - r, m * 0.5, Ui.GOLD, Ui.NAVY);
        }

        // Icons and names: they pop in when the wheel opens, grow and move out when lit, jump when dropped in.
        for (int i = 0; i < SLOTS; i++) {
            Emote e = EmoteRegistry.get(layout.get(i));
            if (e == null || i == dropTarget || i == hidden) continue;
            double lit = fx.lit[i];
            // The light colour follows the sliding selector, so a name turns light only once the dark slice is under
            // it.
            double under = fx.selectorAlpha * Math.max(
                0,
                1 - Math.abs(com.akashic.remoticons.anim.Ease.angleDelta(fx.selector.value, i * STEP)) / (STEP * 0.6));
            double intro = fx.intro(i);
            if (intro <= 0.001) continue;
            double rad = (LABEL + 0.035 * lit) * r;
            double sx = cx + WheelGeometry.slotX(i, SLOTS, rad);
            double sy = cy + WheelGeometry.slotY(i, SLOTS, rad);
            double scale = intro * (1 + 0.16 * lit) * fx.popScale(i);
            int tint = Draw.lerp(Ui.TEXT, Ui.TEXT_LIGHT, dropTarget >= 0 ? 0 : under);
            // an emote the player no longer has (or not yet): faded, with a lock; using it says it is locked
            boolean locked = !com.akashic.remoticons.client.engine.ClientEngine.INSTANCE.owns(e.id());
            if (locked) tint = Draw.fade(tint, 0.45);
            GL11.glPushMatrix();
            GL11.glTranslated(sx, sy, 0);
            GL11.glScaled(scale, scale, 1);
            if (lit > 0.02) {
                Draw.additive(true);
                Draw.glow(0, -ICON * r * 0.3, ICON * r * 0.95, Draw.fade(0xFFFFE7A3, 0.22 * lit));
                Draw.additive(false);
            }
            double icon = ICON * r;
            float keep = Draw.alpha;
            Draw.alpha = (float) (keep * Math.min(1, intro));
            EmoteIcons.draw(e, -icon / 2, -icon * 0.8, icon, tint);
            double chord = 2 * LABEL * r * Math.sin(Math.toRadians(STEP / 2)) * 0.95 / Math.max(1, scale);
            Draw.centeredHeading(
                font,
                1,
                com.akashic.remoticons.client.Emotes.name(e),
                0,
                icon * 0.3,
                chord,
                tint,
                false);
            if (locked) Ui.lock(icon * 0.25, -icon * 0.95, icon * 0.42);
            Draw.alpha = keep;
            GL11.glPopMatrix();
        }

        // Centre.
        double c = CENTER * r;
        double cl = center == Center.EDIT_BUTTON ? fx.centerLit : 0;
        if (cl > 0.01) {
            Draw.additive(true);
            Draw.rays(
                cx,
                cy,
                c * 0.9,
                c * (1.55 + 0.1 * Math.sin(time * 3)),
                16,
                7,
                time * 14,
                Draw.fade(0xFFFFE08A, 0.16 * cl));
            Draw.rays(cx, cy, c * 0.9, c * 1.3, 16, 4, -time * 9 + 11, Draw.fade(0xFFFFFFFF, 0.06 * cl));
            Draw.additive(false);
        }
        GL11.glPushMatrix();
        GL11.glTranslated(cx, cy, 0);
        double press = 1 + 0.04 * cl + 0.015 * cl * Math.sin(time * 5);
        GL11.glScaled(press, press, 1);
        if (Ui.has(Ui.WHEEL_CENTER)) {
            double s = c * Ui.CENTER_SIZE / Ui.CENTER_DISC_RADIUS;
            Draw.texture(Ui.WHEEL_CENTER, -s / 2, -s / 2, s, s);
            if (cl > 0.01 && Ui.has(Ui.WHEEL_CENTER_HOVER)) {
                float keep = Draw.alpha;
                Draw.alpha = (float) (keep * cl);
                Draw.texture(Ui.WHEEL_CENTER_HOVER, -s / 2, -s / 2, s, s);
                Draw.alpha = keep;
            }
        } else {
            if (cl > 0.01) Draw.sector(0, 0, c, c * 1.25, 0, 360, Draw.fade(0xC0F6D57A, cl), 0x00F6D57A);
            Draw.disc(0, 0, c, Draw.lerp(Ui.NAVY, Ui.NAVY_LIGHT, cl), Ui.NAVY);
            Draw.ring(0, 0, c - 1.5, c, Ui.GOLD);
        }
        if (cl > 0.01) {
            // A bright rim that pulses while the button is under the mouse.
            Draw.additive(true);
            Draw.glowRing(0, 0, c * 0.86, c * 1.12, Draw.fade(0xFFFFE08A, cl * (0.3 + 0.12 * Math.sin(time * 6))));
            Draw.additive(false);
        }
        if (center == Center.EDIT_BUTTON) {
            double icon = c * 0.95;
            double spin = cl * Math.sin(time * 2.2) * 6;
            GL11.glPushMatrix();
            GL11.glTranslated(0, -icon * 0.22, 0);
            GL11.glRotated(spin, 0, 0, 1);
            double iconScale = 1 + 0.1 * Ease.outBack(cl);
            GL11.glScaled(iconScale, iconScale, 1);
            if (Ui.has(Ui.WHEEL_CENTER_ICON)) Draw.texture(Ui.WHEEL_CENTER_ICON, -icon / 2, -icon / 2, icon, icon);
            else slidersGlyph(0, 0, c * 0.42, cl > 0.5);
            GL11.glPopMatrix();
            Draw.centeredText(font, I18n.format("remoticons.wheel.edit"), 0, c * 0.28, c * 1.7, Ui.TEXT_LIGHT, true);
        }
        GL11.glPopMatrix();
        if (center == Center.PLAYER && player != null) drawPlayer(cx, cy, c, player, mouseX, mouseY);

        // Sparkles on top.
        Sparkles.draw(fx.dust, cx, cy, r, time);
        Sparkles.draw(fx.burst, cx, cy, r, time);
    }

    /** A highlighted slice turned to {@code angle} degrees (slot directions are multiples of 45). */
    private static void slice(double cx, double cy, double r, double angle, ResourceLocation tex, boolean drop,
        double time) {
        if (Ui.has(tex)) {
            double s = r * Ui.BASE_SIZE / Ui.BASE_RIM_RADIUS;
            GL11.glPushMatrix();
            GL11.glTranslated(cx, cy, 0);
            GL11.glRotated(angle, 0, 0, 1);
            Draw.texture(tex, -s / 2, -s / 2, s, s);
            if (drop) dropArrow(0, -LABEL * r, r, time);
            GL11.glPopMatrix();
            if (!drop) sliceSparkles(cx, cy, r, angle, time);
            else {
                Draw.additive(true);
                double p = 0.5 + 0.5 * Math.sin(time * 6);
                Draw.sector(
                    cx,
                    cy,
                    r * SLICE_INNER,
                    r * SLICE_OUTER,
                    angle - STEP / 2,
                    angle + STEP / 2,
                    Draw.fade(0xFFE9BE58, 0.05 + 0.1 * p),
                    0x00000000);
                Draw.additive(false);
            }
            return;
        }
        double a = angle;
        Draw.sector(
            cx,
            cy,
            SLICE_INNER * r + 1,
            SLICE_OUTER * r - 1,
            a - STEP / 2 + 0.6,
            a + STEP / 2 - 0.6,
            Ui.NAVY_LIGHT,
            Ui.NAVY);
        if (drop) {
            double r0 = SLICE_INNER * r + 3, r1 = SLICE_OUTER * r - 3;
            for (double s : new double[] { -1, 1 }) {
                double e = Math.toRadians(a + s * (STEP / 2 - 2));
                Draw.dashed(
                    cx + Math.sin(e) * r0,
                    cy - Math.cos(e) * r0,
                    cx + Math.sin(e) * r1,
                    cy - Math.cos(e) * r1,
                    1,
                    3,
                    Ui.GOLD);
            }
            GL11.glPushMatrix();
            GL11.glTranslated(cx, cy, 0);
            GL11.glRotated(a, 0, 0, 1);
            dropArrow(0, -LABEL * r, r, time);
            GL11.glPopMatrix();
        } else {
            sliceSparkles(cx, cy, r, a, time);
        }
    }

    private static void dropArrow(double x, double y, double r, double time) {
        double bob = Math.sin(time * 7) * r * 0.025;
        double h = r * 0.08;
        if (Ui.has(Ui.DROP_ARROW)) {
            Draw.additive(true);
            Draw.glow(x, y + bob, h * 2, Draw.fade(0xFFFFE08A, 0.35));
            Draw.additive(false);
            Draw.texture(Ui.DROP_ARROW, x - h, y - h + bob, 2 * h, 2 * h);
        } else {
            Draw.line(x, y - h + bob, x, y + h * 0.3 + bob, Math.max(2, h * 0.45), Ui.GOLD);
            Draw.diamond(x, y + h * 0.35 + bob, h * 0.7, h * 0.55, Ui.GOLD);
        }
    }

    /** A few sparkles twinkling in the highlighted slice. */
    private static void sliceSparkles(double cx, double cy, double r, double a, double time) {
        double[][] spots = { { -0.35, 0.86 }, { 0.38, 0.84 }, { -0.25, 0.5 }, { 0.3, 0.52 }, { 0.05, 0.95 } };
        Draw.additive(true);
        for (int k = 0; k < spots.length; k++) {
            double ang = Math.toRadians(a + spots[k][0] * STEP);
            double rr = (SLICE_INNER + (SLICE_OUTER - SLICE_INNER) * spots[k][1]) * r;
            double tw = 0.5 + 0.5 * Math.sin(time * 4 + k * 1.7);
            double x = cx + Math.sin(ang) * rr, y = cy - Math.cos(ang) * rr;
            Draw.sparkle(x, y, Math.max(1.5, r * 0.03 * tw), Draw.fade(0xFFFFE7A3, 0.4 + 0.6 * tw));
            Draw.glow(x, y, r * 0.05, Draw.fade(0xFFFFE7A3, 0.25 * tw));
        }
        Draw.additive(false);
    }

    /** The "edit" icon drawn in code: three gold sliders. */
    private static void slidersGlyph(double cx, double cy, double w, boolean lit) {
        int col = lit ? 0xFFFFE08A : Ui.GOLD;
        double[] knobs = { 0.3, -0.25, 0.1 };
        for (int k = 0; k < 3; k++) {
            double y = cy + (k - 1) * w * 0.38;
            Draw.line(cx - w / 2, y, cx + w / 2, y, Math.max(1, w * 0.08), col);
            Draw.disc(cx + knobs[k] * w, y, Math.max(1.5, w * 0.12), col);
        }
    }

    private static void drawPlayer(double cx, double cy, double c, EntityLivingBase player, int mouseX, int mouseY) {
        drawPlayer(cx, (int) (cy + c * 0.9), (int) Math.max(8, c * 0.98), player, mouseX, mouseY);
    }

    /** The player standing with his feet at (cx, feetY), {@code scale} GUI units a block, looking at the mouse. */
    public static void drawPlayer(double cx, int feetY, int scale, EntityLivingBase player, int mouseX, int mouseY) {
        double c = scale / 0.98;
        double cy = feetY - c * 0.9;
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GuiInventory
            .func_147046_a((int) cx, feetY, scale, (float) (cx - mouseX), (float) (cy - c * 0.75 - mouseY), player);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
    }
}
