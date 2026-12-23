package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.client.WeaponGuardModelPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class WeaponGuardPlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void starfantasy$restoreGuardPose(LivingEntity player, float swing, float speed, float age,
                                               float yaw, float pitch, CallbackInfo ci) {
        WeaponGuardModelPose.restore((PlayerModel<?>)(Object)this);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("RETURN"))
    private void starfantasy$applyGuardPose(LivingEntity player, float swing, float speed, float age,
                                             float yaw, float pitch, CallbackInfo ci) {
        WeaponGuardModelPose.apply((PlayerModel<?>)(Object)this, player, speed, Minecraft.getInstance().getFrameTime());
    }
}
