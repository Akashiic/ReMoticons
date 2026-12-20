package com.akashic.remoticons.client.gui;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.TextAttribute;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;

import com.akashic.remoticons.ReMoticons;

/**
 * Smooth text for the screens, in place of Minecraft's pixel font: a TrueType font (by default Spectral, SIL Open Font
 * License, {@code assets/remoticons/font/}; a resource pack may put its own {@code display.ttf} and {@code text.ttf}
 * there) drawn from glyphs rasterised at {@link #RASTER} pixels per em and filtered with mipmaps, so it stays sharp
 * at any GUI scale. Glyphs are made the first time they are drawn (any character the font has: accents, symbols).
 *
 * <p>
 * Sizes are in GUI units, like the vanilla font: at size 1 a line is {@link #LINE} high and {@code y} is the top of
 * it. If the font cannot be loaded (or {@code -Dremoticons.vanillaFont=true}), the vanilla font is used. Render thread
 * only.
 */
public final class HdFont {

    /** Pixels per em of the rasterised glyphs. */
    private static final int RASTER = 64;
    /** The em, in GUI units, at size 1. */
    private static final double EM = 9.6;
    /** A line at size 1, in GUI units (the vanilla font's). */
    public static final double LINE = 9;
    private static final int PAGE = 1024, PAD = 6;

    public enum Face {

        /** Titles, tabs, buttons, emote names: Spectral ExtraBold. */
        DISPLAY("font/display.ttf"),
        /** Everything else: Spectral SemiBold. */
        TEXT("font/text.ttf");

        final String path;

        Face(String path) {
            this.path = path;
        }
    }

    private static final Map<Face, HdFont> LOADED = new HashMap<>();
    private static boolean disabled = Boolean.getBoolean("remoticons.vanillaFont");

    /** The face, or null when the vanilla font must be used. */
    public static HdFont get(Face face) {
        if (disabled) return null;
        if (LOADED.containsKey(face)) return LOADED.get(face);
        HdFont f = null;
        try {
            f = load(face);
        } catch (Throwable t) {
            ReMoticons.LOG.warn("Could not load the font {} ({}); using Minecraft's", face.path, t.toString());
        }
        LOADED.put(face, f);
        return f;
    }

    /** Forgets the loaded fonts (a resource pack may bring others). */
    public static void reload() {
        for (HdFont f : LOADED.values()) if (f != null) f.free();
        LOADED.clear();
    }

    private static HdFont load(Face face) throws Exception {
        ResourceLocation loc = new ResourceLocation(ReMoticons.MODID, face.path);
        Font base;
        try (InputStream in = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(loc)
            .getInputStream()) {
            base = Font.createFont(Font.TRUETYPE_FONT, in);
        }
        Map<TextAttribute, Object> attrs = new HashMap<>();
        attrs.put(TextAttribute.SIZE, (float) RASTER);
        attrs.put(TextAttribute.KERNING, TextAttribute.KERNING_ON);
        return new HdFont(base.deriveFont(attrs));
    }

    private static final class Glyph {

        /** Advance, and the box around the drawn pixels from the pen at the baseline, in raster pixels. */
        float advance;
        int x, y, w, h;
        /** Where the box is in its page (pixels), and the page. */
        int u, v;
        Page page;
    }

    private static final class Page {

        final BufferedImage image = new BufferedImage(PAGE, PAGE, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = image.createGraphics();
        int texture = -1;
        boolean dirty;
        int shelfX = PAD, shelfY = PAD, shelfH;

        Page(Font font) {
            g.setFont(font);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setColor(java.awt.Color.WHITE);
        }

        /** Room for a w x h box, or null. */
        int[] place(int w, int h) {
            if (shelfX + w + PAD > PAGE) {
                shelfX = PAD;
                shelfY += shelfH + PAD;
                shelfH = 0;
            }
            if (shelfY + h + PAD > PAGE || w + 2 * PAD > PAGE) return null;
            int[] at = { shelfX, shelfY };
            shelfX += w + PAD;
            shelfH = Math.max(shelfH, h);
            return at;
        }

        void bind() {
            if (texture < 0) texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            if (!dirty) return;
            dirty = false;
            int[] argb = image.getRGB(0, 0, PAGE, PAGE, null, 0, PAGE);
            ByteBuffer buf = GLAllocation.createDirectByteBuffer(PAGE * PAGE * 4);
            // white glyphs, coverage in the alpha (the colour comes from glColor)
            for (int p : argb) buf.put((byte) 255)
                .put((byte) 255)
                .put((byte) 255)
                .put((byte) (p >>> 24));
            buf.flip();
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_GENERATE_MIPMAP, GL11.GL_TRUE);
            GL11.glTexImage2D(
                GL11.GL_TEXTURE_2D,
                0,
                GL11.GL_RGBA,
                PAGE,
                PAGE,
                0,
                GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE,
                buf);
        }

        void free() {
            if (texture >= 0) GL11.glDeleteTextures(texture);
            texture = -1;
            g.dispose();
        }
    }

