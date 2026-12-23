package com.starfantasy.bosses.client.yaya;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.entity.yaya.YayaFishingHook;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class YayaFishingHookRenderer extends EntityRenderer<YayaFishingHook> {
    private static final ResourceLocation FLOAT = new ResourceLocation("textures/entity/fishing_hook.png");
    private static final int LINE_SEGMENTS = 16;

    public YayaFishingHookRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override public ResourceLocation getTextureLocation(YayaFishingHook hook) { return FLOAT; }

    @Override public void render(YayaFishingHook hook, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var pet = hook.angler();
        if (pet == null || pet.isInvisible()) return;
        var origin = hook.getPosition(partial);
        var tip = pet.clientRodTip();
        if (tip == null || tip.distanceToSqr(pet.position()) > 4) tip = pet.getEyePosition(partial);
        drawLine(buffers.getBuffer(RenderType.lines()), pose.last(), tip.subtract(origin), hook.lineColor());
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        var sprite = buffers.getBuffer(RenderType.entityCutoutNoCull(FLOAT));
        int color = hook.bobberColor();
        drawCorner(sprite, pose.last(), -.09f, -.09f, 0, 1, color, light);
        drawCorner(sprite, pose.last(), .09f, -.09f, 1, 1, color, light);
        drawCorner(sprite, pose.last(), .09f, .09f, 1, 0, color, light);
        drawCorner(sprite, pose.last(), -.09f, .09f, 0, 0, color, light);
        pose.popPose();
    }

    private static void drawLine(VertexConsumer consumer, PoseStack.Pose pose, Vec3 tip, int color) {
        var start = Vec3.ZERO;
        for (int i = 1; i <= LINE_SEGMENTS; i++) {
            float fraction = i / (float)LINE_SEGMENTS;
            Vec3 end = tip.scale(fraction).add(0, -.16 * Mth.sin(Mth.PI * fraction), 0);
            Vec3 normal = end.subtract(start).normalize();
            vertex(consumer, pose, start, normal, color);
            vertex(consumer, pose, end, normal, color);
            start = end;
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 point, Vec3 normal, int color) {
        consumer.vertex(pose.pose(), (float)point.x, (float)point.y, (float)point.z)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, 255)
                .normal(pose.normal(), (float)normal.x, (float)normal.y, (float)normal.z).endVertex();
    }

    private static void drawCorner(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v, int rgb, int light) {
        consumer.vertex(pose.pose(), x, y, 0).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255)
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), 0, 1, 0).endVertex();
    }
}
