package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.entity.voidworm.VoidWormCoreLayout;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormCoreLaser;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import java.util.ArrayList;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

final class VoidWormCoreRenderer {
    private static final ResourceLocation STARFIELD = StarFantasyBossesMod.id("textures/entity/denia_black_hole_starfield.png");
    private static final ResourceLocation BODY = StarFantasyBossesMod.id("textures/entity/void_worm/xudan_atlas.png");
    private static final ResourceLocation BODY_GLOW = StarFantasyBossesMod.id("textures/entity/void_worm/xudan_emissive.png");
    private static final float[] SPHERE = sphereMesh();
    private static final float[][] ARMOR = armorMeshes();
    private static final Vec3[] ARMOR_EXPANSION = armorExpansionOffsets();

    private static Vec3[] armorExpansionOffsets() {
        Vec3[] offsets = new Vec3[ARMOR.length];
        for (int i = 0; i < offsets.length; i++) {
            double[][] middle = section(7, i / VoidWormCoreLayout.SHARDS_PER_BAND, i % VoidWormCoreLayout.SHARDS_PER_BAND);
            Vec3 center = Vec3.ZERO;
            for (double[] point : middle) center = center.add(vector(point).scale(1.0 / middle.length));
            offsets[i] = center.normalize().scale(Math.max(0, center.length() - 1));
        }
        return offsets;
    }

    private static float[][] armorMeshes() {
        float[][] meshes = new float[VoidWormCoreLayout.ARMOR_BANDS * VoidWormCoreLayout.SHARDS_PER_BAND][];
        for (int i = 0; i < meshes.length; i++) meshes[i] = armorMesh(i / VoidWormCoreLayout.SHARDS_PER_BAND, i % VoidWormCoreLayout.SHARDS_PER_BAND);
        return meshes;
    }

