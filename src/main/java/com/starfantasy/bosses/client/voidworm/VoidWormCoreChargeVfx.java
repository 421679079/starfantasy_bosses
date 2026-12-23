package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.library.vfx.client.StarFantasyStarArrowVisualRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class VoidWormCoreChargeVfx {
    static void star(int seed, float age, PoseStack pose, MultiBufferSource buffers, float scale) {
        StarFantasyStarArrowVisualRenderer.renderCenterStar(seed, (int)age, Vec3.ZERO, age - (int)age,
                Minecraft.getInstance().gameRenderer.getMainCamera(), pose, buffers, 1, 1, 1, scale, 36);
    }
    static void coils(PoseStack pose, MultiBufferSource buffers, float age, int seed, float alpha) {
        if (alpha <= 0) return;
        VertexConsumer out = buffers.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
        for (int coil = 0; coil < 2; coil++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(Math.floorMod(seed * 71 + coil * 139, 360) + age * (coil == 0 ? 2.7F : -3.1F)));
            pose.mulPose(Axis.XP.rotationDegrees(Math.floorMod(seed * 31 + coil * 97, 180) + age * (coil == 0 ? 1.6F : 2.1F)));
            Matrix4f matrix = pose.last().pose();
            double r = 1.3 + coil * .14;
            for (int pass = 0; pass < 2; pass++) for (int i = 0; i < 96; i++) {
                double a = i * Math.PI / 48, b = (i+1) * Math.PI / 48;
                double w = pass == 0 ? .028 : .006;
                float opacity = alpha * (pass == 0 ? .16F : .95F);
                point(out,matrix,Math.cos(a)*(r-w),Math.sin(a)*(r-w),0,opacity);
                point(out,matrix,Math.cos(b)*(r-w),Math.sin(b)*(r-w),0,opacity);
                point(out,matrix,Math.cos(b)*(r+w),Math.sin(b)*(r+w),0,opacity);
                point(out,matrix,Math.cos(a)*(r+w),Math.sin(a)*(r+w),0,opacity);
            }
            pose.popPose();
        }
    }
    static void point(VertexConsumer out, Matrix4f matrix, double x, double y, double z, float alpha) {
        out.vertex(matrix,(float)x,(float)y,(float)z).color(1F,1F,1F,alpha).endVertex();
    }
    private VoidWormCoreChargeVfx() {}
}
