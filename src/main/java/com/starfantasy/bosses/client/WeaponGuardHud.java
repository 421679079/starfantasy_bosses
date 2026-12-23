package com.starfantasy.bosses.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

final class WeaponGuardHud {
    private static final ResourceLocation GUARD = StarFantasyBossesMod.id("textures/gui/cooldown/guard.png");
    private static final int TEXTURE_SIZE = 64;
    private static final float BADGE_SIZE = 22F * .8F;
    private static final float BADGE_INSET = (22F - BADGE_SIZE) / 2;

    private WeaponGuardHud() {}

    static void draw(GuiGraphics g, int x, int y, float cooldown, boolean open) {
        g.flush();
        g.pose().pushPose();
        g.pose().translate(x + BADGE_INSET, y + BADGE_INSET, 0);
        g.pose().scale(BADGE_SIZE / TEXTURE_SIZE, BADGE_SIZE / TEXTURE_SIZE, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(GUARD, 0, 0, TEXTURE_SIZE, TEXTURE_SIZE, 0F, 0F, 32, 32, 32, 32);
        if (cooldown > 0) drawCooldown(g, Math.min(1, cooldown));
        if (open) drawProtection(g, 1);
        g.flush();
        RenderSystem.disableBlend();
        g.pose().popPose();
    }

    private static void drawProtection(GuiGraphics g, float remaining) {
        double end = remaining * Math.PI * 2;
        ring(g, end, 34.5F, 38F, 0x2491E6FF);
        ring(g, end, 32F, 35F, 0x7091E6FF);
        ring(g, end, 30.5F, 33.5F, 0xFF91E6FF);
        ring(g, end, 29.5F, 30.5F, 0xFFEAFAFF);
    }
    private static void ring(GuiGraphics g, double end, float inner, float outer, int color) {
        Matrix4f pose = g.pose().last().pose();
        VertexConsumer vertices = g.bufferSource().getBuffer(RenderType.gui());
        int segments = Math.max(1, (int)Math.ceil(end / (Math.PI * 2) * 128));
        for (int i = 0; i < segments; i++) {
            double a = end * i / segments;
            double b = end * (i + 1) / segments;
            point(vertices, pose, a, outer, color);
            point(vertices, pose, a, inner, color);
            point(vertices, pose, b, inner, color);
            point(vertices, pose, b, outer, color);
        }
    }
    private static void point(VertexConsumer vertices, Matrix4f pose, double angle, float radius, int color) {
        vertices.vertex(pose, 32 + (float)Math.sin(angle) * radius, 32 - (float)Math.cos(angle) * radius, 0)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
    }
    private static void drawCooldown(GuiGraphics g, float cooldown) {
        Matrix4f pose = g.pose().last().pose();
        VertexConsumer vertices = g.bufferSource().getBuffer(RenderType.gui());
        for (int row = 0; row < TEXTURE_SIZE; row++) {
            int runStart = 0, last = color(0, row, cooldown);
            for (int col = 1; col <= TEXTURE_SIZE; col++) {
                int next = col == TEXTURE_SIZE ? 0 : color(col, row, cooldown);
                if (next != last || col == TEXTURE_SIZE) {
                    if (last != 0) {
                        int r = last >> 16 & 255, b = last & 255, green = last >> 8 & 255, a = last >>> 24;
                        vertices.vertex(pose, runStart, row, 0).color(r, green, b, a).endVertex();
                        vertices.vertex(pose, runStart, row + 1, 0).color(r, green, b, a).endVertex();
                        vertices.vertex(pose, col, row + 1, 0).color(r, green, b, a).endVertex();
                        vertices.vertex(pose, col, row, 0).color(r, green, b, a).endVertex();
                    }
                    runStart = col; last = next;
                }
            }
        }
    }
    private static int color(int col, int row, float cooldown) {
        double dx = col - 31.5, dy = row - 31.5, distance = dx * dx + dy * dy;
        if (distance > 30 * 30) return 0;
        double angle = (Math.atan2(dx, -dy) + Math.PI * 2) % (Math.PI * 2);
        if (angle >= cooldown * Math.PI * 2) return 0;
        return distance > 26 * 26 ? 0xAA434C58 : 0x400E1722;
    }
}
