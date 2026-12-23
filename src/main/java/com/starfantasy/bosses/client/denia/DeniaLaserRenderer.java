package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaLaserEntity;
import com.starfantasy.library.vfx.client.StarFantasyVfxRenderTypes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class DeniaLaserRenderer extends EntityRenderer<DeniaLaserEntity> {
    private static final ResourceLocation WHITE_TEXTURE =
            new ResourceLocation("minecraft", "textures/block/white_concrete.png");
    private static final ResourceLocation RING_TEXTURE =
            StarFantasyBossesMod.id("textures/effect/denia_laser_ring.png");
    private static final int OUTLINE_COLOR = 0x3EA9E6;
    private static final int RING_COLOR = 0x82DFFF;
    private static final int CORE_COLOR = 0x04135F;
    private static final double RENDER_DISTANCE = 128.0D;
    private static final float LASER_WIDTH_RATIO = 0.7F;
    private static final float RING_RADIUS_RATIO = 0.7F;

    public DeniaLaserRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(DeniaLaserEntity entity, Frustum frustum,
                                double camX, double camY, double camZ) {
        return entity.distanceToSqr(camX, camY, camZ) < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public void render(DeniaLaserEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTick;
        renderBurst(age, entity.visualWidth(), entity.visualLength(), entity.visualAlpha(), entity.visualSeed(),
                entity.beamDirection(), OUTLINE_COLOR, CORE_COLOR, RING_COLOR, poseStack, buffer);
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    public static void renderBurst(float age, float visualWidth, float visualLength, float alpha, int seed,
                                   Vec3 direction, PoseStack poseStack, MultiBufferSource buffer) {
        renderBurst(age, visualWidth, visualLength, alpha, seed, direction,
                OUTLINE_COLOR, CORE_COLOR, RING_COLOR, poseStack, buffer);
    }

    public static void renderBurst(float age, float visualWidth, float visualLength, float alpha, int seed,
                                   Vec3 direction, int outline, int core, int ring, PoseStack poseStack, MultiBufferSource buffer) {
        renderBurst(age, visualWidth, visualLength, alpha, seed, direction, outline, core, ring, false, poseStack, buffer);
    }

    public static void renderFullLengthBurst(float age, float visualWidth, float visualLength, float alpha, int seed,
                                             Vec3 direction, PoseStack poseStack, MultiBufferSource buffer) {
        renderBurst(age, visualWidth, visualLength, alpha, seed, direction,
                OUTLINE_COLOR, CORE_COLOR, RING_COLOR, true, poseStack, buffer);
    }

    private static void renderBurst(float age, float visualWidth, float visualLength, float alpha, int seed,
                                    Vec3 direction, int outline, int core, int ring, boolean fullLength,
                                    PoseStack poseStack, MultiBufferSource buffer) {
        float beamPulse = age <= DeniaLaserEntity.BEAM_VISIBLE_TICKS
                ? Mth.sin(Mth.clamp(age / DeniaLaserEntity.BEAM_VISIBLE_TICKS, 0.0F, 1.0F) * Mth.PI)
                : 0.0F;
        float width = visualWidth * LASER_WIDTH_RATIO * beamPulse;
        float length = fullLength ? visualLength : visualLength * Mth.clamp(age / DeniaLaserEntity.EXTEND_TICKS, 0.0F, 1.0F);

        poseStack.pushPose();
        poseStack.mulPose(rotationFromPositiveZ(direction));
        if (beamPulse > 0.01F && width > 0.04F && length > 0.04F) {
            VertexConsumer consumer = buffer.getBuffer(StarFantasyVfxRenderTypes.translucentPositionColor());
            renderBeam(seed, alpha, outline, core, age, width, length, poseStack, consumer);
        }
        VertexConsumer ringConsumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(RING_TEXTURE));
        renderRings(seed, visualWidth, visualLength, alpha, ring, age, fullLength, poseStack, ringConsumer);
        poseStack.popPose();
    }

    private static Quaternionf rotationFromPositiveZ(Vec3 direction) {
        Vec3 normalized = direction.lengthSqr() > 1.0E-6D ? direction.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        return new Vector3f(0.0F, 0.0F, 1.0F).rotationTo(
                new Vector3f((float) normalized.x, (float) normalized.y, (float) normalized.z),
                new Quaternionf()
        );
    }

    @Override
    public ResourceLocation getTextureLocation(DeniaLaserEntity entity) {
        return WHITE_TEXTURE;
    }

    private static void renderBeam(int seed, float alpha, int outline, int core, float age, float width, float length,
                                   PoseStack poseStack, VertexConsumer consumer) {
        float spin = age * 34.0F + (seed & 0xFF);
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.0D, length * 0.5D);
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin));
        Matrix4f matrix = poseStack.last().pose();
        float outlineAlpha = alpha * 0.5F;
        renderCenteredCuboid(consumer, matrix, width, width, length, outline, outlineAlpha);
        renderCenteredCuboid(consumer, matrix, width * 0.82F, width * 0.82F, length * 1.01F,
                core, alpha);
        renderCenteredCuboid(consumer, matrix, width * 1.03F, width * 0.12F, length * 1.02F,
                outline, outlineAlpha);
        renderCenteredCuboid(consumer, matrix, width * 0.12F, width * 1.03F, length * 1.02F,
                outline, outlineAlpha);
        poseStack.popPose();
    }

    private static void renderRings(int seed, float visualWidth, float visualLength, float visualAlpha, int color,
                                    float age, boolean fullLength, PoseStack poseStack, VertexConsumer consumer) {
        int lastSpawnTick = fullLength ? DeniaLaserEntity.EXTEND_TICKS : Math.min(DeniaLaserEntity.EXTEND_TICKS, Mth.floor(age));
        for (int spawnTick = 0; spawnTick <= lastSpawnTick; spawnTick++) {
            float ringAge = fullLength ? age : age - spawnTick;
            if (ringAge < 0.0F || ringAge > DeniaLaserEntity.RING_LIFETIME_TICKS) {
                continue;
            }

            float progress = Mth.clamp(ringAge / DeniaLaserEntity.RING_LIFETIME_TICKS, 0.0F, 1.0F);
            float ringPulse = Mth.sin(progress * Mth.PI);
            float radius = visualWidth * RING_RADIUS_RATIO * ringPulse;
            float alphaScale = visualAlpha / DeniaLaserEntity.DEFAULT_ALPHA;
            float alpha = Mth.clamp(0.72F * ringPulse * alphaScale, 0.0F, 1.0F);
            if (radius <= 0.04F || alpha <= 0.01F) {
                continue;
            }

            float z = visualLength * Mth.clamp(spawnTick / (float) DeniaLaserEntity.EXTEND_TICKS,
                    0.0F, 1.0F);
            float rotation = age * 22.0F + spawnTick * 31.0F + (seed & 0xFF);
            poseStack.pushPose();
            poseStack.translate(0.0D, 0.0D, z);
            poseStack.mulPose(Axis.ZP.rotationDegrees(rotation));
            renderTexturedRing(consumer, poseStack.last(), radius, color, alpha);
            poseStack.popPose();
        }
    }

    private static void renderCenteredCuboid(VertexConsumer consumer, Matrix4f matrix,
                                            float width, float height, float length,
                                            int color, float alpha) {
        if (width <= 0.0F || height <= 0.0F || length <= 0.0F || alpha <= 0.0F) {
            return;
        }

        float x = width * 0.5F;
        float y = height * 0.5F;
        float z = length * 0.5F;
        renderFace(consumer, matrix, -x, -y, z, x, -y, z, x, y, z, -x, y, z, color, alpha);
        renderFace(consumer, matrix, x, -y, -z, -x, -y, -z, -x, y, -z, x, y, -z, color, alpha);
        renderFace(consumer, matrix, x, -y, z, x, -y, -z, x, y, -z, x, y, z, color, alpha);
        renderFace(consumer, matrix, -x, -y, -z, -x, -y, z, -x, y, z, -x, y, -z, color, alpha);
        renderFace(consumer, matrix, -x, y, z, x, y, z, x, y, -z, -x, y, -z, color, alpha);
        renderFace(consumer, matrix, -x, -y, -z, x, -y, -z, x, -y, z, -x, -y, z, color, alpha);
    }

    private static void renderTexturedRing(VertexConsumer consumer, PoseStack.Pose pose,
                                           float radius, int color, float alpha) {
        float size = radius * 2.0F;
        float half = size * 0.5F;
        texturedVertex(consumer, pose, -half, -half, 0.0F, 0.0F, 1.0F, color, alpha, 0.0F, 0.0F, 1.0F);
        texturedVertex(consumer, pose, half, -half, 0.0F, 1.0F, 1.0F, color, alpha, 0.0F, 0.0F, 1.0F);
        texturedVertex(consumer, pose, half, half, 0.0F, 1.0F, 0.0F, color, alpha, 0.0F, 0.0F, 1.0F);
        texturedVertex(consumer, pose, -half, half, 0.0F, 0.0F, 0.0F, color, alpha, 0.0F, 0.0F, 1.0F);

        texturedVertex(consumer, pose, -half, half, 0.0F, 0.0F, 0.0F, color, alpha, 0.0F, 0.0F, -1.0F);
        texturedVertex(consumer, pose, half, half, 0.0F, 1.0F, 0.0F, color, alpha, 0.0F, 0.0F, -1.0F);
        texturedVertex(consumer, pose, half, -half, 0.0F, 1.0F, 1.0F, color, alpha, 0.0F, 0.0F, -1.0F);
        texturedVertex(consumer, pose, -half, -half, 0.0F, 0.0F, 1.0F, color, alpha, 0.0F, 0.0F, -1.0F);
    }

    private static void renderFace(VertexConsumer consumer, Matrix4f matrix,
                                   float x1, float y1, float z1,
                                   float x2, float y2, float z2,
                                   float x3, float y3, float z3,
                                   float x4, float y4, float z4,
                                   int color, float alpha) {
        vertex(consumer, matrix, x1, y1, z1, color, alpha);
        vertex(consumer, matrix, x2, y2, z2, color, alpha);
        vertex(consumer, matrix, x3, y3, z3, color, alpha);
        vertex(consumer, matrix, x4, y4, z4, color, alpha);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix,
                               float x, float y, float z, int color, float alpha) {
        float red = ((color >> 16) & 0xFF) / 255.0F;
        float green = ((color >> 8) & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;
        consumer.vertex(matrix, x, y, z).color(red, green, blue, alpha).endVertex();
    }

    private static void texturedVertex(VertexConsumer consumer, PoseStack.Pose pose,
                                       float x, float y, float z, float u, float v,
                                       int color, float alpha, float nx, float ny, float nz) {
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        float red = ((color >> 16) & 0xFF) / 255.0F;
        float green = ((color >> 8) & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;
        consumer.vertex(matrix, x, y, z)
                .color(red, green, blue, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, nx, ny, nz)
                .endVertex();
    }
}