    static void render(VoidWormEntity entity, float partial, PoseStack pose, MultiBufferSource buffers,
                       Quaternionf camera, int light) {
        float scale = entity.coreScale(partial);
        if (scale < 0.001F) return;
        float age = entity.level().getGameTime() % 72000 + partial;
        float radius = (float)VoidWormCoreLayout.RADIUS * scale;
        float attackAge = entity.coreAttackAge(partial);
        float heart = VoidWormCoreLaser.heart(attackAge, age);
        pose.pushPose();
        pose.scale(radius, radius, radius);

        pose.pushPose();
        orient(pose, entity, partial);
        armor(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(BODY)), age + entity.coreArmorExtra(partial), attackAge, light);
        armor(pose, buffers.getBuffer(RenderType.eyes(BODY_GLOW)), age + entity.coreArmorExtra(partial), attackAge, LightTexture.FULL_BRIGHT);
        pose.popPose();
        float energyScale=entity.coreEnergyScale(partial)*entity.attachedCoreScale(partial);
        if(energyScale>.001F){
            pose.pushPose();pose.scale(energyScale,energyScale,energyScale);
            energy(pose, buffers, camera, heart, age, VoidWormCoreLaser.charge(attackAge));
            pose.popPose();
        }
        if (attackAge >= 0) VoidWormCoreChargeVfx.coils(pose, buffers, age, entity.getId(), VoidWormCoreLaser.fade(attackAge));
        pose.popPose();
        if (VoidWormCoreLaser.charge(attackAge) > 0) VoidWormCoreChargeVfx.star(entity.getId(), age, pose, buffers, 5);
    }

    static void detached(PoseStack pose,MultiBufferSource buffers,Quaternionf camera,float age,float growth,int light) {
        detached(pose,buffers,camera,age,growth,1,light);
    }
    static void detached(PoseStack pose,MultiBufferSource buffers,Quaternionf camera,float age,float growth,float alpha,int light) {
        if(growth<.001F||alpha<.001F)return;
        float radius=(float)com.starfantasy.bosses.entity.voidworm.VoidWormCorePatrol.RADIUS*growth;
        pose.pushPose();pose.scale(radius,radius,radius);
        energy(pose,buffers,camera,VoidWormCoreLaser.heart(-1,age),age,0,false,alpha);
        pose.popPose();
    }

    static void satellite(PoseStack pose, MultiBufferSource buffers, Quaternionf camera, float age, float scale, boolean firing, int seed) {
        pose.pushPose();
        float radius = (float)VoidWormCoreLayout.RADIUS * .5F * scale;
        pose.scale(radius, radius, radius);
        energy(pose, buffers, camera, .7F + .2F * (float)Math.sin(age * Math.PI / 5), age, firing ? 1 : 0);
        if (firing) VoidWormCoreChargeVfx.coils(pose, buffers, age, seed, 1);
        pose.popPose();
        if (firing) VoidWormCoreChargeVfx.star(seed, age, pose, buffers, 2.5F * scale);
    }

    private static void energy(PoseStack pose, MultiBufferSource buffers, Quaternionf camera, float heart, float age, float charged) {
        energy(pose,buffers,camera,heart,age,charged,false);
    }

    static void whiteHole(PoseStack pose,MultiBufferSource buffers,Quaternionf camera,float heart,float age){
        energy(pose,buffers,camera,heart,age,0,true);
    }

    static void electromagneticBlast(PoseStack pose,MultiBufferSource buffers,float age,float fade,boolean inside){
        var shell=buffers.getBuffer(StarFantasyBossEffectRenderTypes.translucentBeam());
        Matrix4f matrix=pose.last().pose();
        for(int quad=0;quad<SPHERE.length;quad+=20)for(int vertex=0;vertex<4;vertex++){
            int i=quad+(inside?3-vertex:vertex)*5;
            float tint=.5F+.5F*SPHERE[i+1];
            shell.vertex(matrix,SPHERE[i],SPHERE[i+1],SPHERE[i+2])
                    .color(.58F+.2F*tint,.80F+.14F*tint,1F,.5F*fade).endVertex();
        }
        var arcs=buffers.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
        for(int arc=0;arc<12;arc++){
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(arc*71+age*2));
            pose.mulPose(Axis.ZP.rotationDegrees(arc*39));
            lightning(arcs,pose,age*2,arc,fade);
            pose.popPose();
        }
    }
    static void executionSphere(PoseStack pose,MultiBufferSource buffers,float age) {
        pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(age*.35F));
        var out=buffers.getBuffer(RenderType.entityTranslucentEmissive(STARFIELD));
        for(int i=0;i<SPHERE.length;i+=5)
            textured(out,pose,SPHERE[i],SPHERE[i+1],SPHERE[i+2],SPHERE[i],SPHERE[i+1],SPHERE[i+2],
                    SPHERE[i+3],SPHERE[i+4],.55F,.35F,.85F,.96F,LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static void energy(PoseStack pose, MultiBufferSource buffers, Quaternionf camera, float heart, float age, float charged, boolean purpleArcs) {
        energy(pose,buffers,camera,heart,age,charged,purpleArcs,1);
    }
    private static void energy(PoseStack pose, MultiBufferSource buffers, Quaternionf camera, float heart, float age, float charged, boolean purpleArcs,float alpha) {
        if(StarFantasyTranslucentWorldRenderer.shouldDefer()) {
            var rotation=new Quaternionf(camera);
            StarFantasyTranslucentWorldRenderer.defer(pose,(restored,sorted)->energy(restored,sorted,rotation,heart,age,charged,purpleArcs,alpha));return;
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(age * 0.25F));
        pose.scale(heart, heart, heart);
        VertexConsumer texture = buffers.getBuffer(RenderType.entityTranslucentEmissive(STARFIELD));
        for (int i = 0; i < SPHERE.length; i += 5)
            textured(texture, pose, SPHERE[i], SPHERE[i + 1], SPHERE[i + 2], SPHERE[i], SPHERE[i + 1], SPHERE[i + 2],
                    SPHERE[i + 3], SPHERE[i + 4], 0.68F, 0.72F, 0.85F, VoidWormCoreLayout.INNER_ALPHA*alpha, LightTexture.FULL_BRIGHT);
        pose.popPose();

        VertexConsumer glow = buffers.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
        pose.pushPose();
        pose.mulPose(camera);
        float pulse = (0.90F + (heart - VoidWormCoreLayout.INNER_RADIUS_RATIO) * 2)*alpha;
        float shellStart = Math.max(.80F, heart * 1.02F);
        halo(glow, pose, heart * 1.015, shellStart, 0.26F * pulse, 0.12F * pulse);
        halo(glow, pose, shellStart, 0.94, 0.12F * pulse, 0.38F * pulse);
        halo(glow, pose, 0.94, 1.045, 0.70F * pulse, 0.55F * pulse);
        halo(glow, pose, 1.045, 1.12, 0.25F * pulse, 0);
        Matrix4f matrix = pose.last().pose();
        for (int i = 0; i < SPHERE.length; i += 5) {
            float edge = 1 - Math.abs(SPHERE[i + 2]);
            point(glow, matrix, SPHERE[i], SPHERE[i + 1], SPHERE[i + 2], (0.025F + edge * edge * 0.045F)*alpha);
        }
        pose.popPose();

        pose.pushPose();
        float arcReach = 1 + charged * (.20F + .12F * (float)Math.sin(age * .5));
        pose.scale(arcReach, arcReach, arcReach);
        if(purpleArcs)VoidWormEffectRenderer.arcs(pose,glow,age,false);
        else for (int arc = 0; arc < 7; arc++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(arc * 71 + age * 0.25F));
            pose.mulPose(Axis.ZP.rotationDegrees(arc * 39));
            lightning(glow, pose, age, arc,alpha);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void orient(PoseStack pose, VoidWormEntity entity, float partial) {
        pose.mulPose(Axis.YP.rotationDegrees(180 - entity.renderYaw(partial)));
        pose.mulPose(Axis.XP.rotationDegrees(-entity.renderPitch(partial)));
    }

    private static void armor(PoseStack pose, VertexConsumer out, float age, float attackAge, int light) {
        for (int fragment = 0; fragment < ARMOR.length; fragment++) {
            pose.pushPose();
            int band = fragment / VoidWormCoreLayout.SHARDS_PER_BAND;
            pose.mulPose(Axis.ZP.rotationDegrees(VoidWormCoreLayout.armorRotationDegrees(band, age)));
            Vec3 shift = ARMOR_EXPANSION[fragment].scale(VoidWormCoreLaser.armorExpansion(attackAge));
            pose.translate(shift.x, shift.y, shift.z + .025 * Math.sin(age * Math.PI / 80 + band * 2));
            float[] mesh = ARMOR[fragment];
            for (int i = 0; i < mesh.length; i += 8)
                textured(out, pose, mesh[i], mesh[i + 1], mesh[i + 2], mesh[i + 3], mesh[i + 4], mesh[i + 5],
                        mesh[i + 6], mesh[i + 7], 1, 1, 1, 1, light);
            pose.popPose();
        }
    }

    private static void textured(VertexConsumer out, PoseStack pose, float x, float y, float z,
                                 float nx, float ny, float nz, float u, float v,
                                 float r, float g, float b, float alpha, int light) {
        out.vertex(pose.last().pose(), x, y, z).color(r, g, b, alpha).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.last().normal(), nx, ny, nz).endVertex();
    }

    private static void halo(VertexConsumer out, PoseStack pose, double inner, double outer, float innerAlpha, float outerAlpha) {
        Matrix4f matrix = pose.last().pose();
        for (int i = 0; i < 96; i++) {
            double a = i * Math.PI / 48, b = (i + 1) * Math.PI / 48;
            point(out, matrix, Math.cos(a) * inner, Math.sin(a) * inner, 0, innerAlpha);
            point(out, matrix, Math.cos(b) * inner, Math.sin(b) * inner, 0, innerAlpha);
            point(out, matrix, Math.cos(b) * outer, Math.sin(b) * outer, 0, outerAlpha);
            point(out, matrix, Math.cos(a) * outer, Math.sin(a) * outer, 0, outerAlpha);
        }
    }

    private static void lightning(VertexConsumer out, PoseStack pose, float age, int arc) {
        lightning(out,pose,age,arc,1F);
    }

    private static void lightning(VertexConsumer out, PoseStack pose, float age, int arc,float fade) {
        Matrix4f matrix = pose.last().pose();
        float alpha = (0.48F + 0.24F * (float)Math.sin(age * 0.31 + arc * 2.7))*fade;
        double flicker = Math.floor(age / 3);
        for (int i = 0; i < 28; i++) {
            double a = i * 0.046 + age * 0.009 + arc, b = a + 0.046;
            double latA = Math.sin(i * 2.31 + flicker + arc) * 0.027;
            double latB = Math.sin((i + 1) * 2.31 + flicker + arc) * 0.027;
            ribbon(out, matrix, latA, latB, a, b, 0.009, alpha * 0.14F);
            ribbon(out, matrix, latA, latB, a, b, 0.0022, alpha);
            if (i == 8 || i == 19) ribbon(out, matrix, latA, latA + 0.10, a, a + 0.085, 0.0016, alpha * 0.7F);
        }
    }

    private static void ribbon(VertexConsumer out, Matrix4f matrix, double latA, double latB,
                               double a, double b, double width, float alpha) {
        surface(out, matrix, latA - width, a, alpha); surface(out, matrix, latB - width, b, alpha);
        surface(out, matrix, latB + width, b, alpha); surface(out, matrix, latA + width, a, alpha);
    }

    private static void surface(VertexConsumer out, Matrix4f matrix, double lat, double lon, float alpha) {
        point(out, matrix, Math.cos(lat) * Math.cos(lon) * 1.004, Math.sin(lat) * 1.004, Math.cos(lat) * Math.sin(lon) * 1.004, alpha);
    }

    private static void point(VertexConsumer out, Matrix4f matrix, double x, double y, double z, float alpha) {
        out.vertex(matrix, (float)x, (float)y, (float)z).color(1F, 1F, 1F, alpha).endVertex();
    }

    private static float[] sphereMesh() {
        var mesh = new Floats();
        for (int lat = 0; lat < 24; lat++) for (int lon = 0; lon < 48; lon++) {
            sphereVertex(mesh, lat, lon); sphereVertex(mesh, lat + 1, lon);
            sphereVertex(mesh, lat + 1, lon + 1); sphereVertex(mesh, lat, lon + 1);
        }
        return mesh.build();
    }

    private static void sphereVertex(Floats mesh, int lat, int lon) {
        double a = -Math.PI / 2 + lat * Math.PI / 24, b = lon * Math.PI / 24;
        mesh.add(Math.cos(a) * Math.cos(b), Math.sin(a), Math.cos(a) * Math.sin(b), lon / 48.0, 1 - lat / 24.0);
    }

    private static float[] armorMesh(int band, int shard) {
        var mesh = new Floats();
            for (int i = 0; i < 14; i++) {
                double[][] p = section(i, band, shard), q = section(i + 1, band, shard);
                for (int face = 0; face < 6; face++) {
                    int next = (face + 1) % 6;
                    quad(mesh, p[face], q[face], q[next], p[next], i);
                }
                if (i == 0 || i == 13) {
                    double[][] end = i == 0 ? p : q;
                    for (int face = 1; face < 5; face++) quad(mesh, end[0], end[face], end[face + 1], end[0], i);
                }
            }
        return mesh.build();
    }

    private static double[][] section(int step, int band, int shard) {
        double t = step / 14.0;
        double sector = Math.PI * 2 / VoidWormCoreLayout.SHARDS_PER_BAND;
        double start = shard * sector + 0.08 + (shard % 2) * 0.025;
        double length = sector * (0.79 + (shard % 3) * 0.03);
        double angle = start + t * length;
        double tip = Math.min(1, 0.40 + Math.min(step, 14 - step) * 0.35);
        double chip = 0.77 + Math.floorMod(step * 7 + band * 5 + shard * 3, 5) * 0.06;
        double width = (shard % 3 == 2 ? 0.23 : 0.28) * tip * chip, bevel = 0.02;
        double radial = band == 1 ? 1.16 : band == 0 ? 0.96 : 0.92;
        double axial = band == 0 ? -0.60 : band == 1 ? 0.04 : 0.62;
        radial += (shard % 3) * 0.015;
        axial += Math.sin(t * Math.PI) * (shard % 3 - 1) * 0.04;
        double[][] cross = {{-0.035, -width}, {0.03, -width}, {0.055, -width + bevel},
                {0.055, width - bevel}, {0.03, width}, {-0.035, width}};
        double[][] result = new double[6][3];
        for (int i = 0; i < 6; i++) {
            double r = radial + cross[i][0];
            result[i] = new double[]{r * Math.cos(angle), r * Math.sin(angle), axial + cross[i][1]};
        }
        return result;
    }

    private static void quad(Floats mesh, double[] a, double[] b, double[] c, double[] d, int step) {
        Vec3 normal = vector(b).subtract(vector(a)).cross(vector(c).subtract(vector(a))).normalize();
        if (normal.lengthSqr() < 1e-9) normal = new Vec3(1, 0, 0);
        double v0 = 0.5 + (step % 5) * 0.05, v1 = v0 + 0.05;
        armorVertex(mesh, a, normal, 0, v0); armorVertex(mesh, b, normal, 0, v1);
        armorVertex(mesh, c, normal, 0.25, v1); armorVertex(mesh, d, normal, 0.25, v0);
    }

    private static Vec3 vector(double[] p) { return new Vec3(p[0], p[1], p[2]); }
    private static void armorVertex(Floats mesh, double[] p, Vec3 n, double u, double v) {
        mesh.add(p[0], p[1], p[2], n.x, n.y, n.z, u, v);
    }

    private static final class Floats {
        private final ArrayList<Float> values = new ArrayList<>();
        void add(double... data) { for (double value : data) values.add((float)value); }
        float[] build() {
            float[] result = new float[values.size()];
            for (int i = 0; i < result.length; i++) result[i] = values.get(i);
            return result;
        }
    }

    private VoidWormCoreRenderer() {}
}
