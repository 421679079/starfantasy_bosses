package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import software.bernie.geckolib.cache.object.GeoBone;
import com.starfantasy.bosses.entity.denia.DeniaIllusionEntity;
import com.starfantasy.library.vfx.client.afterimage.TintedMultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class DeniaIllusionRenderer extends GeoEntityRenderer<DeniaIllusionEntity> {
    private static final float LONG_HAND_SCALE = 1.0F;
    private static final float SLAM_SCALE = 0.65F;

    public DeniaIllusionRenderer(EntityRendererProvider.Context context) {
        super(context, new DeniaIllusionModel());
        this.shadowRadius = 0.0F;
        this.addRenderLayer(new DeniaHaloGlowLayer<>(this));
        this.addRenderLayer(new DeniaBubbleLayer<>(this));
    }

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer vertexConsumer,
                                  int packedLight, int packedOverlay,
                                  float red, float green, float blue, float alpha) {
        if (bone.getName().startsWith("ysmGlow_Halo") || "Bubble".equals(bone.getName())) return;
        super.renderCubesOfBone(poseStack, bone, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    @Override
    public void render(DeniaIllusionEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float alpha = entity.renderAlpha(partialTick);
        if (alpha <= 0.01F) {
            return;
        }

        MultiBufferSource tintedBuffer = new TintedMultiBufferSource(buffer, 0.72F, 0.78F, 1.0F, alpha);
        float yaw = entity.syncedYaw();
        entity.setYRot(yaw);
        entity.yRotO = yaw;
        poseStack.pushPose();
        float scale = entity.usesSlamAnimation() ? SLAM_SCALE : LONG_HAND_SCALE;
        poseStack.scale(scale, scale, scale);
        super.render(entity, yaw, partialTick, poseStack, tintedBuffer, packedLight);
        poseStack.popPose();
    }

    @Override
    protected void applyRotations(DeniaIllusionEntity entity, PoseStack poseStack, float ageInTicks,
                                  float rotationYaw, float partialTick) {
        super.applyRotations(entity, poseStack, ageInTicks, entity.syncedYaw(), partialTick);
    }

    @Override
    protected float getDeathMaxRotation(DeniaIllusionEntity entity) {
        return 0.0F;
    }
}
