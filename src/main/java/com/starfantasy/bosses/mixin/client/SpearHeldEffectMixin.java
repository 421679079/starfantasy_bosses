package com.starfantasy.bosses.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.client.polearm.SpearAttackEffects;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public abstract class SpearHeldEffectMixin {
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal = 0))
    private void starfantasy$plunge(ItemStack stack, ItemDisplayContext display, boolean leftHand,
            PoseStack pose, MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        SpearAttackEffects.renderHeld(stack, display, pose, model.isCustomRenderer());
    }
}
