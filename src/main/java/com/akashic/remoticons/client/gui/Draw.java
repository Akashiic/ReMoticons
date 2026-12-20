package com.akashic.remoticons.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

/**
 * Drawing helpers for the wheel and the editor. Angles are in degrees clockwise from straight up, as in
 * {@link com.akashic.remoticons.wheel.WheelGeometry}. Colours are ARGB.
 */
public final class Draw {

    private Draw() {}

    private static final int ARC_STEPS_PER_TURN = 96;

    /** Multiplies the alpha of everything drawn: screens fading in and out set it. */
    public static float alpha = 1;
    private static boolean additive;

    /** Additive blending, for light: glows, rays, sparkles. Remember to turn it off. */
    public static void additive(boolean on) {
        additive = on;
    }

    private static void blend() {
        GL11.glEnable(GL11.GL_BLEND);
        if (additive) GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        else GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void beginFlat() {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        blend();
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glShadeModel(GL11.GL_SMOOTH);
    }

    private static void endFlat() {
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static void color(Tessellator t, int argb) {
        t.setColorRGBA((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (int) (((argb >>> 24) & 255) * alpha));
    }

    /** The colour with its alpha multiplied by f. */
    public static int fade(int argb, double f) {
        int a = (int) Math.round(((argb >>> 24) & 255) * Math.max(0, Math.min(1, f)));
        return a << 24 | (argb & 0xFFFFFF);
    }

    /** Sets the GL colour (for tinted textures), with {@link #alpha} applied. */
    public static void glColor(int argb) {
        GL11.glColor4f(
            ((argb >> 16) & 255) / 255f,
            ((argb >> 8) & 255) / 255f,
            (argb & 255) / 255f,
            ((argb >>> 24) & 255) / 255f * alpha);
    }

    private static double px(double cx, double r, double deg) {
        return cx + Math.sin(Math.toRadians(deg)) * r;
    }

    private static double py(double cy, double r, double deg) {
        return cy - Math.cos(Math.toRadians(deg)) * r;
    }

    /** A band between radii r0 and r1, from angle a0 to a1 (clockwise), colour fading from inner to outer. */
    public static void sector(double cx, double cy, double r0, double r1, double a0, double a1, int inner, int outer) {
        int steps = Math.max(2, (int) Math.ceil(Math.abs(a1 - a0) / 360.0 * ARC_STEPS_PER_TURN));
        beginFlat();
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= steps; i++) {
            double a = a0 + (a1 - a0) * i / steps;
            color(t, outer);
            t.addVertex(px(cx, r1, a), py(cy, r1, a), 0);
            color(t, inner);
            t.addVertex(px(cx, r0, a), py(cy, r0, a), 0);
        }
        t.draw();
        endFlat();
    }

    public static void sector(double cx, double cy, double r0, double r1, double a0, double a1, int argb) {
        sector(cx, cy, r0, r1, a0, a1, argb, argb);
    }

    public static void ring(double cx, double cy, double r0, double r1, int argb) {
        sector(cx, cy, r0, r1, 0, 360, argb, argb);
    }

    /** A filled disc, colour fading from the centre to the rim. */
    public static void disc(double cx, double cy, double r, int center, int rim) {
        beginFlat();
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_FAN);
        color(t, center);
        t.addVertex(cx, cy, 0);
        color(t, rim);
        for (int i = 0; i <= ARC_STEPS_PER_TURN; i++) {
            double a = 360.0 * i / ARC_STEPS_PER_TURN;
            t.addVertex(px(cx, r, a), py(cy, r, a), 0);
        }
        t.draw();
        endFlat();
    }

    public static void disc(double cx, double cy, double r, int argb) {
        disc(cx, cy, r, argb, argb);
    }

    /** A straight line of the given width from (x0, y0) to (x1, y1). */
    public static void line(double x0, double y0, double x1, double y1, double width, int argb) {
        double dx = x1 - x0, dy = y1 - y0, len = Math.sqrt(dx * dx + dy * dy);
        if (len == 0) return;
        double nx = -dy / len * width / 2, ny = dx / len * width / 2;
        beginFlat();
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        color(t, argb);
        t.addVertex(x0 + nx, y0 + ny, 0);
        t.addVertex(x1 + nx, y1 + ny, 0);
        t.addVertex(x1 - nx, y1 - ny, 0);
        t.addVertex(x0 - nx, y0 - ny, 0);
        t.draw();
        endFlat();
    }

    /** A dashed line: dashes of {@code dash} pixels with gaps of the same size. */
    public static void dashed(double x0, double y0, double x1, double y1, double width, double dash, int argb) {
        double dx = x1 - x0, dy = y1 - y0, len = Math.sqrt(dx * dx + dy * dy);
        for (double s = 0; s < len; s += dash * 2) {
            double e = Math.min(len, s + dash);
            line(x0 + dx * s / len, y0 + dy * s / len, x0 + dx * e / len, y0 + dy * e / len, width, argb);
        }
    }

    /** A diamond (a square turned 45 degrees) centred on (cx, cy). */
    public static void diamond(double cx, double cy, double rx, double ry, int argb) {
        beginFlat();
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        color(t, argb);
        t.addVertex(cx, cy - ry, 0);
        t.addVertex(cx - rx, cy, 0);
        t.addVertex(cx, cy + ry, 0);
        t.addVertex(cx + rx, cy, 0);
        t.draw();
        endFlat();
    }

    /** A four-pointed sparkle. */
    public static void sparkle(double cx, double cy, double r, int argb) {
        diamond(cx, cy, r * 0.28, r, argb);
        diamond(cx, cy, r, r * 0.28, argb);
    }

    /** A crescent moon opening to the right, drawn over the given background colour. */
    public static void moon(double cx, double cy, double r, int gold, int background) {
        disc(cx, cy, r, gold);
        disc(cx + r * 0.45, cy - r * 0.2, r * 0.82, background);
    }

    public static void rect(double x0, double y0, double x1, double y1, int top, int bottom) {
        beginFlat();
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        color(t, top);
        t.addVertex(x1, y0, 0);
        t.addVertex(x0, y0, 0);
        color(t, bottom);
        t.addVertex(x0, y1, 0);
        t.addVertex(x1, y1, 0);
        t.draw();
        endFlat();
    }

    public static void rect(double x0, double y0, double x1, double y1, int argb) {
        rect(x0, y0, x1, y1, argb, argb);
    }

    /** A box with cut corners: a border of {@code border} pixels around a fill that fades from top to bottom. */
    public static void box(double x0, double y0, double x1, double y1, double border, int borderColor, int fillTop,
        int fillBottom) {
        double c = Math.min(3, Math.min(x1 - x0, y1 - y0) / 4);
        chamfered(x0, y0, x1, y1, c, borderColor, borderColor);
        chamfered(x0 + border, y0 + border, x1 - border, y1 - border, Math.max(0, c - border / 2), fillTop, fillBottom);
    }

    /**
     * A soft halo or shadow around a rounded card: rings that grow outwards, each fainter, with cut corners, so the
     * edge
     * fades instead of ending in a hard square (the HD cards have round corners).
     */
    public static void soft(double x0, double y0, double x1, double y1, double corner, double spread, int argb) {
        int steps = 5;
        for (int i = steps; i >= 1; i--) {
            double e = spread * i / steps;
            chamfered(
                x0 - e,
                y0 - e,
                x1 + e,
                y1 + e,
                corner + e * 0.6,
                fade(argb, 1.0 / steps),
                fade(argb, 1.0 / steps));
        }
    }

    private static void chamfered(double x0, double y0, double x1, double y1, double c, int top, int bottom) {
        if (x1 <= x0 || y1 <= y0) return;
        beginFlat();
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_POLYGON);
        double h = y1 - y0;
        double[][] p = { { x0 + c, y0 }, { x1 - c, y0 }, { x1, y0 + c }, { x1, y1 - c }, { x1 - c, y1 }, { x0 + c, y1 },
            { x0, y1 - c }, { x0, y0 + c } };
        for (double[] v : p) {
            color(t, lerp(top, bottom, (v[1] - y0) / h));
            t.addVertex(v[0], v[1], 0);
        }
        t.draw();
        endFlat();
    }

