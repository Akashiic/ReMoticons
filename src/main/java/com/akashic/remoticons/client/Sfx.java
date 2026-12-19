package com.akashic.remoticons.client;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSound;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.util.ResourceLocation;

/**
 * The Eclipse sound set of the wheel and the editor ({@code assets/remoticons/sounds.json}, made offline by
 * {@code art/sfx/eclipse}). Everything here is client-side: sounds are played where the player is, never sent.
 *
 * <p>
 * The files carry their own loudness, so they play at {@link WheelConfig#soundVolume()}; the game's Master and Players
 * sliders apply on top ({@code "category": "player"}). The wheel's slots each ring their own note, in two takes that
 * alternate; the editor's cards pick one of five touches, never the same twice in a row. A hover waits out a short
 * cooldown (the last slot the cursor rests on still sounds), at most three hover sounds ring at once, and the same
 * event is never started twice within a few milliseconds.
 */
public final class Sfx {

    public static final String WHEEL_OPEN = "eclipse.wheel_open";
    public static final String WHEEL_CLOSE = "eclipse.wheel_close";
    public static final String CENTER_HOVER = "eclipse.center_hover";
    public static final String EMOTE_USE = "eclipse.emote_use";
    public static final String EDITOR_OPEN = "eclipse.editor_open";
    public static final String EDITOR_PICKUP = "eclipse.editor_pickup";
    public static final String EDITOR_DROP = "eclipse.editor_drop";
    public static final String EDITOR_REMOVE = "eclipse.editor_remove";
    public static final String EDITOR_SAVE = "eclipse.editor_save";
    public static final String EDITOR_CANCEL = "eclipse.editor_cancel";
    public static final String EDITOR_INVALID = "eclipse.editor_invalid";

    static final int SLOTS = 8;
    static final int EDITOR_HOVERS = 5;
    /** The wheel's hover: shortest gap between two, in milliseconds. */
    static final long WHEEL_HOVER_GAP = 55;
    static final long EDITOR_HOVER_GAP = 45;
    /** The same event started again this soon is a duplicate. */
    static final long DUPLICATE_GAP = 30;
    static final int HOVER_VOICES = 3;

    private static final Random RANDOM = new Random();
    private static final Map<String, Long> lastStart = new HashMap<>();
    private static final ArrayDeque<ISound> hoverVoices = new ArrayDeque<>();
    private static final boolean[] slotTake = new boolean[SLOTS];
    private static long lastWheelHover = Long.MIN_VALUE / 2, lastEditorHover = Long.MIN_VALUE / 2;
    private static int pendingSlot = -1;
    private static int lastEditorVariant = -1;

    static {
        for (int i = 0; i < SLOTS; i++) slotTake[i] = RANDOM.nextBoolean();
    }

    private Sfx() {}

    private static boolean on() {
        return WheelConfig.soundEnabled() && WheelConfig.soundVolume() > 0;
    }

    private static long now() {
        return Minecraft.getSystemTime();
    }

    /** Plays an event once (a repeat within {@link #DUPLICATE_GAP} ms is dropped); returns the sound, or null. */
    public static ISound play(String event) {
        if (!on()) return null;
        long t = now();
        Long last = lastStart.get(event);
        if (last != null && t - last < DUPLICATE_GAP) return null;
        lastStart.put(event, t);
        ISound s = new UiSound(new ResourceLocation("remoticons", event), WheelConfig.soundVolume());
        handler().playSound(s);
        return s;
    }

    /** The cursor came onto a slot of the wheel. Within the cooldown it is remembered and played by {@link #update}. */
    public static void wheelHover(int slot) {
        if (slot < 0 || slot >= SLOTS) return;
        if (now() - lastWheelHover < WHEEL_HOVER_GAP) {
            pendingSlot = slot;
            return;
        }
        ringSlot(slot);
    }

    /**
     * Called each frame with the slot under the cursor (or a negative value): plays a held-back hover if the cursor
     * is still on its slot once the cooldown is over. One comparison when nothing waits.
     */
    public static void update(int hoveredSlot) {
        if (pendingSlot < 0) return;
        if (pendingSlot != hoveredSlot) {
            pendingSlot = -1;
            return;
        }
        if (now() - lastWheelHover >= WHEEL_HOVER_GAP) ringSlot(pendingSlot);
    }

    private static void ringSlot(int slot) {
        pendingSlot = -1;
        lastWheelHover = now();
        slotTake[slot] = !slotTake[slot];
        voice(play("eclipse.wheel_hover." + slot + (slotTake[slot] ? ".a" : ".b")));
    }

    /** The mouse came onto a card or a button of the editor. */
    public static void editorHover() {
        long t = now();
        if (t - lastEditorHover < EDITOR_HOVER_GAP) return;
        lastEditorHover = t;
        int v = RANDOM.nextInt(EDITOR_HOVERS - 1);
        if (v >= lastEditorVariant && lastEditorVariant >= 0) v++;
        lastEditorVariant = v;
        voice(play("eclipse.editor_hover." + v));
    }

    /** Keeps at most {@link #HOVER_VOICES} hover sounds ringing; the oldest is let go. */
    private static void voice(ISound s) {
        if (s == null) return;
        hoverVoices.addLast(s);
        while (hoverVoices.size() > HOVER_VOICES) stop(hoverVoices.removeFirst());
    }

    /** Silences the hovers still ringing and forgets a waiting one: a bigger gesture (use, close, open) takes over. */
    public static void stopHovers() {
        pendingSlot = -1;
        while (!hoverVoices.isEmpty()) stop(hoverVoices.removeFirst());
    }

    /** Stops a sound if it still plays. */
    public static void stop(ISound s) {
        if (s == null) return;
        SoundHandler h = handler();
        if (h.isSoundPlaying(s)) h.stopSound(s);
    }

    private static SoundHandler handler() {
        return Minecraft.getMinecraft()
            .getSoundHandler();
    }

    /** A sound heard the same wherever the player stands, at the file's own loudness times the configured volume. */
    private static final class UiSound extends PositionedSound {

        UiSound(ResourceLocation location, float volume) {
            super(location);
            this.volume = volume;
            this.field_147663_c = 1F;
            this.field_147666_i = ISound.AttenuationType.NONE;
        }
    }
}
