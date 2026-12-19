package com.akashic.remoticons.mixin.mixins.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.remoticons.body.BipedSolver;
import com.akashic.remoticons.client.engine.EmoteRender;

/**
 * Emotes on the vanilla player (the "R6"): after vanilla posed the biped, the emote's frame of this player (taken in
 * {@code RenderPlayerEvent.Pre} by {@link EmoteRender}) poses its six parts through {@link BipedSolver}. The armour's
 * bipeds are posed by the same method, so the armour follows.
 * <p>
 * Vanilla never puts back the rotation points of the head (x, z), the body and the arms, and one model draws every
 * player: the points this mixin moved are saved and put back at the start of the next call, or a bent body would
 * turn again on every frame and other players would be drawn with this one's points.
 */
@Mixin(ModelBiped.class)
public abstract class ModelBipedEmoteMixin {

    @Unique
    private static final float HEAD_TURN = (float) Math.toRadians(75);

    /** The rotation points before this mixin moved them (head, body, arms, legs, headwear), or null. */
    @Unique
    private float[][] remoticons$moved;

    @Inject(method = "setRotationAngles", at = @At("HEAD"), require = 0)
    private void remoticons$restore(float limbSwing, float limbSwingAmount, float age, float yaw, float pitch,
        float scale, Entity entity, CallbackInfo ci) {
        float[][] saved = remoticons$moved;
        if (saved == null) return;
        remoticons$moved = null;
        ModelRenderer[] parts = remoticons$parts();
        for (int i = 0; i < parts.length; i++) {
            parts[i].rotationPointX = saved[i][0];
            parts[i].rotationPointY = saved[i][1];
            parts[i].rotationPointZ = saved[i][2];
        }
    }

    @Unique
    private ModelRenderer[] remoticons$parts() {
        ModelBiped m = (ModelBiped) (Object) this;
        return new ModelRenderer[] { m.bipedHead, m.bipedBody, m.bipedRightArm, m.bipedLeftArm, m.bipedRightLeg,
            m.bipedLeftLeg, m.bipedHeadwear };
    }

    @Inject(method = "setRotationAngles", at = @At("TAIL"), require = 0)
    private void remoticons$emote(float limbSwing, float limbSwingAmount, float age, float yaw, float pitch,
        float scale, Entity entity, CallbackInfo ci) {
        EmoteRender.Frame f = EmoteRender.frameOf(entity);
        if (f == null) return;
        ModelBiped m = (ModelBiped) (Object) this;
        ModelRenderer[] all = remoticons$parts();
        float[][] saved = new float[all.length][];
        for (int i = 0; i < all.length; i++) {
            saved[i] = new float[] { all[i].rotationPointX, all[i].rotationPointY, all[i].rotationPointZ };
        }
        remoticons$moved = saved;
        ModelRenderer[] parts = new ModelRenderer[BipedSolver.PARTS];
        System.arraycopy(all, 0, parts, 0, BipedSolver.PARTS);
        float[][] state = new float[BipedSolver.PARTS][];
        for (int i = 0; i < parts.length; i++) {
            ModelRenderer r = parts[i];
            state[i] = new float[] { r.rotationPointX, r.rotationPointY, r.rotationPointZ, r.rotateAngleX,
                r.rotateAngleY, r.rotateAngleZ };
        }
        // the body is held to the emote's way while the player looks around: the head turns no further than 75
        // degrees from it, as vanilla's body would follow
        state[BipedSolver.HEAD][4] = Math.max(-HEAD_TURN, Math.min(HEAD_TURN, state[BipedSolver.HEAD][4]));
        BipedSolver.solve(f.pose, f.weight, state);
        for (int i = 0; i < parts.length; i++) {
            ModelRenderer r = parts[i];
            float[] s = state[i];
            r.rotationPointX = s[0];
            r.rotationPointY = s[1];
            r.rotationPointZ = s[2];
            r.rotateAngleX = s[3];
            r.rotateAngleY = s[4];
            r.rotateAngleZ = s[5];
        }
        m.bipedHeadwear.rotationPointX = m.bipedHead.rotationPointX;
        m.bipedHeadwear.rotationPointY = m.bipedHead.rotationPointY;
        m.bipedHeadwear.rotationPointZ = m.bipedHead.rotationPointZ;
        m.bipedHeadwear.rotateAngleX = m.bipedHead.rotateAngleX;
        m.bipedHeadwear.rotateAngleY = m.bipedHead.rotateAngleY;
        m.bipedHeadwear.rotateAngleZ = m.bipedHead.rotateAngleZ;
    }
}
