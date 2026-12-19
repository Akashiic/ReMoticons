package com.akashic.remoticons.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityLivingBase;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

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
     * @param hovered    the slot to draw highlighted, {@link WheelGeometry#CENTER} for the centre, or -2 for none
     * @param dropTarget the slot a dragged emote would land in (editor), or -1
     */
    public static void draw(double cx, double cy, double r, WheelLayout layout, int hovered, int dropTarget,
        Center center, float time, EntityLivingBase player, int mouseX, int mouseY) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        GL11.glColor4f(1, 1, 1, 1);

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

        // Highlighted slices.
        for (int i = 0; i < SLOTS; i++) {
            if (i == dropTarget) slice(cx, cy, r, i, Ui.WHEEL_SLICE_DROP, true, time);
            else if (i == hovered) slice(cx, cy, r, i, Ui.WHEEL_SLICE_HOVER, false, time);
        }

        // Moon at the top.
        double m = r * 0.13;
        if (Ui.has(Ui.WHEEL_MOON)) Draw.texture(Ui.WHEEL_MOON, cx - m, cy - r - m, 2 * m, 2 * m);
        else {
            Draw.disc(cx, cy - r, m * 0.8, Ui.NAVY);
            Draw.ring(cx, cy - r, m * 0.8, m * 0.8 + 1, Ui.GOLD);
            Draw.moon(cx - m * 0.1, cy - r, m * 0.5, Ui.GOLD, Ui.NAVY);
        }

        // Icons and names.
        for (int i = 0; i < SLOTS; i++) {
            Emote e = EmoteRegistry.get(layout.get(i));
            if (e == null || i == dropTarget) continue;
            double sx = cx + WheelGeometry.slotX(i, SLOTS, LABEL * r);
            double sy = cy + WheelGeometry.slotY(i, SLOTS, LABEL * r);
            boolean lit = i == hovered;
            double icon = ICON * r;
            EmoteIcons.draw(e, sx - icon / 2, sy - icon * 0.8, icon, lit ? Ui.TEXT_LIGHT : Ui.TEXT);
            double chord = 2 * LABEL * r * Math.sin(Math.toRadians(STEP / 2)) * 0.95;
            Draw.centeredText(
                font,
                I18n.format(e.nameKey()),
                sx,
                sy + icon * 0.3,
                chord,
                lit ? Ui.TEXT_LIGHT : Ui.TEXT,
                false);
        }

        // Centre.
        double c = CENTER * r;
        boolean centerLit = hovered == WheelGeometry.CENTER && center == Center.EDIT_BUTTON;
        if (Ui.has(centerLit ? Ui.WHEEL_CENTER_HOVER : Ui.WHEEL_CENTER)) {
            double s = c * Ui.CENTER_SIZE / Ui.CENTER_DISC_RADIUS;
            Draw.texture(centerLit ? Ui.WHEEL_CENTER_HOVER : Ui.WHEEL_CENTER, cx - s / 2, cy - s / 2, s, s);
        } else {
            if (centerLit) Draw.sector(cx, cy, c, c * 1.25, 0, 360, 0xC0F6D57A, 0x00F6D57A);
            Draw.disc(cx, cy, c, centerLit ? Ui.NAVY_LIGHT : Ui.NAVY, Ui.NAVY);
            Draw.ring(cx, cy, c - 1.5, c, Ui.GOLD);
        }
        if (center == Center.EDIT_BUTTON) {
            double icon = c * 0.95;
            if (Ui.has(Ui.WHEEL_CENTER_ICON))
                Draw.texture(Ui.WHEEL_CENTER_ICON, cx - icon / 2, cy - icon * 0.72, icon, icon);
            else slidersGlyph(cx, cy - c * 0.25, c * 0.42, centerLit);
            Draw.centeredText(
                font,
                I18n.format("remoticons.wheel.edit"),
                cx,
                cy + c * 0.28,
                c * 1.7,
                Ui.TEXT_LIGHT,
                true);
        } else if (player != null) {
            drawPlayer(cx, cy, c, player, mouseX, mouseY);
        }
    }

    private static void slice(double cx, double cy, double r, int i, net.minecraft.util.ResourceLocation tex,
        boolean drop, float time) {
        double a = i * STEP;
        if (Ui.has(tex)) {
            double s = r * Ui.BASE_SIZE / Ui.BASE_RIM_RADIUS;
            GL11.glPushMatrix();
            GL11.glTranslated(cx, cy, 0);
            GL11.glRotated(a, 0, 0, 1);
            Draw.texture(tex, -s / 2, -s / 2, s, s);
            GL11.glPopMatrix();
            return;
        }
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
            // Dashed gold outline and an arrow pointing in.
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
            double sx = cx + WheelGeometry.slotX(i, SLOTS, LABEL * r),
                sy = cy + WheelGeometry.slotY(i, SLOTS, LABEL * r);
            double h = r * 0.08 * (1 + 0.15 * Math.sin(time * 6));
            if (Ui.has(Ui.DROP_ARROW)) Draw.texture(Ui.DROP_ARROW, sx - h, sy - h, 2 * h, 2 * h);
            else {
                Draw.line(sx, sy - h, sx, sy + h * 0.3, Math.max(2, h * 0.45), Ui.GOLD);
                Draw.diamond(sx, sy + h * 0.35, h * 0.7, h * 0.55, Ui.GOLD);
            }
        } else {
            // A few sparkles twinkling in the highlighted slice.
            double[][] spots = { { -0.35, 0.86 }, { 0.38, 0.84 }, { -0.25, 0.5 }, { 0.3, 0.52 } };
            for (int k = 0; k < spots.length; k++) {
                double ang = Math.toRadians(a + spots[k][0] * STEP);
                double rr = (SLICE_INNER + (SLICE_OUTER - SLICE_INNER) * spots[k][1]) * r;
                double tw = 0.6 + 0.4 * Math.sin(time * 4 + k * 1.7);
                Draw.sparkle(cx + Math.sin(ang) * rr, cy - Math.cos(ang) * rr, Math.max(1.5, r * 0.025 * tw), Ui.GOLD);
            }
        }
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
        int scale = (int) Math.max(8, c * 0.98);
        int feetY = (int) (cy + c * 0.9);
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
