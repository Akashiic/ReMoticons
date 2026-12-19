package com.akashic.remoticons.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.akashic.remoticons.client.gui.GuiEmoteWheel;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** The key held to open the wheel (Z by default, in Controls under ReMoticons). */
public final class KeyHandler {

    public static final KeyBinding WHEEL = new KeyBinding(
        "remoticons.key.wheel",
        Keyboard.KEY_Z,
        "remoticons.key.category");

    public static void register() {
        ClientRegistry.registerKeyBinding(WHEEL);
    }

    /** Whether the wheel's key is still held: read from the device, since a screen stops key bindings updating. */
    public static boolean isWheelKeyDown() {
        int code = WHEEL.getKeyCode();
        if (code == 0) return false;
        if (code < 0) return Mouse.isButtonDown(code + 100);
        return Keyboard.isKeyDown(code);
    }

    private boolean checkedRoulette;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!checkedRoulette) {
            // On the first tick the options (and futura3d's key) are loaded.
            checkedRoulette = true;
            FuturaBridge.takeZFromRoulette(WHEEL);
        }
        boolean pressed = WHEEL.isPressed();
        if (pressed && mc.currentScreen == null && mc.thePlayer != null && mc.inGameHasFocus) {
            mc.displayGuiScreen(new GuiEmoteWheel());
        }
    }
}
