package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.library.StarFantasyLibraryMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.entity.voidworm.VoidWormEffectEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class VoidWormEffectRenderer extends EntityRenderer<VoidWormEffectEntity> {
    private static final ResourceLocation[] FRAMES = new ResourceLocation[20];
    private static final ResourceLocation[] BLACK_FIRE = new ResourceLocation[5];
    static {
        for (int i = 0; i < FRAMES.length; i++) FRAMES[i] = StarFantasyLibraryMod.id(String.format(java.util.Locale.ROOT, "textures/effect/aleph1/aleph1_%02d.png", i + 1));
        for (int i = 0; i < BLACK_FIRE.length; i++) BLACK_FIRE[i] = new ResourceLocation("star_fantasy_library",
                String.format(java.util.Locale.ROOT, "textures/effect/black_fire/black_fire_%02d.png", i));
    }
    public VoidWormEffectRenderer(EntityRendererProvider.Context context) { super(context); shadowRadius = 0; }
    @Override public void render(VoidWormEffectEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        if (entity.isDeathBurst()) {
            int frame = (int)(entity.age(partial) / 2);
            if (frame < BLACK_FIRE.length) {
                pose.mulPose(entityRenderDispatcher.cameraOrientation());
                pose.mulPose(Axis.ZP.rotationDegrees(entity.burstRotation()));
                texturedQuad(pose, buffers, BLACK_FIRE[frame], entity.burstScale() / 2, 1);
            }
        } else if (entity.isAleph()) {
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            texturedQuad(pose, buffers, FRAMES[entity.frame(partial)],
                    com.starfantasy.bosses.entity.voidworm.VoidWormTuning.ALEPH_HALF_SIZE, 1);
        } else {
            float radius = entity.radius(partial);
            if (radius > 0.001) {
                pose.scale(radius, radius, radius);
                sphere(pose, buffers.getBuffer(VoidWormRenderTypes.CORE));
                pose.pushPose();
                pose.mulPose(entityRenderDispatcher.cameraOrientation());
                VertexConsumer glow = buffers.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
                ring(pose, glow, 1.0, 1.025, 1, 1, 1, 0.8F);
                pose.popPose();
                arcs(pose, glow, entity.age(partial));
            }
        }
        pose.popPose();
    }
    public static void texturedQuad(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, float size, float alpha) {
        VertexConsumer out = buffers.getBuffer(VoidWormRenderTypes.ALEPH.apply(texture));
        tex(out, pose, -size, -size, 0, 1, alpha); tex(out, pose, size, -size, 1, 1, alpha);
        tex(out, pose, size, size, 1, 0, alpha); tex(out, pose, -size, size, 0, 0, alpha);
    }
    private static void tex(VertexConsumer out, PoseStack pose, float x, float y, float u, float v, float alpha) {
        out.vertex(pose.last().pose(), x, y, 0).color(1, 1, 1, alpha).uv(u, v).endVertex();
    }
    private static Vec3 spherePoint(double lat, double lon, double r) {
        return new Vec3(Math.cos(lat) * Math.cos(lon) * r, Math.sin(lat) * r, Math.cos(lat) * Math.sin(lon) * r);
    }
    private static void sphere(PoseStack pose, VertexConsumer out) {
        sphere(pose,out,0,0,0);
    }
    static void sphere(PoseStack pose, VertexConsumer out,float red,float green,float blue) {
        for (int i = 0; i < 24; i++) for (int j = 0; j < 48; j++) {
            double a = -Math.PI / 2 + i * Math.PI / 24, b = a + Math.PI / 24;
            double c = j * Math.PI * 2 / 48, d = c + Math.PI * 2 / 48;
            vertex(out, pose, spherePoint(a, c, 1), red, green, blue, 1);
            vertex(out, pose, spherePoint(b, c, 1), red, green, blue, 1);
            vertex(out, pose, spherePoint(b, d, 1), red, green, blue, 1);
            vertex(out, pose, spherePoint(a, d, 1), red, green, blue, 1);
        }
    }
    static void ring(PoseStack pose, VertexConsumer out, double inner, double outer, float r, float g, float b, float alpha) {
        for (int i = 0; i < 96; i++) {
            double a = i * Math.PI * 2 / 96, c = (i + 1) * Math.PI * 2 / 96;
            vertex(out, pose, new Vec3(Math.cos(a) * inner, Math.sin(a) * inner, 0), r, g, b, alpha);
            vertex(out, pose, new Vec3(Math.cos(c) * inner, Math.sin(c) * inner, 0), r, g, b, alpha);
            vertex(out, pose, new Vec3(Math.cos(c) * outer, Math.sin(c) * outer, 0), r, g, b, 0);
            vertex(out, pose, new Vec3(Math.cos(a) * outer, Math.sin(a) * outer, 0), r, g, b, 0);
        }
    }
    private static void arcs(PoseStack pose, VertexConsumer out, float age) {
        arcs(pose,out,age,false);
    }
    static void arcs(PoseStack pose, VertexConsumer out, float age,boolean white) {
        for (int arc = 0; arc < 9; arc++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(arc * 71 + age * 1.5F));
            pose.mulPose(Axis.ZP.rotationDegrees(arc * 37));
            for (int step = 0; step < 32; step++) {
                double a = step * 0.07 + age * 0.04 + arc * 0.7;
                double b = a + 0.07;
                double latA = Math.sin(step * 2.31 + Math.floor(age / 2) + arc) * 0.025;
                double latB = Math.sin((step + 1) * 2.31 + Math.floor(age / 2) + arc) * 0.025;
                vertex(out, pose, spherePoint(latA - 0.007, a, 1.012), white?.025F:.6F, white?.08F:.15F, white?.5F:1, .9F);
                vertex(out, pose, spherePoint(latB - 0.007, b, 1.012), white?.08F:.9F, white?.22F:.5F, white?.75F:1, .9F);
                vertex(out, pose, spherePoint(latB + 0.007, b, 1.012), white?.08F:.9F, white?.22F:.5F, white?.75F:1, .9F);
                vertex(out, pose, spherePoint(latA + 0.007, a, 1.012), white?.025F:.6F, white?.08F:.15F, white?.5F:1, .9F);
            }
            pose.popPose();
        }
    }
    private static void vertex(VertexConsumer out, PoseStack pose, Vec3 p, float r, float g, float b, float a) {
        out.vertex(pose.last().pose(), (float)p.x, (float)p.y, (float)p.z).color(r, g, b, a).endVertex();
    }
    @Override public ResourceLocation getTextureLocation(VoidWormEffectEntity entity) { return FRAMES[0]; }
}
