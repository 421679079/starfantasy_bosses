package com.starfantasy.bosses.client.gravity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.gravity.GravityFieldEntity;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class GravityFieldRenderer extends EntityRenderer<GravityFieldEntity> {
    private static final ResourceLocation TEXTURE = StarFantasyBossesMod.id("textures/entity/denia_black_hole_starfield.png");
    private static final int LATITUDES = 16, LONGITUDES = 24;
    public GravityFieldRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public void render(GravityFieldEntity field, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        float radius = field.radius(partialTick);
        if (radius <= 0 || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        var center = field.visualCenter(partialTick);
        boolean inside = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .distanceToSqr(center) < radius * radius;
        poses.pushPose();
        var delta = center.subtract(field.getPosition(partialTick));
        poses.translate(delta.x, delta.y, delta.z);
        poses.mulPose(Axis.YP.rotationDegrees((field.tickCount + partialTick) * .9F));
        poses.mulPose(Axis.ZP.rotationDegrees(15));
        poses.scale(radius, radius, radius);
        int tint = 0x40000000 | field.effectColor();
        if (StarFantasyShaderCompat.usingShaderPack()) {
            StarFantasyTranslucentWorldRenderer.defer(poses, (pose, deferred) -> drawSphere(pose, deferred, inside, tint));
        } else {
            drawSphere(poses, buffers, inside, tint);
        }
        poses.popPose();
    }
    private static void drawSphere(PoseStack poses, MultiBufferSource buffers, boolean inside, int tint) {
        var consumer = buffers.getBuffer(StarFantasyBossEffectRenderTypes.gravityField(TEXTURE));
        for (int y = 0; y < LATITUDES; y++) for (int x = 0; x < LONGITUDES; x++) {
            float u = x / (float)LONGITUDES, un = (x + 1F) / LONGITUDES;
            float v = y / (float)LATITUDES, vn = (y + 1F) / LATITUDES;
            if (inside) {
                vertex(consumer, poses, un, v, tint); vertex(consumer, poses, un, vn, tint);
                vertex(consumer, poses, u, vn, tint); vertex(consumer, poses, u, v, tint);
            } else {
                vertex(consumer, poses, u, v, tint); vertex(consumer, poses, u, vn, tint);
                vertex(consumer, poses, un, vn, tint); vertex(consumer, poses, un, v, tint);
            }
        }
    }
    private static void vertex(VertexConsumer consumer, PoseStack poses, float u, float v, int tint) {
        float latitude = (v - .5F) * Mth.PI, longitude = u * Mth.TWO_PI;
        float ring = Mth.cos(latitude);
        consumer.vertex(poses.last().pose(), ring * Mth.cos(longitude), Mth.sin(latitude), ring * Mth.sin(longitude))
                .color(tint).uv(u, 1 - v).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
    @Override public ResourceLocation getTextureLocation(GravityFieldEntity field) { return TEXTURE; }
}
