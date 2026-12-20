package com.akashic.remoticons.client.gui;

import net.minecraft.client.gui.GuiScreen;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

import com.akashic.remoticons.anim.Clock;
import com.akashic.remoticons.anim.Ease;
import com.akashic.remoticons.client.Emotes;
import com.akashic.remoticons.client.FuturaBridge;
import com.akashic.remoticons.client.KeyHandler;
import com.akashic.remoticons.client.Sfx;
import com.akashic.remoticons.client.WheelConfig;
import com.akashic.remoticons.client.engine.ClientEngine;
import com.akashic.remoticons.emote.Emote;
import com.akashic.remoticons.emote.EmoteRegistry;
import com.akashic.remoticons.wheel.WheelGeometry;
import com.akashic.remoticons.wheel.WheelLayout;

/**
 * The wheel shown while the key is held. The mouse points at a slot; letting the key go uses that emote. A click uses
 * it at once; a click on the centre opens the editor. It spins open, the selector slides between slots, and when it
 * closes {@link WheelAfterglow} plays its way out over the game.
 */
public class GuiEmoteWheel extends GuiScreen {

    private static final double OPEN_SECONDS = 0.28;

    private final WheelLayout layout = WheelConfig.wheel();
    private final double openedAt = Clock.now();
    private final WheelFx fx = new WheelFx(openedAt);
    private double last = openedAt;
    // The cursor starts on the centre (initGui): no sun chime on opening.
    private int hovered = WheelGeometry.CENTER;
    private int bottomHintKey;
    private double bottomHintAt = openedAt;
    private boolean done;
    private boolean sounded;
    // 3D Futura Engine's roulette (the YSM model's own emotes), offered with a quiet hint when there is one.
    private final boolean roulette = WheelConfig.ysmRouletteKey() != 0 && FuturaBridge.hasRoulette();

    @Override
    public void initGui() {
        // The cursor starts on the centre button, where nothing is chosen.
        Mouse.setCursorPosition(mc.displayWidth / 2, mc.displayHeight / 2);
        // initGui runs again when the window is resized: the wheel chimes once.
        if (!sounded) {
            sounded = true;
            Sfx.play(Sfx.WHEEL_OPEN);
        }
    }

    /**
     * The wheel's outer radius in GUI units: about a quarter of the screen's height (a 54% wide wheel; it was 72%
     * until 2026-12-20, Gabriel found it too big), times {@code scale} from {@code remoticons.cfg}, kept on screen.
     */
    static double radius(int width, int height, double scale) {
        double r = Math.min(height * RADIUS_OF_HEIGHT, width * RADIUS_OF_WIDTH) * scale;
        return Math.max(32, Math.min(r, Math.min(height * 0.44, width * 0.4)));
    }

    /** The default wheel's radius against the screen's height and width (0.75 of the first wheel's). */
    static final double RADIUS_OF_HEIGHT = 0.27, RADIUS_OF_WIDTH = 0.225;

    private double radius() {
        return radius(width, height, WheelConfig.wheelScale());
    }

    private double centerX() {
        return width / 2.0;
    }

    private double centerY() {
        return height / 2.0 - 4;
    }

    private int hit(int mouseX, int mouseY) {
        return WheelGeometry.hit(
            mouseX - centerX(),
            mouseY - centerY(),
            WheelRenderer.SLICE_INNER * radius(),
            Double.POSITIVE_INFINITY,
            WheelLayout.SLOTS);
    }

