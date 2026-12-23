package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.library.vfx.client.StarFantasyDeferredWorldRenderer;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossFallingBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class MirrorBossFallingBlockRenderer extends EntityRenderer<MirrorBossFallingBlockEntity> {
    public MirrorBossFallingBlockRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(MirrorBossFallingBlockEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        if (StarFantasyDeferredWorldRenderer.deferEffect(poseStack,(restored,out) ->
                render(entity,entityYaw,partialTick,restored,out,packedLight))) return;
        int lifetime = Math.max(1, entity.getLifetime());
        float age = entity.tickCount + partialTick;
        float progress = Mth.clamp(age / lifetime, 0.0F, 1.0F);
        float lift = Mth.sin(progress * (float) Math.PI) * entity.getBounce();
        float spreadProgress = 1.0F - (float) Math.pow(1.0F - progress, 2.4F);
        float spinProgress = Mth.sin(progress * (float) Math.PI);

        poseStack.pushPose();
        poseStack.translate(entity.getDriftX() * spreadProgress, lift, entity.getDriftZ() * spreadProgress);
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getRotationX() * spinProgress));
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getRotationY() * spinProgress));
        poseStack.mulPose(Axis.ZP.rotationDegrees(entity.getRotationZ() * spinProgress));
        poseStack.translate(-0.5D, -0.5D, -0.5D);
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        dispatcher.renderSingleBlock(entity.getBlockState(), poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorBossFallingBlockEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
