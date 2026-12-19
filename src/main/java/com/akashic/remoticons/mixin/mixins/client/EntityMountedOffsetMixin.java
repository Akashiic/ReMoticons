package com.akashic.remoticons.mixin.mixins.client;

import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.akashic.remoticons.client.engine.Carry;

/**
 * A player who carries another in a carry emote does not lift him on top of his head as a ridden entity does: the one
 * carried rides him, and his camera is put about where his head is drawn, low and in front, in the carrier's arms
 * ({@link Carry#mountedYOffset}, {@link Carry#placeRider}). Only in the client's world: the integrated server of
 * singleplayer and LAN runs the same class and keeps vanilla's spot, as a dedicated server does (nobody sees it: the
 * body is drawn in the arms by {@link Carry}).
 */
@Mixin(Entity.class)
public abstract class EntityMountedOffsetMixin {

    @Inject(method = "getMountedYOffset", at = @At("HEAD"), cancellable = true, require = 0)
    private void remoticons$carry(CallbackInfoReturnable<Double> cir) {
        double y = Carry.mountedYOffset((Entity) (Object) this);
        if (!Double.isNaN(y)) cir.setReturnValue(y);
    }

    @Inject(method = "updateRiderPosition", at = @At("HEAD"), cancellable = true, require = 0)
    private void remoticons$carryAhead(CallbackInfo ci) {
        if (Carry.placeRider((Entity) (Object) this)) ci.cancel();
    }
}
