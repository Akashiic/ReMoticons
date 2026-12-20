package com.akashic.remoticons.mixin.mixins.client;

import net.minecraft.client.renderer.EntityRenderer;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.remoticons.client.engine.EmoteCamera;

/**
 * The camera follows the emote's body ({@link EmoteCamera}): at the end of {@code orientCamera} the view is already
 * turned and set at the eyes, and what is left is in the world's axes, so moving the world by minus the shift moves the
 * eyes by the shift, in first and third person.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererCameraMixin {

    @Inject(method = "orientCamera", at = @At("TAIL"), require = 0)
    private void remoticons$followBody(float partial, CallbackInfo ci) {
        double[] d = EmoteCamera.shift(partial);
        if (d != null) GL11.glTranslated(-d[0], -d[1], -d[2]);
    }
}
