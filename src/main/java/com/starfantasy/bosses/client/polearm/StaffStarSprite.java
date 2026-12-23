package com.starfantasy.bosses.client.polearm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;

final class StaffStarSprite {
    static final RenderType TEXTURE = StarFantasyBossEffectRenderTypes.pixelFx(
            StarFantasyBossesMod.id("textures/effect/staff_dash_star.png"));

    private StaffStarSprite() {}

    static void star(PoseStack pose, VertexConsumer out, float radius, int color, int highlight, float alpha) {
        sprite(pose, out, radius, color, alpha, 0);
        sprite(pose, out, radius * .57f, highlight, alpha * .72f, 0);
    }

    static void mote(PoseStack pose, VertexConsumer out, float radius, int color, float alpha) {
        sprite(pose, out, radius, color, alpha, .5f);
    }

    private static void sprite(PoseStack pose, VertexConsumer out, float r, int color, float alpha, float u) {
        int argb = ((int)(alpha * 255) << 24) | (color & 0xffffff);
        vertex(pose, out, -r, -r, u, 1, argb);
        vertex(pose, out, r, -r, u + .5f, 1, argb);
        vertex(pose, out, r, r, u + .5f, 0, argb);
        vertex(pose, out, -r, r, u, 0, argb);
    }

    private static void vertex(PoseStack pose, VertexConsumer out, float x, float y, float u, float v, int color) {
        out.vertex(pose.last().pose(), x, y, 0).color(color).uv(u, v).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
}
