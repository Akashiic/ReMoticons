package com.akashic.remoticons.client;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSound;
import net.minecraft.util.ResourceLocation;

/**
 * The interface's sounds ({@code assets/remoticons/sounds.json}). They are not placed in the world and play at the
 * volume given here, times {@link WheelConfig#soundVolume()} and the game's master volume. A missing sound only
 * logs a warning in the game.
 */
public final class Sfx {

    public static final String WHEEL_OPEN = "wheel.open";
    public static final String WHEEL_CLOSE = "wheel.close";
    public static final String WHEEL_HOVER = "wheel.hover";
    public static final String WHEEL_CENTER = "wheel.center";
    public static final String WHEEL_USE = "wheel.use";
    public static final String EDITOR_OPEN = "editor.open";
    public static final String EDITOR_CLOSE = "editor.close";
    public static final String EDITOR_HOVER = "editor.hover";
    public static final String EDITOR_PICK = "editor.pick";
    public static final String EDITOR_DROP = "editor.drop";
    public static final String EDITOR_REMOVE = "editor.remove";
    public static final String EDITOR_SAVE = "editor.save";

    /** Semitones of a major pentatonic scale: the wheel's slots ring up it, from the top slot clockwise. */
    private static final int[] PENTATONIC = { 0, 2, 4, 7, 9, 12, 14, 16 };

    private static final Random RANDOM = new Random();

    private Sfx() {}

    /** Plays a sound at a volume and a pitch (0.5 to 2, as the sound system allows). */
    public static void play(String event, float volume, float pitch) {
        float v = volume * WheelConfig.soundVolume();
        if (v <= 0) return;
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(new UiSound(new ResourceLocation("remoticons", event), v, pitch));
    }

    /** Plays a sound with its pitch moved at random by up to {@code spread} either way, so repeats don't drone. */
    public static void vary(String event, float volume, float pitch, float spread) {
        play(event, volume, pitch * (1 + (RANDOM.nextFloat() * 2 - 1) * spread));
    }

    /** Pitch of a wheel slot: a note of the pentatonic scale, so sweeping the wheel plays a run. */
    public static float slotPitch(int slot) {
        int step = PENTATONIC[Math.floorMod(slot, PENTATONIC.length)];
        return (float) (0.75 * Math.pow(2, step / 12.0));
    }

    /** A sound heard the same wherever the player stands. */
    private static final class UiSound extends PositionedSound {

        UiSound(ResourceLocation location, float volume, float pitch) {
            super(location);
            this.volume = volume;
            this.field_147663_c = pitch;
            this.field_147666_i = ISound.AttenuationType.NONE;
        }
    }
}
