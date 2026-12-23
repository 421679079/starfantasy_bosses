package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossTelegraphEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class MirrorBossTelegraphRenderer extends EntityRenderer<MirrorBossTelegraphEntity> {
    private static final ResourceLocation WHITE_TEXTURE = new ResourceLocation("minecraft", "textures/block/white_concrete.png");
    private static final float GROUND_Y = 0.05F;

    public MirrorBossTelegraphRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MirrorBossTelegraphEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTick;
        float duration = Math.max(1.0F, entity.getDuration());
        float warningFraction = Mth.clamp(age / duration, 0.0F, 1.0F);
        float progress = Mth.sin(warningFraction * (float) (Math.PI * 0.5D));
        progress *= progress;

        float fadeIn = Mth.clamp(age / 3.0F, 0.0F, 1.0F);
        float fadeOutAge = Math.max(0.0F, age - duration);
        float fadeOut = 1.0F - Mth.clamp(fadeOutAge / MirrorBossTelegraphEntity.FADE_OUT_TICKS, 0.0F, 1.0F);
        float fade = fadeIn * fadeOut;
        if (fade <= 0.0F) {
            return;
        }

        float[] rgb = extractRgb(entity.getColor());
        float whiten = 1.0F - fadeOut;
        float red = Mth.clamp(rgb[0] + whiten, 0.0F, 1.0F);
        float green = Mth.clamp(rgb[1] + whiten, 0.0F, 1.0F);
        float blue = Mth.clamp(rgb[2] + whiten, 0.0F, 1.0F);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(WHITE_TEXTURE));
        float radius = entity.getRadius();
        renderSquare(poseStack, consumer, packedLight, radius, GROUND_Y, red, green, blue, 0.4F * fade);
        renderOuterWalls(poseStack, consumer, packedLight, radius, GROUND_Y,
                0.3F + 0.7F * progress, (0.2F + 0.4F * progress) * fade, red, green, blue);

        float innerRadius = radius * progress;
        if (innerRadius > 0.01F) {
            renderSquare(poseStack, consumer, packedLight, innerRadius, GROUND_Y + 0.01F, red, green, blue, 0.3F * fade);
        }
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorBossTelegraphEntity entity) {
        return WHITE_TEXTURE;
    }

    private static float[] extractRgb(int color) {
        return new float[]{
                ((color >> 16) & 0xFF) / 255.0F,
                ((color >> 8) & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F
        };
    }

    private static void renderSquare(PoseStack poseStack, VertexConsumer consumer, int packedLight, float size, float y,
                                     float red, float green, float blue, float alpha) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        consumer.vertex(matrix, -size, y, -size).color(red, green, blue, alpha).uv(0.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
        consumer.vertex(matrix, -size, y, size).color(red, green, blue, alpha).uv(0.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
        consumer.vertex(matrix, size, y, size).color(red, green, blue, alpha).uv(1.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
        consumer.vertex(matrix, size, y, -size).color(red, green, blue, alpha).uv(1.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
    }

    private static void renderOuterWalls(PoseStack poseStack, VertexConsumer consumer, int packedLight, float radius,
                                         float yBase, float height, float alphaBottom,
                                         float red, float green, float blue) {
        renderVerticalFace(poseStack, consumer, packedLight, radius, -radius, radius, radius,
                1.0F, 0.0F, 0.0F, yBase, height, alphaBottom, red, green, blue);
        renderVerticalFace(poseStack, consumer, packedLight, -radius, radius, -radius, -radius,
                -1.0F, 0.0F, 0.0F, yBase, height, alphaBottom, red, green, blue);
        renderVerticalFace(poseStack, consumer, packedLight, radius, radius, -radius, radius,
                0.0F, 0.0F, 1.0F, yBase, height, alphaBottom, red, green, blue);
        renderVerticalFace(poseStack, consumer, packedLight, -radius, -radius, radius, -radius,
                0.0F, 0.0F, -1.0F, yBase, height, alphaBottom, red, green, blue);
    }

    private static void renderVerticalFace(PoseStack poseStack, VertexConsumer consumer, int packedLight,
                                           float x1, float z1, float x2, float z2,
                                           float nx, float ny, float nz, float yBase, float height, float alphaBottom,
                                           float red, float green, float blue) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        consumer.vertex(matrix, x1, yBase, z1).color(red, green, blue, alphaBottom).uv(0.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, nx, ny, nz).endVertex();
        consumer.vertex(matrix, x2, yBase, z2).color(red, green, blue, alphaBottom).uv(1.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, nx, ny, nz).endVertex();
        consumer.vertex(matrix, x2, yBase + height, z2).color(red, green, blue, 0.0F).uv(1.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, nx, ny, nz).endVertex();
        consumer.vertex(matrix, x1, yBase + height, z1).color(red, green, blue, 0.0F).uv(0.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(normal, nx, ny, nz).endVertex();
    }
}
