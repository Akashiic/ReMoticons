package com.akashic.remoticons.client.engine;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

import com.akashic.remoticons.body.Bone;
import com.akashic.remoticons.body.EyeShift;
import com.akashic.remoticons.engine.Animation;
import com.akashic.remoticons.engine.EmoteDef;

/**
 * The camera follows the body of the player it looks from: when his emote lowers or moves him (sitting, kneeling,
 * bowing), his eyes go where the emote puts his head ({@link EyeShift}), in first and third person alike. Only the
 * emote's own motion counts: the shift is the eyes at the frame's weight less the eyes at weight 0, so a player held in
 * an interaction's spot gets no jump. A carry is left to {@link Carry} (the one carried rides, his camera is his
 * mount's). Client thread, inside {@code EntityRenderer.orientCamera}.
 */
public final class EmoteCamera {

    private EmoteCamera() {}

    /** How far (blocks, x y z in the world) to move the camera this frame, or null to leave it. */
    public static double[] shift(float partial) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityLivingBase view = mc.renderViewEntity;
        if (!(view instanceof EntityPlayer) || view.isPlayerSleeping()) return null;
        ClientEngine engine = ClientEngine.INSTANCE;
        Playing pl = engine.playing(view.getEntityId());
        if (pl == null) return null;
        EmoteDef def = engine.def(pl.emote);
        if (def == null || def.carry()) return null;
        Animation a = pl.animation(def);
        if (a == null) return null;
        double now = engine.now(partial);
        float w = pl.weight(def, now);
        if (w <= 0) return null;
        float t = pl.time(def, now);
        boolean together = def.interaction();
        Animation role = def.animation(pl.role);
        float[] pos = a.rootOffset(t), rot = a.rootRotation(t);
        float[] pos0 = together ? role.rootOffset(0) : new float[3];
        float[] rot0 = together ? role.rootRotation(0) : new float[3];
        float[] body = a.sample(t)
            .rotation(Bone.BODY);
        float[] bodyW = body == null ? null : new float[3];
        for (int k = 0; k < 3; k++) {
            pos[k] = pos0[k] + (pos[k] - pos0[k]) * w;
            rot[k] = rot0[k] + (rot[k] - rot0[k]) * w;
            if (body != null) bodyW[k] = body[k] * w;
        }
        // the scene faces the emote's yaw (the session's in an interaction, EmoteRender.place); its anchor drops out,
        // since only the difference to weight 0 is kept
        float yaw = pl.yaw;
        double[] at = EyeShift.eyes(yaw, pos, rot, bodyW);
        double[] rest = EyeShift.eyes(yaw, pos0, rot0, null);
        double dx = at[0] - rest[0], dy = at[1] - rest[1], dz = at[2] - rest[2];
        if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) < 1e-4) return null;
        return new double[] { dx, dy, dz };
    }
}
