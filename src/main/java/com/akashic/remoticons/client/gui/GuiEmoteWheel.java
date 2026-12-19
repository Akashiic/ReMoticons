package com.akashic.remoticons.client.gui;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.akashic.remoticons.client.Emotes;
import com.akashic.remoticons.client.KeyHandler;
import com.akashic.remoticons.client.WheelConfig;
import com.akashic.remoticons.emote.Emote;
import com.akashic.remoticons.emote.EmoteRegistry;
import com.akashic.remoticons.wheel.WheelGeometry;
import com.akashic.remoticons.wheel.WheelLayout;

/**
 * The wheel shown while the key is held. The mouse points at a slot; letting the key go uses that emote. A click uses
 * it at once; a click on the centre opens the editor.
 */
public class GuiEmoteWheel extends GuiScreen {

    private static final double OPEN_SECONDS = 0.12;

    private final WheelLayout layout = WheelConfig.wheel();
    private final long openedAt = System.nanoTime();
    private int hovered = WheelGeometry.NONE;
    private boolean done;

    @Override
    public void initGui() {
        // The cursor starts on the centre button, where nothing is chosen.
        Mouse.setCursorPosition(mc.displayWidth / 2, mc.displayHeight / 2);
    }

    private double radius() {
        return Math.max(40, Math.min(height * 0.36, width * 0.3));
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
        int now = hit(mouseX, mouseY);
        if (now != hovered && (now == WheelGeometry.CENTER || emoteAt(now) != null)) tick();
        hovered = now;
        if (!done && !keyHeld()) {
            release();
            return;
        }

        drawGradientRect(0, 0, width, height, 0x30000000, 0x50000000);
        float time = (System.nanoTime() - openedAt) / 1e9f;
        double k = Math.min(1, time / OPEN_SECONDS);
        double ease = 1 - (1 - k) * (1 - k);
        double cx = centerX(), cy = centerY(), r = radius();

        GL11.glPushMatrix();
        GL11.glTranslated(cx, cy, 0);
        GL11.glScaled(0.85 + 0.15 * ease, 0.85 + 0.15 * ease, 1);
        GL11.glTranslated(-cx, -cy, 0);
        WheelRenderer
            .draw(cx, cy, r, layout, hovered, -1, WheelRenderer.Center.EDIT_BUTTON, time, null, mouseX, mouseY);
        GL11.glPopMatrix();

        int key = KeyHandler.WHEEL.getKeyCode();
        Hints.draw("remoticons.wheel.hold", key, 8, 8, false);
        String bottom;
        if (hovered == WheelGeometry.CENTER) bottom = "remoticons.wheel.click_to_edit";
        else if (emoteAt(hovered) != null) bottom = "remoticons.wheel.release";
        else bottom = "remoticons.wheel.empty";
        Hints.draw(bottom, key, cx, Math.min(height - 20, cy + r + 10), true);
    }

    /** Whether the wheel's key is still held. */
    protected boolean keyHeld() {
        return KeyHandler.isWheelKeyDown();
    }

    private void tick() {
        mc.getSoundHandler()
            .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 2.0F));
    }

    /** The key was let go: use the emote under the cursor, if any, and go back to the game. */
    private void release() {
        done = true;
        Emote e = emoteAt(hovered);
        mc.displayGuiScreen(null);
        mc.setIngameFocus();
        if (e != null) Emotes.play(e);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        int at = hit(mouseX, mouseY);
        if (button == 0 && at == WheelGeometry.CENTER) {
            done = true;
            mc.displayGuiScreen(new GuiEmoteEditor());
        } else if (button == 0 && emoteAt(at) != null) {
            hovered = at;
            release();
        } else if (button == 1) {
            done = true;
            mc.displayGuiScreen(null);
            mc.setIngameFocus();
        }
    }

    @Override
    protected void keyTyped(char c, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            done = true;
            mc.displayGuiScreen(null);
            mc.setIngameFocus();
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
