package com.akashic.remoticons.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;

import com.akashic.remoticons.body.Pose;
import com.akashic.remoticons.body.Retarget;

/**
 * Talks to 3D Futura Engine ({@code futura3d}, the Yes Steve Model port) when it is installed, by reflection, so
 * ReMoticons neither needs it to build nor to run. Through it an emote moves a player drawn with a YSM model: the
 * pose goes to {@code FuturaModels.setBonePose} (API 6) under the model's bone names ({@link Retarget#toYsm}).
 *
 * <p>
 * Client thread only. Call {@link #pose} every frame of the emote before the player is drawn
 * ({@code RenderPlayerEvent.Pre}); futura3d lets a pose lapse within a quarter of a second, so stopping the calls ends
 * the emote on the model. Nothing calls it yet: playing emotes is the next stage. In game, to be checked.
 */
public final class FuturaBridge {

    /** The first API with {@code setBonePose}. */
    public static final int MIN_API = 6;

    private static final MethodHandle IS_MODELLED;
    private static final MethodHandle SET_BONE_POSE;
    private static final int API;

    /** The first API with {@code setCarryOn} (Carry On's carrying, as YSM 1.20 plays it). */
    public static final int CARRY_API = 9;
    private static final MethodHandle SET_CARRY_ON;
    /** futura3d's {@code CARRY_ON_RIDER}: up and forward from the carrier's feet, in blocks; null without it. */
    private static final float[] CARRY_ON_RIDER;

    static {
        MethodHandle carry = null;
        float[] rider = null;
        try {
            Class<?> c = Class.forName("com.akashic.futura.api.FuturaModels");
            if (c.getField("API_VERSION")
                .getInt(null) >= CARRY_API) {
                carry = MethodHandles.publicLookup()
                    .findStatic(
                        c,
                        "setCarryOn",
                        MethodType.methodType(boolean.class, EntityPlayer.class, String.class));
                rider = ((float[]) c.getField("CARRY_ON_RIDER")
                    .get(null)).clone();
            }
        } catch (Throwable absent) {
            carry = null;
            rider = null;
        }
        SET_CARRY_ON = rider != null && rider.length >= 2 ? carry : null;
        CARRY_ON_RIDER = SET_CARRY_ON == null ? null : rider;
    }

    static {
        MethodHandle modelled = null, bonePose = null;
        int api = 0;
        try {
            Class<?> c = Class.forName("com.akashic.futura.api.FuturaModels");
            api = c.getField("API_VERSION")
                .getInt(null);
            if (api >= MIN_API) {
                MethodHandles.Lookup l = MethodHandles.publicLookup();
                modelled = l.findStatic(c, "isModelled", MethodType.methodType(boolean.class, EntityPlayer.class));
                bonePose = l.findStatic(
                    c,
                    "setBonePose",
                    MethodType
                        .methodType(boolean.class, EntityPlayer.class, String[].class, float[].class, float.class));
            }
        } catch (Throwable absent) {
            modelled = null;
            bonePose = null;
        }
        IS_MODELLED = modelled;
        SET_BONE_POSE = bonePose;
        API = SET_BONE_POSE == null ? 0 : api;
    }

    private FuturaBridge() {}

    // futura3d's emote roulette (the YSM model's own emotes). It has no public API for it, so its client classes are
    // reached by name, as its EmoteKeys does: PlayerModels.INSTANCE.active(), LocalEmotes.INSTANCE.menu(),
    // RouletteMenu.isEmpty(), new AnimationRouletteScreen(menu), EmoteKeys.ROULETTE. Any of them missing (another
    // futura3d version) and the roulette is simply not offered.
    private static final Object MODELS, EMOTES;
    private static final MethodHandle ACTIVE, MENU, MENU_EMPTY, ROULETTE_SCREEN;
    private static final KeyBinding ROULETTE_KEY;

    static {
        Object models = null, emotes = null;
        MethodHandle active = null, menu = null, empty = null, screen = null;
        KeyBinding key = null;
        try {
            MethodHandles.Lookup l = MethodHandles.publicLookup();
            Class<?> pm = Class.forName("com.akashic.futura.client.PlayerModels");
            Class<?> le = Class.forName("com.akashic.futura.client.LocalEmotes");
            Class<?> rm = Class.forName("com.akashic.futura.emote.RouletteMenu");
            Class<?> rs = Class.forName("com.akashic.futura.client.gui.AnimationRouletteScreen");
            models = pm.getField("INSTANCE")
                .get(null);
            emotes = le.getField("INSTANCE")
                .get(null);
            active = l.findVirtual(pm, "active", MethodType.methodType(boolean.class));
            menu = l.findVirtual(le, "menu", MethodType.methodType(rm));
            empty = l.findVirtual(rm, "isEmpty", MethodType.methodType(boolean.class));
            screen = l.findConstructor(rs, MethodType.methodType(void.class, rm));
            key = (KeyBinding) Class.forName("com.akashic.futura.client.EmoteKeys")
                .getField("ROULETTE")
                .get(null);
        } catch (Throwable absent) {
            models = null;
        }
        boolean ok = models != null && emotes != null && screen != null && key != null;
        MODELS = ok ? models : null;
        EMOTES = ok ? emotes : null;
        ACTIVE = ok ? active : null;
        MENU = ok ? menu : null;
        MENU_EMPTY = ok ? empty : null;
        ROULETTE_SCREEN = ok ? screen : null;
        ROULETTE_KEY = ok ? key : null;
    }

