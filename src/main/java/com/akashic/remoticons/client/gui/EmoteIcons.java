package com.akashic.remoticons.client.gui;

import net.minecraft.client.Minecraft;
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

    /** The icon the server sent, else the mod's own for that id. */
    public static ResourceLocation of(Emote e) {
        ResourceLocation sent = com.akashic.remoticons.client.engine.ClientEngine.INSTANCE.icon(e.id());
        return sent != null ? sent : new ResourceLocation(ReMoticons.MODID, e.iconPath());
    }

    public static void draw(Emote e, double x, double y, double size, int argb) {
        ResourceLocation loc = of(e);
        if (com.akashic.remoticons.client.engine.ClientEngine.INSTANCE.icon(e.id()) != null || Ui.has(loc)) {
            Draw.glColor(argb);
            Draw.tinted(loc, x, y, size, size);
            GL11.glColor4f(1, 1, 1, 1);
            return;
        }
        double cx = x + size / 2, cy = y + size / 2;
        // A little figure: head and body, in the tint, with the initial beside it would be too small; the initial
        // alone reads better at GUI sizes.
        Draw.disc(cx, cy, size * 0.42, argb);
        String name = com.akashic.remoticons.client.Emotes.name(e);
        String initial = name.isEmpty() ? "?" : name.substring(0, 1);
        int bg = (argb & 0xFFFFFF) == (Ui.TEXT & 0xFFFFFF) ? Ui.CREAM : Ui.NAVY;
        Draw.centeredText(Minecraft.getMinecraft().fontRenderer, initial, cx, cy - 3.5, size, bg, false);
    }
}
