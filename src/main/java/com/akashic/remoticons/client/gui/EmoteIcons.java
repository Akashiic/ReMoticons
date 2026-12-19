package com.akashic.remoticons.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.akashic.remoticons.ReMoticons;
import com.akashic.remoticons.emote.Emote;

/**
 * Emote icons: white silhouettes ({@code textures/gui/emotes/<id>.png}) tinted in code, navy on the cream slices and
 * light on the highlighted one. Without the texture, the emote's initial in a small badge.
 */
public final class EmoteIcons {

    private EmoteIcons() {}

    public static ResourceLocation of(Emote e) {
        return new ResourceLocation(ReMoticons.MODID, e.iconPath());
    }

    public static void draw(Emote e, double x, double y, double size, int argb) {
        ResourceLocation loc = of(e);
        if (Ui.has(loc)) {
            GL11.glColor4f(
                ((argb >> 16) & 255) / 255f,
                ((argb >> 8) & 255) / 255f,
                (argb & 255) / 255f,
                ((argb >>> 24) & 255) / 255f);
            Draw.texture(loc, x, y, size, size);
            GL11.glColor4f(1, 1, 1, 1);
            return;
        }
        double cx = x + size / 2, cy = y + size / 2;
        // A little figure: head and body, in the tint, with the initial beside it would be too small; the initial
        // alone reads better at GUI sizes.
        Draw.disc(cx, cy, size * 0.42, argb);
        String name = I18n.format(e.nameKey());
        String initial = name.isEmpty() ? "?" : name.substring(0, 1);
        int bg = (argb & 0xFFFFFF) == (Ui.TEXT & 0xFFFFFF) ? Ui.CREAM : Ui.NAVY;
        Draw.centeredText(Minecraft.getMinecraft().fontRenderer, initial, cx, cy - 3.5, size, bg, false);
    }
}
