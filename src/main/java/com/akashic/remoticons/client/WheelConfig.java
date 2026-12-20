package com.akashic.remoticons.client;

import java.io.File;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import org.lwjgl.input.Keyboard;

import com.akashic.remoticons.wheel.WheelLayout;

/** The player's wheel, kept in {@code config/remoticons.cfg} on the client. */
public final class WheelConfig {

    private static Configuration config;
    private static WheelLayout wheel = WheelLayout.defaults();
    private static float soundVolume = 1F;
    private static boolean soundEnabled = true;
    private static double wheelScale = 1.0;
    private static int ysmRouletteKey = Keyboard.KEY_TAB;
    private static boolean futuraRouletteMoved;

    private WheelConfig() {}

    public static void load(File file) {
        config = new Configuration(file);
        Property p = slots();
        wheel = WheelLayout.fromConfig(p.getStringList(), null);
        wheelScale = config
            .get(
                "wheel",
                "scale",
                1.0,
                "Size of the emote wheel (the one held on Z), 1 = the default. From 0.5 (half) to 1.35; about 1.33 is "
                    + "the wheel's old, larger size. The wheel never grows past the screen. The editor is not changed.",
                0.5,
                1.35)
            .getDouble();
        soundVolume = (float) config
            .get(
                "sound",
                "volume",
                1.0,
                "Volume of the wheel's and the editor's sounds, from 0 (silent) to 1. The game's Master and Players "
                    + "volume sliders still apply.",
                0.0,
                1.0)
            .getDouble();
        soundEnabled = config.get("sound", "enabled", true, "Set to false to silence the wheel and the editor.")
            .getBoolean();
        String key = config
            .get(
                "futura3d",
                "rouletteKey",
                "TAB",
                "With the wheel open, this key closes it and opens 3D Futura Engine's emote roulette (the YSM model's "
                    + "own emotes). An LWJGL key name (TAB, LCONTROL, LMENU, R...); NONE turns it off. Does nothing "
                    + "without 3D Futura Engine.")
            .getString();
        ysmRouletteKey = keyByName(key, Keyboard.KEY_TAB);
        futuraRouletteMoved = config
            .get(
                "futura3d",
                "rouletteUnboundFromZ",
                false,
                "Set by the mod once it has taken Z away from 3D Futura Engine's roulette key (both mods had it). "
                    + "While true it never does it again, so binding the roulette back in Controls sticks.")
            .getBoolean();
        if (config.hasChanged()) config.save();
    }

    static int keyByName(String name, int fallback) {
        if (name == null) return fallback;
        String n = name.trim()
            .toUpperCase(java.util.Locale.ROOT);
        if (n.isEmpty() || n.equals("NONE")) return Keyboard.KEY_NONE;
        int code = Keyboard.getKeyIndex(n);
        return code == Keyboard.KEY_NONE ? fallback : code;
    }

    /** The key that switches from the wheel to 3D Futura Engine's roulette, or {@code KEY_NONE}. */
    public static int ysmRouletteKey() {
        return ysmRouletteKey;
    }

    /** Whether Z was already taken from 3D Futura Engine's roulette once. */
    public static boolean futuraRouletteMoved() {
        return futuraRouletteMoved;
    }

    public static void markFuturaRouletteMoved() {
        futuraRouletteMoved = true;
        if (config == null) return;
        config.get("futura3d", "rouletteUnboundFromZ", false)
            .set(true);
        config.save();
    }

    /** A copy of the wheel, for the editor to change. */
    public static WheelLayout wheel() {
        return wheel.copy();
    }

    /** The emote wheel's size, 1 being the default. */
    public static double wheelScale() {
        return wheelScale;
    }

    /** Volume of the interface sounds, 0 to 1. */
    public static float soundVolume() {
        return soundVolume;
    }

    /** Whether the interface makes sounds at all. */
    public static boolean soundEnabled() {
        return soundEnabled;
    }

    public static void save(WheelLayout layout) {
        wheel = layout.copy();
        if (config == null) return;
        slots().set(wheel.toConfig());
        config.save();
    }

    private static Property slots() {
        return config.get(
            "wheel",
            "slots",
            WheelLayout.DEFAULT,
            "Emote ids on the wheel, from the top slot clockwise; empty for an empty slot. Edited in game with the "
                + "button in the middle of the wheel.");
    }
}
