package com.akashic.remoticons.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.akashic.remoticons.client.engine.LocalPlayer;
import com.akashic.remoticons.client.gui.GuiEmoteWheel;
import com.akashic.remoticons.engine.LeaveKeys;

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
    /** Whether the wheel's key was down at the last tick, to open the wheel once per press. */
    private boolean wasDown;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!checkedRoulette) {
            // On the first tick the options (and futura3d's key) are loaded.
            checkedRoulette = true;
            FuturaBridge.takeZFromRoulette(WHEEL);
        }
        // The press is read from the device, not from WHEEL.isPressed(): in 1.7.10 only one binding per key gets the
        // presses, so another mod's binding on the same key (in TEOF: Kunftig's lock-on, MPS, NEI on Z) left the
        // wheel dead. A press that began while a screen was open (typing a Z in the chat) does not count.
        while (WHEEL.isPressed()) {}
        boolean down = isWheelKeyDown();
        boolean pressed = down && !wasDown;
        wasDown = down;
        // With Shift down the key ends an emote instead (Shift+Z, LocalPlayer), so the wheel stays shut.
        if (pressed && mc.currentScreen == null
            && mc.thePlayer != null
            && mc.inGameHasFocus
            && LeaveKeys.opensWheel(LocalPlayer.down(mc.gameSettings.keyBindSneak))) {
            mc.displayGuiScreen(new GuiEmoteWheel());
        }
    }
}
