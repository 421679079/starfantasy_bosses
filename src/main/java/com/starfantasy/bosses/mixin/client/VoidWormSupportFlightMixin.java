package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.client.voidworm.VoidWormSupportClient;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class VoidWormSupportFlightMixin {
    @Inject(method="isFallFlying",at=@At("HEAD"),cancellable=true)
    private void starfantasy$supportGliding(CallbackInfoReturnable<Boolean> ci) {
        if(VoidWormSupportClient.flying((LivingEntity)(Object)this))ci.setReturnValue(true);
    }
    @Inject(method="getFallFlyingTicks",at=@At("HEAD"),cancellable=true)
    private void starfantasy$supportGlidePose(CallbackInfoReturnable<Integer> ci) {
        if(VoidWormSupportClient.flying((LivingEntity)(Object)this))ci.setReturnValue(20);
    }
}