    /** futura3d's roulette, if the local player has a model with emotes; null otherwise. */
    private static Object rouletteMenu() {
        if (ROULETTE_SCREEN == null) return null;
        try {
            if (!(boolean) ACTIVE.invoke(MODELS)) return null;
            Object menu = MENU.invoke(EMOTES);
            return menu == null || (boolean) MENU_EMPTY.invoke(menu) ? null : menu;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Whether futura3d's emote roulette can be opened now (a model with emotes on the local player). */
    public static boolean hasRoulette() {
        return rouletteMenu() != null;
    }

    /** Opens futura3d's emote roulette in place of the current screen; false when there is none to open. */
    public static boolean openRoulette() {
        Object menu = rouletteMenu();
        if (menu == null) return false;
        try {
            Minecraft.getMinecraft()
                .displayGuiScreen((GuiScreen) ROULETTE_SCREEN.invoke(menu));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * futura3d opens its roulette on Z too, and in 1.7.10 a key works only one binding: the wheel keeps Z. Run once
     * the game's options are loaded; it unbinds futura3d's roulette key when it is on the wheel's key, saves the
     * options, and is never done again (so a player who binds the roulette back keeps it).
     */
    public static void takeZFromRoulette(KeyBinding wheel) {
        if (ROULETTE_KEY == null || WheelConfig.futuraRouletteMoved()) return;
        if (ROULETTE_KEY.getKeyCode() == wheel.getKeyCode() && wheel.getKeyCode() != 0) {
            ROULETTE_KEY.setKeyCode(0);
            KeyBinding.resetKeyBindingArrayAndHash();
            Minecraft.getMinecraft().gameSettings.saveOptions();
        }
        WheelConfig.markFuturaRouletteMoved();
    }

    /** Whether futura3d is installed with an API that can pose bones. */
    public static boolean available() {
        return SET_BONE_POSE != null;
    }

    /** futura3d's API version, or 0 when it is missing or too old. */
    public static int apiVersion() {
        return API;
    }

    /** Whether futura3d draws this player with a model (and not as the vanilla biped). */
    public static boolean isModelled(EntityPlayer player) {
        if (IS_MODELLED == null || player == null) return false;
        try {
            return (boolean) IS_MODELLED.invokeExact(player);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Poses the player's model for this frame. {@code weight} blends from the model's own animation (0) to the emote
     * (1), for the 0.15 s ease in and out.
     *
     * @return false when futura3d is missing or refused the pose
     */
    public static boolean pose(EntityPlayer player, Pose pose, float weight) {
        if (SET_BONE_POSE == null || player == null || pose == null) return false;
        Retarget.Ysm y = Retarget.toYsm(pose);
        try {
            return (boolean) SET_BONE_POSE.invokeExact(player, y.bones, y.degrees, weight);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Takes back a pose given with {@link #pose} (futura3d clears it on an empty bone list). */
    public static void clearPose(EntityPlayer player) {
        if (SET_BONE_POSE == null || player == null) return;
        try {
            boolean ignored = (boolean) SET_BONE_POSE.invokeExact(player, new String[0], new float[0], 0f);
        } catch (Throwable ignored) {}
    }

    /** Whether futura3d plays Carry On's carrying ({@link #setCarryOn}). */
    public static boolean carriesOn() {
        return SET_CARRY_ON != null;
    }

    /**
     * Carry On's carrying on the player's model, as YSM 1.20 plays it: {@code "player"} carries a player (the model's
     * {@code carryon:player}), {@code "princess"} is carried ({@code carryon:princess}), null stops. It stays until
     * changed, whatever the model.
     */
    public static boolean setCarryOn(EntityPlayer player, String type) {
        if (SET_CARRY_ON == null || player == null) return false;
        try {
            return (boolean) SET_CARRY_ON.invokeExact(player, type);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Where a model carried with {@code carryon:princess} is drawn from the carrier's feet: {up, forward} in blocks,
     * facing the carrier's body. Null without {@link #carriesOn()}.
     */
    public static float[] carryOnRider() {
        return CARRY_ON_RIDER == null ? null : CARRY_ON_RIDER.clone();
    }

    /** Ends the emote on the model at once, without waiting for the pose to lapse. */
    public static void clear(EntityPlayer player) {
        if (SET_BONE_POSE == null || player == null) return;
        try {
            boolean ignored = (boolean) SET_BONE_POSE.invokeExact(player, (String[]) null, (float[]) null, 0f);
        } catch (Throwable t) {
            // nothing to undo
        }
    }
}
