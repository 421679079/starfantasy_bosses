package com.starfantasy.mirrorboss.client.blade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class MirrorBladeItemRenderer extends BlockEntityWithoutLevelRenderer {
    public MirrorBladeItemRenderer() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }
    @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                      MultiBufferSource buffer, int light, int overlay) {
        if (context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) return;
        pose.pushPose(); pose.translate(0.5,0.5,0.5); pose.mulPose(Axis.ZP.rotationDegrees(-45)); pose.scale(0.003F,0.003F,0.003F);
        MirrorBladeAssets.draw(pose,buffer,light,"blade");
        MirrorBladeAssets.draw(pose,buffer,light,"sheath"); pose.popPose();
    }
}
