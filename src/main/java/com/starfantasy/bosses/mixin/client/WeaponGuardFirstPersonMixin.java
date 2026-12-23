package com.starfantasy.bosses.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.client.WeaponGuardItemPose;
import com.starfantasy.bosses.client.polearm.PolearmFirstPerson;
import com.starfantasy.bosses.client.polearm.PolearmCameraTracks;
import com.starfantasy.bosses.client.StaffCastVisual;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.starfantasy.bosses.client.StarsteelSlamPose;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class WeaponGuardFirstPersonMixin {
    @Unique private PoseStack.Pose starfantasy$handCamera;

    @Redirect(method = "renderItem", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderStatic(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;III)V"))
    private void starfantasy$renderCastingItem(ItemRenderer renderer, LivingEntity player, ItemStack stack,
            ItemDisplayContext display, boolean left, PoseStack poses, MultiBufferSource buffers, Level level, int light, int overlay, int seed) {
        StaffCastVisual.renderHeld(renderer, player, stack, display, left, poses, buffers, level, light, overlay, seed);
    }

    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER))
    private void starfantasy$guardHand(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
            float swing, ItemStack stack, float equip, PoseStack poses, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (hand == InteractionHand.MAIN_HAND && !PolearmFirstPerson.apply(player, stack, poses, partial)) {
            WeaponGuardItemPose.first(player, stack, poses, partial);
        }
    }

    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0))
    private void starfantasy$rememberCamera(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
            float swing, ItemStack stack, float equip, PoseStack poses, MultiBufferSource buffers, int light, CallbackInfo ci) {
        starfantasy$handCamera = poses.last();
    }

    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void starfantasy$itemGrip(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
            float swing, ItemStack stack, float equip, PoseStack poses, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (hand != InteractionHand.MAIN_HAND) return;
        if (PolearmCameraTracks.apply(player, stack, partial, starfantasy$handCamera, poses)) return;
        WeaponGuardItemPose.alignFirstPersonLance(player, stack, poses, partial);
        if (!stack.is(player.getMainHandItem().getItem())) return;
        var slam = StarsteelSlamPose.sample(player, partial);
        if (slam != null) slam.applyFirstPerson(poses, player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1);
    }
}
