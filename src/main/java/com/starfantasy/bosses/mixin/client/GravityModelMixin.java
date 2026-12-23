package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.gravity.GravityState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class GravityModelMixin {
    @Inject(method = "isEntityUpsideDown", at = @At("HEAD"), cancellable = true)
    private static void starfantasy$upsideDown(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (GravityState.inverted(entity)) cir.setReturnValue(true);
    }
}
