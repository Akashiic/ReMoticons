package com.akashic.remoticons.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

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
