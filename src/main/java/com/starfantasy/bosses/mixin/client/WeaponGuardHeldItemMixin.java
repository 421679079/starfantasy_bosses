package com.starfantasy.bosses.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.client.WeaponGuardItemPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class WeaponGuardHeldItemMixin {
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/ArmedModel;translateToHand(Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
            shift = At.Shift.AFTER))
    private void starfantasy$guardItem(LivingEntity player, ItemStack stack, ItemDisplayContext display, HumanoidArm hand,
            PoseStack poses, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (((ItemInHandLayer<?,?>)(Object)this).getParentModel() instanceof PlayerModel<?> model) {
            var arm = hand == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
            WeaponGuardItemPose.third(player, hand, arm, poses, Minecraft.getInstance().getFrameTime());
        }
    }

}