    private final Font font;
    private final FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, true);
    private final Map<Integer, Glyph> glyphs = new HashMap<>();
    private final Map<Long, Float> kerning = new HashMap<>();
    private final List<Page> pages = new ArrayList<>();
    /** Where the baseline is under the top of a line, in raster pixels. */
    private final float ascent;

    private HdFont(Font font) {
        this.font = font;
        // the vanilla font puts the baseline 7 of 9 units down
        this.ascent = (float) (7.2 / EM * RASTER);
    }

    private void free() {
        for (Page p : pages) p.free();
        pages.clear();
        glyphs.clear();
    }

    private Glyph glyph(int cp) {
        Glyph gl = glyphs.get(cp);
        if (gl != null) return gl;
        gl = new Glyph();
        String s = new String(Character.toChars(font.canDisplay(cp) ? cp : '?'));
        GlyphVector gv = font.createGlyphVector(frc, s);
        gl.advance = (float) gv.getGlyphMetrics(0)
            .getAdvance();
        Rectangle r = gv.getPixelBounds(frc, 0, 0);
        if (r.width > 0 && r.height > 0) {
            int w = r.width + 2, h = r.height + 2;
            Page page = null;
            int[] at = null;
            if (!pages.isEmpty()) {
                page = pages.get(pages.size() - 1);
                at = page.place(w, h);
            }
            if (at == null) {
                page = new Page(font);
                pages.add(page);
                at = page.place(w, h);
            }
            if (at != null) {
                gl.x = r.x - 1;
                gl.y = r.y - 1;
                gl.w = w;
                gl.h = h;
                gl.u = at[0];
                gl.v = at[1];
                gl.page = page;
                page.g.drawGlyphVector(gv, at[0] - gl.x, at[1] - gl.y);
                page.dirty = true;
            }
        }
        glyphs.put(cp, gl);
        return gl;
    }

    /** What the font's own kerning adds between two characters, in raster pixels. */
    private float kern(int a, int b) {
        long key = (long) a << 32 | b & 0xFFFFFFFFL;
        Float k = kerning.get(key);
        if (k != null) return k;
        String pair = new String(Character.toChars(a)) + new String(Character.toChars(b));
        float both = (float) font.createGlyphVector(frc, pair)
            .getLogicalBounds()
            .getWidth();
        // layoutGlyphVector applies the kerning table; createGlyphVector does not
        GlyphVector laid = font.layoutGlyphVector(frc, pair.toCharArray(), 0, pair.length(), Font.LAYOUT_LEFT_TO_RIGHT);
        float kerned = (float) laid.getGlyphPosition(laid.getNumGlyphs())
            .getX();
        k = laid.getNumGlyphs() == 2 ? kerned - both : 0f;
        kerning.put(key, k);
        return k;
    }

    /** Minecraft's formatting codes ({@code §a}) are left out. */
    private static String plain(String text) {
        if (text.indexOf('\u00a7') < 0) return text;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00a7') i++;
            else b.append(c);
        }
        return b.toString();
    }

    /** The width of the text at this size, in GUI units. */
    public double width(String text, double size) {
        text = plain(text);
        float px = 0;
        int prev = -1;
        for (int i = 0; i < text.length();) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (prev >= 0) px += kern(prev, cp);
            px += glyph(cp).advance;
            prev = cp;
        }
        return px * scale(size);
    }

    private static double scale(double size) {
        return size * EM / RASTER;
    }

    /** Draws the text with its line's top-left at (x, y), in the colour (with its alpha). */
    public void draw(String text, double x, double y, double size, int argb, boolean shadow) {
        text = plain(text);
        if (shadow) {
            int rgb = (argb & 0xFCFCFC) >> 2;
            double o = 0.55 * size;
            run(text, x + o, y + o, size, (argb & 0xFF000000) | rgb);
        }
        run(text, x, y, size, argb);
    }

    private void run(String text, double x, double y, double size, int argb) {
        double s = scale(size);
        // make the glyphs first: a new one may land in a page that is then uploaded once
        for (int i = 0; i < text.length();) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            glyph(cp);
        }
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glColor4f((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
        Tessellator t = Tessellator.instance;
        Page bound = null;
        boolean drawing = false;
        float pen = 0;
        int prev = -1;
        for (int i = 0; i < text.length();) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (prev >= 0) pen += kern(prev, cp);
            prev = cp;
            Glyph g = glyph(cp);
            if (g.page != null) {
                if (g.page != bound) {
                    if (drawing) t.draw();
                    g.page.bind();
                    bound = g.page;
                    t.startDrawingQuads();
                    drawing = true;
                }
                double x0 = x + (pen + g.x) * s, y0 = y + (ascent + g.y) * s;
                double x1 = x0 + g.w * s, y1 = y0 + g.h * s;
                double u0 = (double) g.u / PAGE, v0 = (double) g.v / PAGE;
                double u1 = (double) (g.u + g.w) / PAGE, v1 = (double) (g.v + g.h) / PAGE;
                t.addVertexWithUV(x0, y1, 0, u0, v1);
                t.addVertexWithUV(x1, y1, 0, u1, v1);
                t.addVertexWithUV(x1, y0, 0, u1, v0);
                t.addVertexWithUV(x0, y0, 0, u0, v0);
            }
            pen += g.advance;
        }
        if (drawing) t.draw();
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        // the next Minecraft draw binds its own texture; leave the colour white as the vanilla font does not
        GL11.glColor4f(1, 1, 1, 1);
    }
}
