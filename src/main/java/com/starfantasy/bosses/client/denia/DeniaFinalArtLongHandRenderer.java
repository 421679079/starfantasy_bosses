package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.entity.denia.DeniaFinalArtLongHandEntity;
import com.starfantasy.bosses.entity.denia.DeniaMiniBlackHoleProjectileEntity;
import com.starfantasy.library.vfx.client.afterimage.TintedMultiBufferSource;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyStarArrowVisualRenderer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class DeniaFinalArtLongHandRenderer extends GeoEntityRenderer<DeniaFinalArtLongHandEntity> {
    private static final float TRAIL_WIDTH = 2.08F;

    public DeniaFinalArtLongHandRenderer(EntityRendererProvider.Context context) {
        super(context, new DeniaFinalArtLongHandModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(DeniaFinalArtLongHandEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float alpha = entity.renderAlpha(partialTick);
        if (alpha <= 0.01F) {
            return;
        }
        if (!StarFantasyShaderCompat.isRenderingShaderShadowPass()) {
            List<Vec3> trail = new ArrayList<>(entity.visualTrailPointCount());
            for (int index = 0; index < entity.visualTrailPointCount(); index++) {
                trail.add(entity.visualTrailPoint(index));
            }
            Vec3 renderPosition = entity.getPosition(partialTick);
            int color = DeniaMiniBlackHoleProjectileEntity.TRAIL_COLOR;
            poseStack.pushPose();
            poseStack.translate(-renderPosition.x, -renderPosition.y, -renderPosition.z);
            StarFantasyStarArrowVisualRenderer.renderWorldTrail(
                    trail, poseStack, buffer,
                    ((color >> 16) & 0xFF) / 255.0F,
                    ((color >> 8) & 0xFF) / 255.0F,
                    (color & 0xFF) / 255.0F,
                    0.62F * Mth.clamp(alpha / 0.55F, 0.0F, 1.0F),
                    TRAIL_WIDTH);
            poseStack.popPose();
        }
        MultiBufferSource tintedBuffer = new TintedMultiBufferSource(
                buffer, 0.72F, 0.78F, 1.0F, alpha);
        float yaw = entity.syncedYaw();
        entity.setYRot(yaw);
        entity.yRotO = yaw;
        poseStack.pushPose();
        poseStack.scale(0.75F, 0.75F, 0.75F);
        super.render(entity, yaw, partialTick, poseStack, tintedBuffer, packedLight);
        poseStack.popPose();
    }

    @Override
    public boolean shouldRender(DeniaFinalArtLongHandEntity entity, Frustum frustum,
                                double cameraX, double cameraY, double cameraZ) {
        return entity.shouldRenderAtSqrDistance(entity.distanceToSqr(cameraX, cameraY, cameraZ));
    }

    @Override
    protected void applyRotations(DeniaFinalArtLongHandEntity entity, PoseStack poseStack,
                                  float ageInTicks, float rotationYaw, float partialTick) {
        super.applyRotations(entity, poseStack, ageInTicks, entity.syncedYaw(), partialTick);
    }

    @Override
    protected float getDeathMaxRotation(DeniaFinalArtLongHandEntity entity) {
        return 0.0F;
    }
}
