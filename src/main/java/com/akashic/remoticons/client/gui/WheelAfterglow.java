package com.akashic.remoticons.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import org.lwjgl.opengl.GL11;

import com.akashic.remoticons.anim.Clock;
import com.akashic.remoticons.anim.Ease;
import com.akashic.remoticons.wheel.WheelGeometry;
import com.akashic.remoticons.wheel.WheelLayout;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The wheel's way out, drawn over the game after its screen has closed (so the player moves again at once): the wheel
 * swells and fades, and when an emote was chosen its slice flashes, a ring of light runs outwards and sparks fly.
 */
public final class WheelAfterglow {

    private static final double LENGTH = 0.42;

    private static WheelLayout layout;
    private static WheelFx fx;
    private static int chosen = -1;
    private static double startedAt = -100, last, radius;

    private WheelAfterglow() {}

    static void start(WheelLayout l, WheelFx f, int slot, int width, int height, double r) {
        layout = l;
        fx = f;
        chosen = slot;
        radius = r;
        startedAt = last = Clock.now();
        if (slot >= 0) {
            double x = WheelGeometry.slotX(slot, WheelLayout.SLOTS, WheelRenderer.LABEL);
            double y = WheelGeometry.slotY(slot, WheelLayout.SLOTS, WheelRenderer.LABEL);
            fx.burst(x, y, 26, 1.4, WheelFx.GOLD_LIGHT);
        }
        fx.ambient = false;
    }

    public static boolean active() {
        return fx != null && Clock.now() - startedAt < LENGTH;
    }

    /** Registered on the Forge bus; public, as Forge's generated handlers call it from another class loader. */
    public static final Events EVENTS = new Events();

    public static final class Events {

        @SubscribeEvent
        public void onOverlay(RenderGameOverlayEvent.Post event) {
            if (event.type != RenderGameOverlayEvent.ElementType.ALL || fx == null) return;
            double now = Clock.now();
            double t = now - startedAt;
            if (t >= LENGTH) {
                fx = null;
                return;
            }
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.currentScreen != null) return;
            ScaledResolution res = event.resolution;
            double cx = res.getScaledWidth() / 2.0, cy = res.getScaledHeight() / 2.0 - 4, r = radius;
            double dt = Math.max(0, Math.min(0.05, now - last));
            last = now;
            fx.update(now, dt, WheelGeometry.NONE, chosen);
            double k = t / LENGTH;

            GL11.glPushMatrix();
            GL11.glTranslated(cx, cy, 0);
            double s = 1 + 0.14 * Ease.outCubic(k);
            GL11.glScaled(s, s, 1);
            GL11.glTranslated(-cx, -cy, 0);
            Draw.alpha = (float) (1 - Ease.outCubic(k));
            WheelRenderer.draw(cx, cy, r, layout, fx, -1, -1, WheelRenderer.Center.EDIT_BUTTON, null, 0, 0);
            Draw.alpha = 1;
            GL11.glPopMatrix();

            if (chosen >= 0) {
                Draw.additive(true);
                // Flash of the chosen slice.
                double a = chosen * 45.0;
                double flash = Math.max(0, 1 - t / 0.25);
                Draw.sector(
                    cx,
                    cy,
                    r * WheelRenderer.SLICE_INNER,
                    r * WheelRenderer.SLICE_OUTER * s,
                    a - 22.5,
                    a + 22.5,
                    Draw.fade(0xFFFFF1C8, 0.35 * flash),
                    Draw.fade(0xFFFFE08A, 0.15 * flash));
                // Shockwave ring.
                double ring = Ease.lerp(r * 0.4, r * 1.6, Ease.outCubic(k));
                Draw.glowRing(cx, cy, ring - r * 0.08, ring + r * 0.08, Draw.fade(0xFFFFE08A, 0.35 * (1 - k)));
                Draw.additive(false);
            }
            Sparkles.draw(fx.burst, cx, cy, r, now);
            GL11.glColor4f(1, 1, 1, 1);
        }
    }
}
