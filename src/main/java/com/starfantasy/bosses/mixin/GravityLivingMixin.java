package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.gravity.GravityState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class GravityLivingMixin {
    @Inject(method = "jumpFromGround", at = @At("RETURN"))
    private void starfantasy$jumpAwayFromCeiling(CallbackInfo ci) {
        LivingEntity self = (LivingEntity)(Object)this;
        if (GravityState.inverted(self)) self.setDeltaMovement(self.getDeltaMovement().multiply(1, -1, 1));
    }
    @ModifyVariable(method = "travel", at = @At("HEAD"), argsOnly = true)
    private Vec3 starfantasy$invertedStrafe(Vec3 input) {
        return (Object)this instanceof Player player && GravityState.inverted(player) ? input.multiply(-1, 1, 1) : input;
    }
}