    public static int lerp(int a, int b, double f) {
        f = Math.max(0, Math.min(1, f));
        int r = 0;
        for (int s = 0; s < 32; s += 8) {
            int ca = (a >>> s) & 255, cb = (b >>> s) & 255;
            r |= ((int) Math.round(ca + (cb - ca) * f) & 255) << s;
        }
        return r;
    }

    /** The whole texture stretched over the rectangle. */
    public static void texture(ResourceLocation loc, double x, double y, double w, double h) {
        texture(loc, x, y, w, h, 0, 0, 1, 1);
    }

    public static void texture(ResourceLocation loc, double x, double y, double w, double h, double u0, double v0,
        double u1, double v1) {
        // Untinted: the font renderer leaves its text colour in the GL state.
        GL11.glColor4f(1, 1, 1, alpha);
        tinted(loc, x, y, w, h, u0, v0, u1, v1);
    }

    /** The whole texture multiplied by the current GL colour (white emote icons tinted in code). */
    public static void tinted(ResourceLocation loc, double x, double y, double w, double h) {
        tinted(loc, x, y, w, h, 0, 0, 1, 1);
    }

    public static void tinted(ResourceLocation loc, double x, double y, double w, double h, double u0, double v0,
        double u1, double v1) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(loc);
        // The art is painted smooth, at several times the GUI size: filtered smoothly, and shrunk through mipmaps
        // so a 4x texture on a small GUI scale does not shimmer or look grainy.
        smooth(loc);
        blend();
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + h, 0, u0, v1);
        t.addVertexWithUV(x + w, y + h, 0, u1, v1);
        t.addVertexWithUV(x + w, y, 0, u1, v0);
        t.addVertexWithUV(x, y, 0, u0, v0);
        t.draw();
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static final java.util.Set<ResourceLocation> MIPMAPPED = new java.util.HashSet<>();

    /** Forgets which textures got mipmaps (a resource reload makes new ones). */
    static void forgetMipmaps() {
        MIPMAPPED.clear();
    }

    /** Linear filtering, with mipmaps made once per texture where the driver can make them. */
    private static void smooth(ResourceLocation loc) {
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        if (MIPMAPPED.add(loc)) {
            org.lwjgl.opengl.ContextCapabilities caps = org.lwjgl.opengl.GLContext.getCapabilities();
            boolean made = true;
            if (caps.OpenGL30) org.lwjgl.opengl.GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
            else if (caps.GL_EXT_framebuffer_object)
                org.lwjgl.opengl.EXTFramebufferObject.glGenerateMipmapEXT(GL11.GL_TEXTURE_2D);
            else made = false;
            GL11.glTexParameteri(
                GL11.GL_TEXTURE_2D,
                GL11.GL_TEXTURE_MIN_FILTER,
                made ? GL11.GL_LINEAR_MIPMAP_LINEAR : GL11.GL_LINEAR);
        }
    }

    /**
     * A nine-slice texture over the rectangle: the corners ({@code corner} texture pixels, drawn {@code scale} screen
     * pixels per texture pixel) stay as they are, the edges and the middle stretch.
     */
    public static void nineSlice(ResourceLocation loc, int texW, int texH, int corner, double scale, double x, double y,
        double w, double h) {
        double c = Math.min(corner * scale, Math.min(w, h) / 2);
        double cu = (double) corner / texW, cv = (double) corner / texH;
        // A file of another size than the one named here is high-definition art (ASSETS-HD.md): its corner is
        // Ui.HD_DENSITY pixels a GUI unit, whatever the file's size, so a panel can be painted at its full size.
        int[] file = Ui.size(loc);
        if (file != null && (file[0] != texW || file[1] != texH) && file[0] > 0 && file[1] > 0) {
            double px = corner * scale * Ui.HD_DENSITY;
            cu = Math.min(0.5, px / file[0]);
            cv = Math.min(0.5, px / file[1]);
        }
        double[] xs = { x, x + c, x + w - c, x + w };
        double[] ys = { y, y + c, y + h - c, y + h };
        double[] us = { 0, cu, 1 - cu, 1 };
        double[] vs = { 0, cv, 1 - cv, 1 };
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            if (xs[i + 1] > xs[i] && ys[j + 1] > ys[j])
                texture(loc, xs[i], ys[j], xs[i + 1] - xs[i], ys[j + 1] - ys[j], us[i], vs[j], us[i + 1], vs[j + 1]);
        }
    }

    /** Text centred on x, scaled down to fit {@code maxWidth} (never up). Returns the scale used. */
    public static float centeredText(FontRenderer font, String text, double x, double y, double maxWidth, int argb,
        boolean shadow) {
        return centeredLabel(font, HdFont.Face.TEXT, 1, text, x, y, maxWidth, argb, shadow);
    }

    /** Text in the display face (titles, tabs, buttons, emote names), centred and fitted like {@link #centeredText}. */
    public static float centeredHeading(FontRenderer font, double size, String text, double x, double y,
        double maxWidth, int argb, boolean shadow) {
        return centeredLabel(font, HdFont.Face.DISPLAY, size, text, x, y, maxWidth, argb, shadow);
    }

    /**
     * Text in a face at a size (1: the vanilla font's line), centred on x and scaled down to fit {@code maxWidth}
     * (never up); {@code y} is the top of the line at size 1, the text grows from its middle. Returns the scale used.
     */
    public static float centeredLabel(FontRenderer font, HdFont.Face face, double size, String text, double x, double y,
        double maxWidth, int argb, boolean shadow) {
        double w = width(font, face, text) * size;
        float s = (float) (w > maxWidth && w > 0 ? maxWidth / w * size : size);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + HdFont.LINE / 2.0, 0);
        GL11.glScalef(s, s, 1);
        label(font, face, text, -width(font, face, text) / 2.0, -HdFont.LINE / 2.0, argb, shadow);
        GL11.glPopMatrix();
        return s;
    }

    /** The text's width at size 1, in the face (or in the vanilla font when the face is not available). */
    public static double width(FontRenderer font, HdFont.Face face, String text) {
        HdFont f = HdFont.get(face);
        return f != null ? f.width(text, 1) : font.getStringWidth(text);
    }

    /** {@link #width} in the text face. */
    public static double width(FontRenderer font, String text) {
        return width(font, HdFont.Face.TEXT, text);
    }

    /**
     * Text with {@link #alpha} applied, in the smooth text face ({@link HdFont}). Through the vanilla font, an alpha
     * under 4 counts as opaque, so nearly transparent text is not drawn at all.
     */
    public static void text(FontRenderer font, String text, double x, double y, int argb, boolean shadow) {
        label(font, HdFont.Face.TEXT, text, x, y, argb, shadow);
    }

    /** {@link #text} in the display face. */
    public static void heading(FontRenderer font, String text, double x, double y, int argb, boolean shadow) {
        label(font, HdFont.Face.DISPLAY, text, x, y, argb, shadow);
    }

    public static void label(FontRenderer font, HdFont.Face face, String text, double x, double y, int argb,
        boolean shadow) {
        int a = (int) (((argb >>> 24) & 255) * alpha);
        if (a < 8) return;
        HdFont f = HdFont.get(face);
        if (f != null) {
            f.draw(text, x, y, 1, a << 24 | (argb & 0xFFFFFF), shadow);
            return;
        }
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glPushMatrix();
        GL11.glTranslated(x - (int) x, y - (int) y, 0);
        font.drawString(text, (int) x, (int) y, a << 24 | (argb & 0xFFFFFF), shadow);
        GL11.glPopMatrix();
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** Light rays fanning out from (cx, cy): {@code count} wedges from r0 to r1, turned by {@code turn} degrees. */
    public static void rays(double cx, double cy, double r0, double r1, int count, double width, double turn,
        int argb) {
        double step = 360.0 / count;
        for (int i = 0; i < count; i++) {
            double a = turn + i * step;
            sector(cx, cy, r0, r1, a - width / 2, a + width / 2, argb, argb & 0x00FFFFFF);
        }
    }

    /** A soft round glow: bright in the middle, fading to nothing at r. */
    public static void glow(double cx, double cy, double r, int argb) {
        disc(cx, cy, r, argb, argb & 0x00FFFFFF);
    }

    /** A soft ring of light between r0 and r1, brightest at its middle. */
    public static void glowRing(double cx, double cy, double r0, double r1, int argb) {
        double m = (r0 + r1) / 2;
        sector(cx, cy, r0, m, 0, 360, argb & 0x00FFFFFF, argb);
        sector(cx, cy, m, r1, 0, 360, argb, argb & 0x00FFFFFF);
    }

    /** Limits drawing to a GUI rectangle (no transforms in between), or lifts the limit with null. */
    public static void scissor(double[] rect) {
        if (rect == null) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        int f = new net.minecraft.client.gui.ScaledResolution(mc, mc.displayWidth, mc.displayHeight).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(
            (int) (rect[0] * f),
            (int) (mc.displayHeight - (rect[1] + rect[3]) * f),
            (int) Math.ceil(rect[2] * f),
            (int) Math.ceil(rect[3] * f));
    }
}
