package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.entity.denia.DeniaMiniBlackHoleProjectileEntity;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyStarArrowVisualRenderer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class DeniaMiniBlackHoleProjectileRenderer
        extends EntityRenderer<DeniaMiniBlackHoleProjectileEntity> {
    public DeniaMiniBlackHoleProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(DeniaMiniBlackHoleProjectileEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (StarFantasyShaderCompat.isRenderingShaderShadowPass()) {
            return;
        }

        float alpha = entity.visualAlpha(partialTick);
        if (alpha <= 0.002F) {
            return;
        }

        List<Vec3> trail = new ArrayList<>(entity.starFantasyStarArrowTrailCount());
        for (int i = 0; i < entity.starFantasyStarArrowTrailCount(); i++) {
            trail.add(entity.starFantasyStarArrowTrailPoint(i));
        }
        Vec3 renderPosition = entity.getPosition(partialTick);
        poseStack.pushPose();
        poseStack.translate(-renderPosition.x, -renderPosition.y, -renderPosition.z);
        int color = DeniaMiniBlackHoleProjectileEntity.TRAIL_COLOR;
        StarFantasyStarArrowVisualRenderer.renderWorldTrail(
                trail, poseStack, buffer,
                ((color >> 16) & 0xFF) / 255.0F,
                ((color >> 8) & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F,
                0.62F * alpha,
                1.04F);
        poseStack.popPose();

        poseStack.pushPose();
        DeniaBlackHoleRenderer.renderCore(
                entity.visualSeed(), entity.tickCount + partialTick,
                entity.visualScale(partialTick), alpha, poseStack, buffer);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(DeniaMiniBlackHoleProjectileEntity entity) {
        return StarFantasyStarArrowVisualRenderer.starTexture();
    }
}