    private Emote emoteAt(int slot) {
        return slot >= 0 ? EmoteRegistry.get(layout.get(slot)) : null;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        double now = Clock.now();
        double dt = Math.max(0, Math.min(0.05, now - last));
        last = now;
        int at = hit(mouseX, mouseY);
        if (at != hovered) tick(at);
        hovered = at;
        Sfx.update(emoteAt(hovered) != null ? hovered : -1);
        // Read before drawing, acted on after: this frame still shows the wheel, the next one its afterglow.
        // A window that lost focus (Alt+Tab) reads every key as up: the wheel closes without using anything.
        boolean lostFocus = !done && !Display.isActive();
        boolean letGo = !done && (lostFocus || !keyHeld());
        fx.update(now, dt, hovered, emoteAt(hovered) != null ? hovered : -1);

        double t = now - openedAt;
        double k = Ease.clamp01(t / OPEN_SECONDS);
        double cx = centerX(), cy = centerY(), r = radius();

        // The world dims, darkest around the wheel.
        double dim = Ease.outCubic(t / 0.2);
        drawGradientRect(0, 0, width, height, (int) (0x30 * dim) << 24, (int) (0x58 * dim) << 24);
        Draw.glow(cx, cy, r * 1.9, Draw.fade(0xFF050814, 0.45 * dim));

        GL11.glPushMatrix();
        GL11.glTranslated(cx, cy, 0);
        double scale = Ease.lerp(0.55, 1, Ease.outBack(k));
        GL11.glScaled(scale, scale, 1);
        GL11.glRotated(-28 * (1 - Ease.outCubic(k)), 0, 0, 1);
        GL11.glTranslated(-cx, -cy, 0);
        Draw.alpha = (float) Ease.outCubic(t / 0.18);
        WheelRenderer.draw(cx, cy, r, layout, fx, -1, -1, WheelRenderer.Center.EDIT_BUTTON, null, mouseX, mouseY);
        GL11.glPopMatrix();

        // Labels: the top one slides in from the left, the bottom one pops when its text changes.
        int key = KeyHandler.WHEEL.getKeyCode();
        double top = Ease.outCubic(Ease.progress(now, openedAt, 0.08, 0.3));
        Draw.alpha = (float) top;
        Hints.draw("remoticons.wheel.hold", key, 8 - 24 * (1 - top), 8, false);
        int bottom;
        String bottomKey;
        if (hovered == WheelGeometry.CENTER) {
            bottom = 1;
            bottomKey = "remoticons.wheel.click_to_edit";
        } else if (emoteAt(hovered) != null) {
            bottom = 2;
            bottomKey = "remoticons.wheel.release";
        } else {
            bottom = 3;
            bottomKey = "remoticons.wheel.empty";
        }
        if (bottom != bottomHintKey) {
            bottomHintKey = bottom;
            bottomHintAt = now;
        }
        double pop = Ease.outBack(Ease.progress(now, bottomHintAt, 0, 0.22));
        double in = Ease.outCubic(Ease.progress(now, openedAt, 0.1, 0.3));
        double hy = Math.min(height - 20, cy + r + 10) + 14 * (1 - in);
        Draw.alpha = (float) (in * Math.min(1, 0.3 + pop));
        GL11.glPushMatrix();
        GL11.glTranslated(cx, hy + 8, 0);
        double hs = 0.85 + 0.15 * pop;
        GL11.glScaled(hs, hs, 1);
        Hints.draw(bottomKey, key, 0, -8, true);
        GL11.glPopMatrix();
        if (roulette) {
            // Quiet, in the corner across from the top label: never in the way of the wheel.
            double q = Ease.outCubic(Ease.progress(now, openedAt, 0.25, 0.4));
            Draw.alpha = (float) (0.55 * q);
            GL11.glPushMatrix();
            GL11.glTranslated(width - 8, height - 8, 0);
            GL11.glScaled(0.75, 0.75, 1);
            Hints.draw("remoticons.wheel.ysm_roulette", WheelConfig.ysmRouletteKey(), 0, -16, false, true);
            GL11.glPopMatrix();
        }
        Draw.alpha = 1;
        if (lostFocus) hovered = WheelGeometry.NONE;
        if (letGo) release();
    }

    /** Whether the wheel's key is still held. */
    protected boolean keyHeld() {
        return KeyHandler.isWheelKeyDown();
    }

    /** The cursor moved to another part of the wheel: a slot with an emote rings its star, the centre its sun. */
    private void tick(int at) {
        if (at == WheelGeometry.CENTER) Sfx.play(Sfx.CENTER_HOVER);
        else if (emoteAt(at) != null) Sfx.wheelHover(at);
    }

    /** The key was let go: use the emote under the cursor, if any, and go back to the game. */
    private void release() {
        done = true;
        Emote e = emoteAt(hovered);
        // a locked slot is not "used": no granted-wish glow or sound, only the notice saying it is locked
        boolean locked = e != null && !ClientEngine.INSTANCE.owns(e.id());
        WheelAfterglow.start(layout, fx, e != null && !locked ? hovered : -1, width, height, radius());
        mc.displayGuiScreen(null);
        mc.setIngameFocus();
        // One sound for the way out: the wish granted, or the moon fading; never both.
        Sfx.stopHovers();
        if (locked) {
            Sfx.play(Sfx.EDITOR_INVALID);
            Emotes.play(e);
        } else if (e != null) {
            Sfx.play(Sfx.EMOTE_USE);
            Emotes.play(e);
        } else {
            Sfx.play(Sfx.WHEEL_CLOSE);
        }
    }

    /** Closes the wheel without using anything and opens 3D Futura Engine's roulette in its place. */
    private void switchToRoulette() {
        done = true;
        Sfx.stopHovers();
        Sfx.play(Sfx.WHEEL_CLOSE);
        if (!FuturaBridge.openRoulette()) {
            mc.displayGuiScreen(null);
            mc.setIngameFocus();
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        int at = hit(mouseX, mouseY);
        if (button == 0 && at == WheelGeometry.CENTER) {
            done = true;
            Sfx.stopHovers();
            Sfx.play(Sfx.EDITOR_OPEN);
            mc.displayGuiScreen(new GuiEmoteEditor());
        } else if (button == 0 && emoteAt(at) != null) {
            hovered = at;
            release();
        } else if (button == 1) {
            hovered = WheelGeometry.NONE;
            release();
        }
    }

    @Override
    protected void keyTyped(char c, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            hovered = WheelGeometry.NONE;
            release();
        } else if (roulette && !done && keyCode == WheelConfig.ysmRouletteKey()) {
            switchToRoulette();
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
