package com.starfantasy.bosses.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.client.polearm.PolearmAnimation;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntityRenderer.class)
public abstract class SpearDashBodyRotationMixin {
    @ModifyVariable(method = "setupRotations", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float starfantasy$dashBodyYaw(float original, LivingEntity entity, PoseStack poses,
                                         float age, float yaw, float partial) {
        if (!(entity instanceof Player player)) return original;
        Float facing = PolearmAnimation.dashYaw(player);
        return facing != null ? facing : original;
    }
}
