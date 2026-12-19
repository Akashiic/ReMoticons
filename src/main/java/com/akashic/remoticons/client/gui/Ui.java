package com.akashic.remoticons.client.gui;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.util.ResourceLocation;

import com.akashic.remoticons.ReMoticons;

/**
 * The textures of the wheel and the editor (the list for the artist is {@code docs/ASSETS.md}) and the colours they
 * fall back to. Every piece is optional: what is not in the resource packs is drawn in code, so the screens work
 * before the art exists and each texture shows up as soon as it is added.
 */
public final class Ui {

    private Ui() {}

    // Colours of the design, used by the drawn fallback and by text.
    public static final int NAVY = 0xFF16203F;
    public static final int NAVY_LIGHT = 0xFF2A3A72;
    public static final int GOLD = 0xFFE9BE58;
    public static final int GOLD_DARK = 0xFF9C7222;
    public static final int CREAM = 0xFFF6F0E6;
    public static final int CREAM_DARK = 0xFFE2D6C1;
    public static final int TEXT = 0xFF1B2448;
    public static final int TEXT_LIGHT = 0xFFF8EBC4;
    public static final int TEXT_MUTED = 0xFF7A7F92;

    /** Texture pixels are drawn at this many GUI pixels: the art is made at twice the GUI size. */
    public static final double TEX_SCALE = 0.5;

    // Wheel (textures/gui/wheel/)
    public static final ResourceLocation WHEEL_BASE = tex("wheel/base.png");
    public static final ResourceLocation WHEEL_SLICE_HOVER = tex("wheel/slice_hover.png");
    public static final ResourceLocation WHEEL_SLICE_DROP = tex("wheel/slice_drop.png");
    public static final ResourceLocation WHEEL_MOON = tex("wheel/moon.png");
    public static final ResourceLocation WHEEL_CENTER = tex("wheel/center.png");
    public static final ResourceLocation WHEEL_CENTER_HOVER = tex("wheel/center_hover.png");
    public static final ResourceLocation WHEEL_CENTER_ICON = tex("wheel/center_icon.png");
    public static final ResourceLocation HINT = tex("wheel/hint.png");
    public static final ResourceLocation KEY = tex("wheel/key.png");

    /** base.png and slice_*.png are 512 square; the wheel's rim is at this radius from their centre. */
    public static final double BASE_RIM_RADIUS = 240;
    public static final double BASE_SIZE = 512;
    /** center*.png are 256 square; the button's disc has this radius (the rest is room for the glow). */
    public static final double CENTER_DISC_RADIUS = 100;
    public static final double CENTER_SIZE = 256;

    // Editor (textures/gui/editor/)
    public static final ResourceLocation WINDOW = tex("editor/window.png");
    public static final ResourceLocation TITLE_BAR = tex("editor/title_bar.png");
    public static final ResourceLocation TITLE_MOON = tex("editor/title_moon.png");
    public static final ResourceLocation SPARKLE = tex("editor/sparkle.png");
    public static final ResourceLocation SECTION = tex("editor/section.png");
    public static final ResourceLocation CLOSE = tex("editor/close.png");
    public static final ResourceLocation CLOSE_HOVER = tex("editor/close_hover.png");
    public static final ResourceLocation SEARCH = tex("editor/search.png");
    public static final ResourceLocation SEARCH_ICON = tex("editor/search_icon.png");
    public static final ResourceLocation TILE = tex("editor/tile.png");
    public static final ResourceLocation TILE_HOVER = tex("editor/tile_hover.png");
    public static final ResourceLocation TILE_SELECTED = tex("editor/tile_selected.png");
    public static final ResourceLocation BUTTON_LIGHT = tex("editor/button_light.png");
    public static final ResourceLocation BUTTON_LIGHT_HOVER = tex("editor/button_light_hover.png");
    public static final ResourceLocation BUTTON_DARK = tex("editor/button_dark.png");
    public static final ResourceLocation BUTTON_DARK_HOVER = tex("editor/button_dark_hover.png");
    public static final ResourceLocation MOUSE = tex("editor/mouse.png");
    public static final ResourceLocation DROP_ARROW = tex("editor/drop_arrow.png");

    private static final Map<ResourceLocation, Boolean> PRESENT = new HashMap<>();

    public static ResourceLocation tex(String path) {
        return new ResourceLocation(ReMoticons.MODID, "textures/gui/" + path);
    }

    /** Whether a resource pack (or the mod's jar) has this texture. Asked again after every resource reload. */
    public static boolean has(ResourceLocation loc) {
        Boolean known = PRESENT.get(loc);
        if (known != null) return known;
        boolean found;
        try {
            Minecraft.getMinecraft()
                .getResourceManager()
                .getResource(loc)
                .getInputStream()
                .close();
            found = true;
        } catch (IOException | RuntimeException e) {
            found = false;
        }
        PRESENT.put(loc, found);
        if (!found) ReMoticons.LOG.debug("No texture {}: drawing it in code", loc);
        return found;
    }

    /** Forgets which textures exist, so a resource pack added in game is picked up. */
    public static final IResourceManagerReloadListener RELOAD = new IResourceManagerReloadListener() {

        @Override
        public void onResourceManagerReload(IResourceManager manager) {
            PRESENT.clear();
        }
    };

    /** A nine-slice texture if present; otherwise the drawn box. */
    public static void panel(ResourceLocation loc, int texW, int texH, int corner, double x, double y, double w,
        double h, int border, int fillTop, int fillBottom) {
        if (has(loc)) Draw.nineSlice(loc, texW, texH, corner, TEX_SCALE, x, y, w, h);
        else Draw.box(x, y, x + w, y + h, 1, border, fillTop, fillBottom);
    }
}
