package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

final class DeniaAfterimageRenderer extends GeoEntityRenderer<DeniaEntity> {
    private static final float SCALE = 0.65F;
    private final DeniaAfterimageModel afterimageModel;

    DeniaAfterimageRenderer(EntityRendererProvider.Context context) {
        super(context, new DeniaAfterimageModel());
        this.afterimageModel = (DeniaAfterimageModel) this.getGeoModel();
        this.shadowRadius = 0.0F;
    }

    void copyCurrentPoseFrom(DeniaModel sourceModel, DeniaEntity entity) {
        this.afterimageModel.copyCurrentPoseFrom(sourceModel, entity);
    }

    void renderAfterimage(DeniaEntity entity, float entityYaw, float partialTick,
                          PoseStack poseStack, MultiBufferSource buffer) {
        poseStack.pushPose();
        poseStack.scale(SCALE, SCALE, SCALE);
        super.render(entity, entityYaw, partialTick, poseStack, buffer, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }

    @Override
    public boolean shouldShowName(DeniaEntity entity) {
        return false;
    }

    @Override
    protected float getDeathMaxRotation(DeniaEntity entity) {
        return 0.0F;
    }
}
