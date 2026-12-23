package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.entity.denia.DeniaGoldenScaleEntity;
import com.starfantasy.library.vfx.client.StarFantasyDeferredWorldRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyVfxRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class DeniaGoldenScaleRenderer extends GeoEntityRenderer<DeniaGoldenScaleEntity> {
    private static final float GRID_Y_OFFSET = -2.9F;
    private static final float GRID_HALF_SIZE = 20.0F;
    private static final float GRID_SPACING = 10.0F;
    private static final float GRID_HALF_WIDTH = 0.12F;
    private static final int GRID_COLOR = 0xFF3FA9;
    private static final int WHITE_DIGIT_COLOR = 0xFFFFFF;
    private static final int RED_DIGIT_COLOR = 0xFF2020;
    private static final float DIGIT_SIDE_OFFSET = 5.0F;
    private static final float DIGIT_Y_OFFSET = 1.0F;
    private static final float DIGIT_RENDER_SCALE = 0.5F;
    private static final float SEGMENT_LONG = 4.8F;
    private static final float SEGMENT_SHORT = 0.8F;
    private static final float SEGMENT_DEPTH = 0.42F;
    private static final int[] DIGIT_SEGMENTS = {
            0b1110111, 0b0100100, 0b1011101, 0b1101101, 0b0101110,
            0b1101011, 0b1111011, 0b0100101, 0b1111111, 0b1101111
    };

    public DeniaGoldenScaleRenderer(EntityRendererProvider.Context context) {
        super(context, new DeniaGoldenScaleModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(DeniaGoldenScaleEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        renderArenaGrid(poseStack, buffer.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor()));
        Minecraft minecraft = Minecraft.getInstance();
        float roll = DeniaScaleClientState.projectedRoll(
                entity, partialTick, minecraft.gameRenderer.getMainCamera().getYRot());
        poseStack.pushPose();
        DeniaScaleClientState.applyCameraAlignedRoll(
                poseStack, minecraft.gameRenderer.getMainCamera(), roll);
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        renderDigits(entity, minecraft.gameRenderer.getMainCamera().getYRot(),
                poseStack, buffer);
        poseStack.popPose();
    }

    @Override
    public void preRender(PoseStack poseStack, DeniaGoldenScaleEntity entity, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        super.preRender(poseStack, entity, model, bufferSource, buffer, isReRender, partialTick,
                packedLight, packedOverlay, red, green, blue, alpha);
        float scale = entity.entryScale(partialTick);
        poseStack.scale(scale, scale, scale);
    }

    @Override
    public boolean shouldRender(DeniaGoldenScaleEntity entity, Frustum frustum,
                                double cameraX, double cameraY, double cameraZ) {
        return entity.distanceToSqr(cameraX, cameraY, cameraZ)
                <= DeniaGoldenScaleEntity.RENDER_DISTANCE * DeniaGoldenScaleEntity.RENDER_DISTANCE;
    }

    private static void renderArenaGrid(PoseStack poseStack, VertexConsumer consumer) {
        Matrix4f matrix = poseStack.last().pose();
        for (int i = -2; i <= 2; i++) {
            float offset = i * GRID_SPACING;
            horizontalQuad(consumer, matrix,
                    -GRID_HALF_SIZE, GRID_Y_OFFSET, offset - GRID_HALF_WIDTH,
                    GRID_HALF_SIZE, GRID_Y_OFFSET, offset + GRID_HALF_WIDTH,
                    GRID_COLOR, 1.0F);
            horizontalQuad(consumer, matrix,
                    offset - GRID_HALF_WIDTH, GRID_Y_OFFSET, -GRID_HALF_SIZE,
                    offset + GRID_HALF_WIDTH, GRID_Y_OFFSET, GRID_HALF_SIZE,
                    GRID_COLOR, 1.0F);
        }
    }

    private static void renderDigits(DeniaGoldenScaleEntity entity, float cameraYaw,
                                     PoseStack poseStack, MultiBufferSource buffers) {
        if ((!entity.showsDigits() && !entity.showsResult()) || StarFantasyShaderCompat.isRenderingShaderShadowPass()) {
            return;
        }
        if (StarFantasyDeferredWorldRenderer.shouldDefer()) {
            StarFantasyDeferredWorldRenderer.defer(poseStack,
                    (restored, deferred) -> renderDigits(entity, cameraYaw, restored, deferred));
            return;
        }
        VertexConsumer consumer = buffers.getBuffer(StarFantasyVfxRenderTypes.translucentPositionColor());
        if (entity.showsDigits()) {
            renderDigitAt(poseStack, consumer, entity.leftDigit(), -DIGIT_SIDE_OFFSET,
                    WHITE_DIGIT_COLOR, entity.getYRot(), cameraYaw);
            renderDigitAt(poseStack, consumer, entity.rightDigit(), DIGIT_SIDE_OFFSET,
                    WHITE_DIGIT_COLOR, entity.getYRot(), cameraYaw);
        } else {
            float offset = entity.resultIsLeft() ? -DIGIT_SIDE_OFFSET : DIGIT_SIDE_OFFSET;
            renderDigitAt(poseStack, consumer, entity.resultDigit(), offset,
                    RED_DIGIT_COLOR, entity.getYRot(), cameraYaw);
        }
    }

    private static void renderDigitAt(PoseStack poseStack, VertexConsumer consumer,
                                      int digit, float xOffset, int color,
                                      float entityYaw, float cameraYaw) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entityYaw));
        poseStack.translate(xOffset, DIGIT_Y_OFFSET, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(entityYaw - cameraYaw + 180.0F));
        poseStack.scale(DIGIT_RENDER_SCALE, DIGIT_RENDER_SCALE, DIGIT_RENDER_SCALE);
        int mask = DIGIT_SEGMENTS[Math.max(0, Math.min(9, digit))];
        if ((mask & 0b0000001) != 0) renderHorizontalSegment(poseStack, consumer, 7.2F, color);
        if ((mask & 0b0000010) != 0) renderVerticalSegment(poseStack, consumer, -2.0F, 5.4F, color);
        if ((mask & 0b0000100) != 0) renderVerticalSegment(poseStack, consumer, 2.0F, 5.4F, color);
        if ((mask & 0b0001000) != 0) renderHorizontalSegment(poseStack, consumer, 3.6F, color);
        if ((mask & 0b0010000) != 0) renderVerticalSegment(poseStack, consumer, -2.0F, 1.8F, color);
        if ((mask & 0b0100000) != 0) renderVerticalSegment(poseStack, consumer, 2.0F, 1.8F, color);
        if ((mask & 0b1000000) != 0) renderHorizontalSegment(poseStack, consumer, 0.0F, color);
        poseStack.popPose();
    }

    private static void renderHorizontalSegment(PoseStack poseStack, VertexConsumer consumer,
                                                float y, int color) {
        renderBox(consumer, poseStack.last().pose(),
                -SEGMENT_LONG * 0.5F, y - SEGMENT_SHORT * 0.5F, -SEGMENT_DEPTH * 0.5F,
                SEGMENT_LONG * 0.5F, y + SEGMENT_SHORT * 0.5F, SEGMENT_DEPTH * 0.5F,
                color, 0.98F);
    }

    private static void renderVerticalSegment(PoseStack poseStack, VertexConsumer consumer,
                                              float x, float y, int color) {
        renderBox(consumer, poseStack.last().pose(),
                x - SEGMENT_SHORT * 0.5F, y - SEGMENT_LONG * 0.5F, -SEGMENT_DEPTH * 0.5F,
                x + SEGMENT_SHORT * 0.5F, y + SEGMENT_LONG * 0.5F, SEGMENT_DEPTH * 0.5F,
                color, 0.98F);
    }

    private static void horizontalQuad(VertexConsumer consumer, Matrix4f matrix,
                                       float minX, float y, float minZ,
                                       float maxX, float ignoredY, float maxZ,
                                       int color, float alpha) {
        vertex(consumer, matrix, minX, y, minZ, color, alpha);
        vertex(consumer, matrix, minX, y, maxZ, color, alpha);
        vertex(consumer, matrix, maxX, y, maxZ, color, alpha);
        vertex(consumer, matrix, maxX, y, minZ, color, alpha);
    }

    private static void renderBox(VertexConsumer consumer, Matrix4f matrix,
                                  float minX, float minY, float minZ,
                                  float maxX, float maxY, float maxZ,
                                  int color, float alpha) {
        quad(consumer, matrix, minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ,
                color, alpha);
        quad(consumer, matrix, maxX, minY, maxZ, minX, minY, maxZ, minX, maxY, maxZ, maxX, maxY, maxZ,
                color, alpha);
        quad(consumer, matrix, minX, minY, maxZ, minX, minY, minZ, minX, maxY, minZ, minX, maxY, maxZ,
                color, alpha);
        quad(consumer, matrix, maxX, minY, minZ, maxX, minY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ,
                color, alpha);
        quad(consumer, matrix, minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, minX, maxY, maxZ,
                color, alpha);
        quad(consumer, matrix, minX, minY, maxZ, maxX, minY, maxZ, maxX, minY, minZ, minX, minY, minZ,
                color, alpha);
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             int color, float alpha) {
        vertex(consumer, matrix, x1, y1, z1, color, alpha);
        vertex(consumer, matrix, x2, y2, z2, color, alpha);
        vertex(consumer, matrix, x3, y3, z3, color, alpha);
        vertex(consumer, matrix, x4, y4, z4, color, alpha);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix,
                               float x, float y, float z, int color, float alpha) {
        consumer.vertex(matrix, x, y, z)
                .color(((color >> 16) & 255) / 255.0F,
                        ((color >> 8) & 255) / 255.0F,
                        (color & 255) / 255.0F,
                        alpha)
                .endVertex();
    }
}
