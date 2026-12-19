package com.akashic.remoticons.client;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import com.akashic.remoticons.emote.Emote;
import com.akashic.remoticons.emote.EmoteRegistry;
import com.akashic.remoticons.wheel.WheelLayout;

/** The player's wheel, kept in {@code config/remoticons.cfg} on the client. */
public final class WheelConfig {

    private static Configuration config;
    private static WheelLayout wheel = WheelLayout.defaults();
    private static float soundVolume = 1F;
    private static boolean soundEnabled = true;

    private WheelConfig() {}

    public static void load(File file) {
        config = new Configuration(file);
        Property p = slots();
        wheel = WheelLayout.fromConfig(p.getStringList(), knownIds());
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
        if (config.hasChanged()) config.save();
    }

    /** A copy of the wheel, for the editor to change. */
    public static WheelLayout wheel() {
        return wheel.copy();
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

    private static List<String> knownIds() {
        List<String> ids = new ArrayList<>();
        for (Emote e : EmoteRegistry.all()) ids.add(e.id());
        return ids;
    }
}
