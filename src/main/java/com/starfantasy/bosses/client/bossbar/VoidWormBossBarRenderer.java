package com.starfantasy.bosses.client.bossbar;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;

public final class VoidWormBossBarRenderer {
    private static final ResourceLocation EMPTY = StarFantasyBossesMod.id("textures/gui/void_worm/empty.png");
    private static final ResourceLocation FILL = StarFantasyBossesMod.id("textures/gui/void_worm/fill.png");
    private static final float WIDTH = 1086, HEIGHT = 180;
    private static final float GAUGE_X = 137.5F, GAUGE_WIDTH = 811;
    private static final int[] NAME_COLORS = {0x78b8e6, 0xb6dfff, 0xeffaff};

    private VoidWormBossBarRenderer() {}

    public static void onBossEventProgress(CustomizeGuiOverlayEvent.BossEventProgress event) {
        var mc = Minecraft.getInstance();
        event.setCanceled(true);
        if (mc.options.hideGui) { event.setIncrement(0); return; }
        var g = event.getGuiGraphics();
        float pixel = (float)(com.starfantasy.bosses.config.BossHudScale.forWidth(mc.getWindow().getWidth()) / mc.getWindow().getGuiScale());
        float width = Math.min(640 * pixel, mc.getWindow().getGuiScaledWidth() - 12F);
        float scale = width / WIDTH, height = HEIGHT * scale;
        String name = event.getBossEvent().getName().getString();
        float fontScale = Math.min(3 * pixel, width / Math.max(1, mc.font.width(name)));
        float nameHeight = mc.font.lineHeight * fontScale;
        float top = event.getY() - 12 + 18 * pixel;
        float x = (mc.getWindow().getGuiScaledWidth() - width) / 2F;
        float y = top + nameHeight + 8 * pixel;
        event.setIncrement(Mth.ceil(nameHeight + height + 24 * pixel));

        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        quad(g, EMPTY, x, y, width, height, 1);
        float progress = Mth.clamp(event.getBossEvent().getProgress(), 0, 1);
        if (progress > 0) {
            float right = (GAUGE_X + GAUGE_WIDTH * progress) / WIDTH;
            quad(g, FILL, x, y, width * right, height, right);
        }
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        drawName(g, name, x + width / 2, top, fontScale, Util.getMillis() / 1000.0);
        g.flush();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static void quad(GuiGraphics g, ResourceLocation texture, float x, float y,
                             float width, float height, float u1) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, texture);
        var b = Tesselator.getInstance().getBuilder();
        var m = g.pose().last().pose();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        b.vertex(m, x, y + height, 0).uv(0, 1).color(255, 255, 255, 255).endVertex();
        b.vertex(m, x + width, y + height, 0).uv(u1, 1).color(255, 255, 255, 255).endVertex();
        b.vertex(m, x + width, y, 0).uv(u1, 0).color(255, 255, 255, 255).endVertex();
        b.vertex(m, x, y, 0).uv(0, 0).color(255, 255, 255, 255).endVertex();
        BufferUploader.drawWithShader(b.end());
    }

    private static void drawName(GuiGraphics g, String name, float center, float top,
                                 float scale, double seconds) {
        var font = Minecraft.getInstance().font;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(center - font.width(name) * scale / 2, top, 0);
        pose.scale(scale, scale, 1);
        int pen = 0;
        for (int code : name.codePoints().toArray()) {
            String glyph = new String(Character.toChars(code));
            int width = font.width(glyph);
            g.drawString(font, glyph, pen, 0, 0xff000000 | nameColor(pen + width * .5, seconds), true);
            pen += width;
        }
        pose.popPose();
    }

    private static int nameColor(double x, double seconds) {
        double p = (1 + Math.cos(x * .13 - seconds * 2.7)) * .5;
        p = p * p * (3 - 2 * p);
        int part = p < .5 ? 0 : 1;
        double t = p < .5 ? p * 2 : p * 2 - 1;
        int color = 0;
        for (int shift : new int[]{16, 8, 0})
            color |= (int)Math.round(Mth.lerp(t, (NAME_COLORS[part] >> shift) & 255,
                    (NAME_COLORS[part + 1] >> shift) & 255)) << shift;
        return color;
    }
}
