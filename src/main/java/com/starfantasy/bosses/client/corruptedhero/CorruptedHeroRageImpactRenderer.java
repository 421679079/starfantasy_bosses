package com.starfantasy.bosses.client.corruptedhero;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroRageImpactEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CorruptedHeroRageImpactRenderer extends GeoEntityRenderer<CorruptedHeroRageImpactEntity> {
    public CorruptedHeroRageImpactRenderer(EntityRendererProvider.Context context) {
        super(context, new CorruptedHeroRageImpactModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(CorruptedHeroRageImpactEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float yaw = entity.syncedYaw();
        entity.setYRot(yaw);
        entity.yRotO = yaw;
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public void preRender(PoseStack poseStack, CorruptedHeroRageImpactEntity animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight,
                packedOverlay, red, green, blue, alpha);
        poseStack.scale(animatable.visualScale(), animatable.visualScale(), animatable.visualLengthScale());
    }

    @Override
    protected void applyRotations(CorruptedHeroRageImpactEntity entity, PoseStack poseStack, float ageInTicks,
                                  float rotationYaw, float partialTick) {
        super.applyRotations(entity, poseStack, ageInTicks, entity.syncedYaw(), partialTick);
    }

    @Override
    protected float getDeathMaxRotation(CorruptedHeroRageImpactEntity entity) {
        return 0.0F;
    }
}
