package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.effect.OppressionMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class OppressionEffectRemovalMixin {
    @Inject(method="removeEffectNoUpdate",at=@At("HEAD"),cancellable=true)
    private void starfantasy$keepOppression(MobEffect effect,CallbackInfoReturnable<MobEffectInstance> ci) {
        if(OppressionMobEffect.protectsRemoval((LivingEntity)(Object)this,effect))ci.setReturnValue(null);
    }
}
