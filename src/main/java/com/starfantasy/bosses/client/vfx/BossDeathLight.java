package com.starfantasy.bosses.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;

public final class BossDeathLight {
    private static final float HALF_SQRT_3 = (float) (Math.sqrt(3.0D) / 2.0D);

    private BossDeathLight() {
    }

    public static void render(int deathTicks, int durationTicks, float partialTick,
                              PoseStack poseStack, MultiBufferSource buffer, double yOffset,
                              float scale, long seed, int[] core, int[] inner, int[] mid, int[] outer) {
        render(deathTicks, durationTicks, partialTick, poseStack, buffer, yOffset, scale, seed,
                core, inner, mid, outer, 1F);
    }

    public static void render(int deathTicks, int durationTicks, float partialTick,
                              PoseStack poseStack, MultiBufferSource buffer, double yOffset,
                              float scale, long seed, int[] core, int[] inner, int[] mid, int[] outer,
                              float beamDensity) {
        if (deathTicks <= 0) {
            return;
        }

        float progress = Mth.clamp(((float) deathTicks + partialTick) / Math.max(1.0F, durationTicks),
                0.0F, 1.0F);
        float fadeOut = Math.min(progress > 0.8F ? (progress - 0.8F) / 0.2F : 0.0F, 1.0F);
        RandomSource random = RandomSource.create(seed);
        VertexConsumer consumer = buffer.getBuffer(RenderType.lightning());
        poseStack.pushPose();
        poseStack.translate(0.0D, yOffset, 0.0D);
        poseStack.scale(scale, scale, scale);

        int beams = Mth.ceil(Mth.ceil((progress + progress * progress) * 30.0F) * Math.max(0, beamDensity));
        for (int i = 0; i < beams; i++) {
            poseStack.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360.0F + progress * 90.0F));
            float length = random.nextFloat() * 10.0F + 4.0F + fadeOut * 8.0F;
            float width = random.nextFloat() * 1.2F + 0.65F + fadeOut * 1.5F;
            Matrix4f matrix = poseStack.last().pose();
            int alpha = (int) (255.0F * (1.0F - fadeOut));
            renderCore(consumer, matrix, alpha, core);
            renderLeft(consumer, matrix, length, width, inner);
            renderRight(consumer, matrix, length, width, mid);
            renderCore(consumer, matrix, alpha, core);
            renderRight(consumer, matrix, length, width, mid);
            renderBack(consumer, matrix, length, width, outer);
            renderCore(consumer, matrix, alpha, core);
            renderBack(consumer, matrix, length, width, outer);
            renderLeft(consumer, matrix, length, width, inner);
        }

        poseStack.popPose();
    }

    private static void renderCore(VertexConsumer consumer, Matrix4f matrix, int alpha, int[] rgb) {
        consumer.vertex(matrix, 0.0F, 0.0F, 0.0F)
                .color(rgb[0], rgb[1], rgb[2], alpha)
                .endVertex();
    }

    private static void renderLeft(VertexConsumer consumer, Matrix4f matrix, float y, float x, int[] rgb) {
        consumer.vertex(matrix, -HALF_SQRT_3 * x, y, -0.5F * x)
                .color(rgb[0], rgb[1], rgb[2], 0)
                .endVertex();
    }

    private static void renderRight(VertexConsumer consumer, Matrix4f matrix, float y, float x, int[] rgb) {
        consumer.vertex(matrix, HALF_SQRT_3 * x, y, -0.5F * x)
                .color(rgb[0], rgb[1], rgb[2], 0)
                .endVertex();
    }

    private static void renderBack(VertexConsumer consumer, Matrix4f matrix, float y, float z, int[] rgb) {
        consumer.vertex(matrix, 0.0F, y, z)
                .color(rgb[0], rgb[1], rgb[2], 0)
                .endVertex();
    }
}
