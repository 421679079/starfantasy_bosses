package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormWebBoundaryEntity;
import com.starfantasy.library.vfx.client.StarFantasyDeferredWorldRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class VoidWormWebBoundaryRenderer extends EntityRenderer<VoidWormWebBoundaryEntity> {
    private static final ResourceLocation TEXTURE = StarFantasyBossesMod.id(
            "textures/effect/void_worm_force_field_ring.png");
    private static final int RING_COUNT = 10;
    private static final float RING_MAX_HEIGHT = VoidWormWebBoundaryEntity.HEIGHT;
    private static final float RING_CYCLE_TICKS = RING_MAX_HEIGHT * 30.0F;
    private static final float RING_QUAD_HALF_SIZE = (float)(VoidWormWebBoundaryEntity.RADIUS / 0.87890625D);

    public VoidWormWebBoundaryRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }
    @Override public ResourceLocation getTextureLocation(VoidWormWebBoundaryEntity entity) { return TEXTURE; }
    @Override public boolean shouldRender(VoidWormWebBoundaryEntity entity, Frustum frustum,
                                          double x, double y, double z) {
        return entity.shouldRenderAtSqrDistance(entity.distanceToSqr(x,y,z));
    }
    @Override public void render(VoidWormWebBoundaryEntity entity, float yaw, float partialTick,
                                 PoseStack poseStack, MultiBufferSource buffer, int light) {
        if (StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        float age = entity.age(partialTick);
        if (StarFantasyDeferredWorldRenderer.shouldDefer()) {
            StarFantasyDeferredWorldRenderer.defer(poseStack, (restored, deferredBuffer) ->
                    renderImmediate(restored, deferredBuffer, Vec3.ZERO, false, age));
            return;
        }
        renderImmediate(poseStack, buffer, Vec3.ZERO, false, age);
    }

    private static void renderImmediate(
            PoseStack poseStack, MultiBufferSource buffer, Vec3 offset,
            boolean lethal, float age) {
        VertexConsumer consumer = buffer.getBuffer(
                VoidWormWebBoundaryRenderType.get(TEXTURE));

        poseStack.pushPose();
        poseStack.translate(offset.x, offset.y, offset.z);
        Matrix4f matrix = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();
        for (int ring = 0; ring < RING_COUNT; ++ring) {
            float ringAge = (age + ring * RING_CYCLE_TICKS / RING_COUNT)
                    % RING_CYCLE_TICKS;
            renderRing(consumer, matrix, normal,
                    ringAge / RING_CYCLE_TICKS, lethal);
        }
        poseStack.popPose();
    }

    private static void renderRing(
            VertexConsumer consumer, Matrix4f matrix, Matrix3f normal,
            float progress, boolean lethal) {
        float fadeIn = smoothstep(0.0F, 0.08F, progress);
        float fadeOut = 1.0F - smoothstep(0.58F, 1.0F, progress);
        float alpha = (lethal ? 0.88F : 0.68F) * fadeIn * fadeOut;
        if (alpha <= 0.001F) {
            return;
        }

        float height = 0.035F + progress * RING_MAX_HEIGHT;
        float half = RING_QUAD_HALF_SIZE;
        float red = lethal ? 1.0F : 0.22F;
        float green = lethal ? 0.12F : 0.68F;
        float blue = lethal ? 0.08F : 1.0F;
        vertex(consumer, matrix, normal, -half, height, -half,
                0.0F, 0.0F, red, green, blue, alpha);
        vertex(consumer, matrix, normal, -half, height, half,
                0.0F, 1.0F, red, green, blue, alpha);
        vertex(consumer, matrix, normal, half, height, half,
                1.0F, 1.0F, red, green, blue, alpha);
        vertex(consumer, matrix, normal, half, height, -half,
                1.0F, 0.0F, red, green, blue, alpha);
    }

    private static float smoothstep(float edge0, float edge1, float value) {
        float t = Mth.clamp((value - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix,
                               Matrix3f normal,
                               float x, float y, float z, float u, float v,
                               float red, float green, float blue, float alpha) {
        consumer.vertex(matrix,
                        x, y, z)
                .color(red, green, blue, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

}
