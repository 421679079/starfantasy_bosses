package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.entity.denia.DeniaBlackHoleEntity;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class DeniaBlackHoleRenderer extends EntityRenderer<DeniaBlackHoleEntity> {
    private static final ResourceLocation STARFIELD =
            StarFantasyBossesMod.id("textures/entity/denia_black_hole_starfield.png");
    private static final int LATITUDE_SEGMENTS = 12;
    private static final int LONGITUDE_SEGMENTS = 20;
    private static final int RING_SEGMENTS = 36;

    public DeniaBlackHoleRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(DeniaBlackHoleEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float visualScale = entity.visualScale(partialTick);
        float visualAlpha = entity.visualAlpha(partialTick);
        if (visualScale <= 0.002F || visualAlpha <= 0.002F) {
            return;
        }
        boolean finalArtExplosion = entity.isFinalArtExplosion();
        if (finalArtExplosion && StarFantasyShaderCompat.isRenderingShaderShadowPass()) {
            return;
        }

        float age = entity.tickCount + partialTick;
        float radius = DeniaBlackHoleEntity.BASE_VISUAL_RADIUS * visualScale;
        int seed = entity.visualSeed();

        poseStack.pushPose();
        Vec3 visualOffset = entity.visualCenter(partialTick).subtract(entity.getPosition(partialTick));
        poseStack.translate(visualOffset.x, visualOffset.y, visualOffset.z);
        if (finalArtExplosion && StarFantasyShaderCompat.usingShaderPack()) {
            StarFantasyTranslucentWorldRenderer.defer(poseStack, (pose, buffers) ->
                    renderCore(seed, age, radius, visualAlpha, pose, buffers));
        } else {
            renderCore(seed, age, radius, visualAlpha, poseStack, buffer);
        }
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    static void renderCore(int seed, float age, float radius, float visualAlpha,
                           PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer starfield = buffer.getBuffer(RenderType.entityTranslucentEmissive(STARFIELD));
        poseStack.scale(radius, radius, radius);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 1.15F + (seed & 255)));
        poseStack.mulPose(Axis.XP.rotationDegrees(11.0F));
        renderSphere(starfield, poseStack.last(), 0.98F, 0.30F, 0.36F, 0.62F,
                0.98F * visualAlpha);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-age * 0.62F + ((seed >>> 8) & 255)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-8.0F));
        renderSphere(starfield, poseStack.last(), 1.055F, 0.48F, 0.56F, 1.0F,
                0.42F * visualAlpha);
        poseStack.popPose();

        VertexConsumer additive = buffer.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
        float pulse = 0.88F + Mth.sin(age * 0.34F + (seed & 15)) * 0.12F;
        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(10.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 2.35F));
        renderAnnulus(additive, poseStack.last().pose(), 0.90F, 1.82F, 0.35F, 0.16F, 1.0F,
                0.38F * pulse * visualAlpha);
        renderAnnulus(additive, poseStack.last().pose(), 1.05F, 2.16F, 0.18F, 0.42F, 1.0F,
                0.22F * pulse * visualAlpha);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(-14.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(19.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(-age * 1.7F));
        renderAnnulus(additive, poseStack.last().pose(), 1.10F, 1.62F, 0.55F, 0.20F, 1.0F,
                0.20F * pulse * visualAlpha);
        poseStack.popPose();

    }

    private static void renderSphere(VertexConsumer consumer, PoseStack.Pose pose, float radius,
                                     float red, float green, float blue, float alpha) {
        for (int lat = 0; lat < LATITUDE_SEGMENTS; lat++) {
            float v0 = lat / (float) LATITUDE_SEGMENTS;
            float v1 = (lat + 1) / (float) LATITUDE_SEGMENTS;
            float theta0 = -Mth.HALF_PI + v0 * Mth.PI;
            float theta1 = -Mth.HALF_PI + v1 * Mth.PI;
            float y0 = Mth.sin(theta0);
            float y1 = Mth.sin(theta1);
            float ring0 = Mth.cos(theta0);
            float ring1 = Mth.cos(theta1);
            for (int lon = 0; lon < LONGITUDE_SEGMENTS; lon++) {
                float u0 = lon / (float) LONGITUDE_SEGMENTS;
                float u1 = (lon + 1) / (float) LONGITUDE_SEGMENTS;
                float phi0 = u0 * Mth.TWO_PI;
                float phi1 = u1 * Mth.TWO_PI;
                float x00 = Mth.cos(phi0) * ring0;
                float z00 = Mth.sin(phi0) * ring0;
                float x01 = Mth.cos(phi1) * ring0;
                float z01 = Mth.sin(phi1) * ring0;
                float x10 = Mth.cos(phi0) * ring1;
                float z10 = Mth.sin(phi0) * ring1;
                float x11 = Mth.cos(phi1) * ring1;
                float z11 = Mth.sin(phi1) * ring1;
                sphereVertex(consumer, pose, x00, y0, z00, radius, u0, 1.0F - v0,
                        red, green, blue, alpha);
                sphereVertex(consumer, pose, x10, y1, z10, radius, u0, 1.0F - v1,
                        red, green, blue, alpha);
                sphereVertex(consumer, pose, x11, y1, z11, radius, u1, 1.0F - v1,
                        red, green, blue, alpha);
                sphereVertex(consumer, pose, x01, y0, z01, radius, u1, 1.0F - v0,
                        red, green, blue, alpha);
            }
        }
    }

    private static void sphereVertex(VertexConsumer consumer, PoseStack.Pose pose,
                                     float nx, float ny, float nz, float radius,
                                     float u, float v, float red, float green, float blue, float alpha) {
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        consumer.vertex(matrix, nx * radius, ny * radius, nz * radius)
                .color(red, green, blue, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, nx, ny, nz)
                .endVertex();
    }

    private static void renderAnnulus(VertexConsumer consumer, Matrix4f matrix,
                                      float innerRadius, float outerRadius,
                                      float red, float green, float blue, float alpha) {
        for (int segment = 0; segment < RING_SEGMENTS; segment++) {
            float angle0 = Mth.TWO_PI * segment / RING_SEGMENTS;
            float angle1 = Mth.TWO_PI * (segment + 1) / RING_SEGMENTS;
            float cos0 = Mth.cos(angle0);
            float sin0 = Mth.sin(angle0);
            float cos1 = Mth.cos(angle1);
            float sin1 = Mth.sin(angle1);
            colorVertex(consumer, matrix, cos0 * innerRadius, 0.0F, sin0 * innerRadius,
                    red, green, blue, alpha * 0.08F);
            colorVertex(consumer, matrix, cos1 * innerRadius, 0.0F, sin1 * innerRadius,
                    red, green, blue, alpha * 0.08F);
            colorVertex(consumer, matrix, cos1 * outerRadius, 0.0F, sin1 * outerRadius,
                    red, green, blue, 0.0F);
            colorVertex(consumer, matrix, cos0 * outerRadius, 0.0F, sin0 * outerRadius,
                    red, green, blue, 0.0F);
        }
    }

    private static void colorVertex(VertexConsumer consumer, Matrix4f matrix,
                                    float x, float y, float z,
                                    float red, float green, float blue, float alpha) {
        consumer.vertex(matrix, x, y, z).color(red, green, blue, alpha).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(DeniaBlackHoleEntity entity) {
        return STARFIELD;
    }
}
