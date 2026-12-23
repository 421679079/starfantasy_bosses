package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.entity.denia.DeniaSlamEchoEntity;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public final class DeniaSlamEchoRenderer extends EntityRenderer<DeniaSlamEchoEntity> {
    private static final int FULL_BRIGHT = 0xF000F0, SEGMENTS = 64, LONGITUDES = 48, LATITUDES = 24;
    private static final float[] GROUND_RINGS = {0, .88F, .96F, 1};
    private static final float[] GROUND_FADE = {1, 1, .55F, 0};
    private static final float PATTERN_RED = .68F, PATTERN_GREEN = .42F, PATTERN_BLUE = 1F;
    private static final float SHELL_RED = .16F, SHELL_GREEN = .18F, SHELL_BLUE = .24F;
    private static final float SHELL_BODY_ALPHA_SCALE = 1F;

    public DeniaSlamEchoRenderer(EntityRendererProvider.Context context) { super(context); shadowRadius = 0; }
    @Override public ResourceLocation getTextureLocation(DeniaSlamEchoEntity entity) { return DeniaSlamEchoRenderTypes.TEXTURE; }
    @Override public void render(DeniaSlamEchoEntity entity, float yaw, float partial,
                                 PoseStack pose, MultiBufferSource buffers, int light) {
        float age = entity.age(partial);
        if (age >= DeniaSlamEchoEntity.LIFETIME) return;
        Matrix4f matrix = pose.last().pose();
        ground(matrix, buffers.getBuffer(DeniaSlamEchoRenderTypes.GROUND), entity.radius(), DeniaSlamEchoEntity.groundOpacity(age));
        float radius = entity.shellRadius(age), alpha = DeniaSlamEchoEntity.shellOpacity(age);
        if (radius > .01F && alpha > 0 && !StarFantasyShaderCompat.isRenderingShaderShadowPass()) {
            boolean inside = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                    .distanceToSqr(entity.position().add(0, .035, 0)) < radius * radius;
            if (StarFantasyShaderCompat.usingShaderPack()) {
                StarFantasyTranslucentWorldRenderer.defer(pose, (restored, deferred) ->
                        drawShell(restored.last().pose(), deferred, radius, alpha, inside));
            } else {
                drawShell(matrix, buffers, radius, alpha, inside);
            }
        }
    }

    private static void drawShell(Matrix4f matrix, MultiBufferSource buffers, float radius, float alpha, boolean inside) {
        sphere(matrix, buffers.getBuffer(DeniaSlamEchoRenderTypes.SHELL), radius, alpha * SHELL_BODY_ALPHA_SCALE, false, inside);
        sphere(matrix, buffers.getBuffer(DeniaSlamEchoRenderTypes.SHELL_PATTERN), radius, alpha, true, inside);
    }

    private static void ground(Matrix4f matrix, VertexConsumer buffer, float radius, float alpha) {
        for (int ring = 0; ring < GROUND_RINGS.length - 1; ring++) {
            for (int segment = 0; segment < SEGMENTS; segment++) {
                float a = (float) (segment * Math.PI * 2 / SEGMENTS), b = (float) ((segment + 1) * Math.PI * 2 / SEGMENTS);
                groundVertex(matrix, buffer, radius, GROUND_RINGS[ring], a, alpha * GROUND_FADE[ring]);
                groundVertex(matrix, buffer, radius, GROUND_RINGS[ring], b, alpha * GROUND_FADE[ring]);
                groundVertex(matrix, buffer, radius, GROUND_RINGS[ring + 1], b, alpha * GROUND_FADE[ring + 1]);
                groundVertex(matrix, buffer, radius, GROUND_RINGS[ring + 1], a, alpha * GROUND_FADE[ring + 1]);
            }
        }
    }
    private static void groundVertex(Matrix4f matrix, VertexConsumer buffer, float radius, float fraction, float angle, float alpha) {
        float x = (float) Math.cos(angle) * fraction, z = (float) Math.sin(angle) * fraction;
        buffer.vertex(matrix, x * radius, .035F, z * radius).color(PATTERN_RED, PATTERN_GREEN, PATTERN_BLUE, alpha)
                .uv(x * .5F + .5F, z * .5F + .5F).uv2(FULL_BRIGHT).endVertex();
    }
    private static void sphere(Matrix4f matrix, VertexConsumer buffer, float radius, float alpha, boolean textured, boolean inside) {
        for (int latitude = 0; latitude < LATITUDES; latitude++) {
            for (int longitude = 0; longitude < LONGITUDES; longitude++) {
                float u0 = longitude / (float) LONGITUDES, u1 = (longitude + 1) / (float) LONGITUDES;
                float v0 = latitude / (float) LATITUDES, v1 = (latitude + 1) / (float) LATITUDES;
                if (inside) { float swap = u0; u0 = u1; u1 = swap; }
                sphereVertex(matrix, buffer, radius, u0, v0, alpha, textured);
                sphereVertex(matrix, buffer, radius, u0, v1, alpha, textured);
                sphereVertex(matrix, buffer, radius, u1, v1, alpha, textured);
                sphereVertex(matrix, buffer, radius, u1, v0, alpha, textured);
            }
        }
    }
    private static void sphereVertex(Matrix4f matrix, VertexConsumer buffer, float radius, float u, float v, float alpha, boolean textured) {
        double theta = u * Math.PI * 2, phi = (v - .5) * Math.PI;
        float x = (float) (Math.cos(theta) * Math.cos(phi)), y = (float) Math.sin(phi), z = (float) (Math.sin(theta) * Math.cos(phi));
        buffer.vertex(matrix, x * radius, y * radius + .035F, z * radius)
                .color(textured ? PATTERN_RED : SHELL_RED, textured ? PATTERN_GREEN : SHELL_GREEN,
                        textured ? PATTERN_BLUE : SHELL_BLUE, alpha);
        if (textured) buffer.uv(u * 2, v).uv2(FULL_BRIGHT);
        buffer.endVertex();
    }
}
