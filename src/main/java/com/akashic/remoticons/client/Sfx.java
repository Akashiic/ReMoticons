package com.akashic.remoticons.client;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.ITickableSound;
import net.minecraft.client.audio.PositionedSound;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.util.ResourceLocation;

/**
 * The sounds of the wheel and the editor ({@code assets/remoticons/sounds.json}; the files are the Horizonte set,
 * {@code art/sfx/horizonte}). Everything here is client-side: sounds are played where the player is, never sent.
 *
 * <p>
 * The files carry their own loudness, so they play at {@link WheelConfig#soundVolume()}; the game's Master and Players
 * sliders apply on top ({@code "category": "player"}). The wheel's slots each ring their own note, in two takes that
 * alternate; the editor's cards pick one of five touches, never the same twice in a row. A hover waits out a short
 * cooldown (the last slot the cursor rests on still sounds), at most three hover sounds ring at once, and the same
 * event is never started twice within a few milliseconds.
 *
 * <p>
 * The opening sounds have long tails. When the screen they opened ends (an emote is used, the wheel closes, the editor
 * opens, saves or cancels), what is left of them fades out in a few ticks instead of ringing under the next sound.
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
    /** A fading sound's volume is multiplied by this each tick; after {@link #FADE_TICKS} ticks it stops (-31 dB). */
    static final float FADE_STEP = 0.55F;
    static final int FADE_TICKS = 6;

    private static final Random RANDOM = new Random();
    private static final Map<String, Long> lastStart = new HashMap<>();
    private static final ArrayDeque<ISound> hoverVoices = new ArrayDeque<>();
    private static final boolean[] slotTake = new boolean[SLOTS];
    private static long lastWheelHover = Long.MIN_VALUE / 2, lastEditorHover = Long.MIN_VALUE / 2;
    private static int pendingSlot = -1;
    private static int lastEditorVariant = -1;
    private static ISound wheelOpen, editorOpen;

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
        fadeBefore(event);
        ISound s = new UiSound(new ResourceLocation("remoticons", event), WheelConfig.soundVolume());
        handler().playSound(s);
        if (WHEEL_OPEN.equals(event)) wheelOpen = s;
        else if (EDITOR_OPEN.equals(event)) editorOpen = s;
        return s;
    }

    /** The end of the wheel or of the editor lets the tail of the sound that opened it fade out. */
    private static void fadeBefore(String event) {
        if (EMOTE_USE.equals(event) || WHEEL_CLOSE.equals(event) || EDITOR_OPEN.equals(event)) {
            fadeOut(wheelOpen);
            wheelOpen = null;
        } else if (EDITOR_SAVE.equals(event) || EDITOR_CANCEL.equals(event)) {
            fadeOut(editorOpen);
            editorOpen = null;
        }
    }

    /** Fades a sound out over a few ticks if it still plays. */
    public static void fadeOut(ISound s) {
        if (s instanceof UiSound && handler().isSoundPlaying(s)) ((UiSound) s).fading = true;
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
    private static final class UiSound extends PositionedSound implements ITickableSound {

        boolean fading;
        private int fadeTicks;

        UiSound(ResourceLocation location, float volume) {
            super(location);
            this.volume = volume;
            this.field_147663_c = 1F;
            this.field_147666_i = ISound.AttenuationType.NONE;
        }

        /** Called by the sound manager each client tick while the sound plays. */
        @Override
        public void update() {
            if (!fading) return;
            volume *= FADE_STEP;
            fadeTicks++;
        }

        @Override
        public boolean isDonePlaying() {
            return fadeTicks >= FADE_TICKS;
        }
    }
}
