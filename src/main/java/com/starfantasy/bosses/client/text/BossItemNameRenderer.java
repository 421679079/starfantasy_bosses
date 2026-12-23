package com.starfantasy.bosses.client.text;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.item.BossItemNameAnimation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class BossItemNameRenderer {
    private static final long START = System.nanoTime();
    private static final ResourceLocation WHITE = new ResourceLocation("starfantasy_bosses", "textures/gui/item_name_white.png");
    private static final Map<FormattedCharSequence, Boolean> MARKED = new WeakHashMap<>();
    private record Part(String text, Style style, BossItemNameAnimation.Effect effect) {}
    public static boolean hasEffect(FormattedCharSequence text) {
        Boolean cached = MARKED.get(text); if (cached != null) return cached;
        boolean[] found = {false};
        text.accept((index, style, code) -> { found[0] = BossItemNameAnimation.effect(style.getFont()) != null; return !found[0]; });
        if (MARKED.size() > 2048) MARKED.clear();
        MARKED.put(text, found[0]); return found[0];
    }
    public static int draw(Font font, FormattedCharSequence sequence, float x, float y, int color, boolean shadow,
                           Matrix4f pose, MultiBufferSource buffers, Font.DisplayMode mode, int background, int light) {
        List<Part> parts = new ArrayList<>();
        sequence.accept((index, style, code) -> {
            var effect = BossItemNameAnimation.effect(style.getFont());
            Style clean = effect == null ? style : style.withFont(Style.DEFAULT_FONT);
            String ch = new String(Character.toChars(code));
            if (effect == null && !parts.isEmpty()) {
                var last = parts.get(parts.size() - 1);
                if (last.effect == null && last.style.equals(clean)) {
                    parts.set(parts.size() - 1, new Part(last.text + ch, clean, null)); return true;
                }
            }
            parts.add(new Part(ch, clean, effect)); return true;
        });
        double seconds = (System.nanoTime() - START) / 1_000_000_000.0;
        float[] widths = new float[parts.size()]; float total = 0;
        for (int i = 0; i < parts.size(); i++) {
            var p = parts.get(i); widths[i] = font.getSplitter().stringWidth(FormattedCharSequence.forward(p.text, p.style)); total += widths[i];
        }
        if (background != 0) background(buffers, pose, mode, x, y, total, background, light);
        float pen = x, titleStart = x; int glyph = 0;
        BossItemNameAnimation.Effect previous = null;
        for (int i = 0; i < parts.size(); i++) {
            Part p = parts.get(i);
            if (p.effect == null) {
                font.drawInBatch(FormattedCharSequence.forward(p.text, p.style), pen, y, color, shadow, pose, buffers, mode, 0, light);
                previous = null;
            } else {
                if (!p.effect.equals(previous)) { titleStart = pen; glyph = 0; }
                int index = glyph++;
                float lift = BossItemNameAnimation.lift(p.effect, index, seconds);
                int base = p.effect.rainbow() ? BossItemNameAnimation.rainbow(index, seconds)
                        : p.style.getColor() == null ? color & 0xffffff : p.style.getColor().getValue();
                float origin = titleStart;
                MultiBufferSource tinted = type -> new TintVertices(buffers.getBuffer(type), p.effect, base, origin, y + lift, seconds);
                font.drawInBatch(FormattedCharSequence.forward(p.text, p.style.withColor(0xffffff)), pen, y + lift, color, shadow, pose, tinted, mode, 0, light);
                previous = p.effect;
            }
            pen += widths[i];
        }
        return (int) pen + (shadow ? 1 : 0);
    }
    private static void background(MultiBufferSource buffers, Matrix4f pose, Font.DisplayMode mode, float x, float y, float width, int argb, int light) {
        RenderType type = switch (mode) { case SEE_THROUGH -> RenderType.textSeeThrough(WHITE); case POLYGON_OFFSET -> RenderType.textPolygonOffset(WHITE); default -> RenderType.text(WHITE); };
        var v = buffers.getBuffer(type);
        int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255, a = argb >>> 24;
        v.vertex(pose, x - 1, y - 1, .01f).color(r,g,b,a).uv(0,0).uv2(light).endVertex();
        v.vertex(pose, x - 1, y + 9, .01f).color(r,g,b,a).uv(0,1).uv2(light).endVertex();
        v.vertex(pose, x + width + 1, y + 9, .01f).color(r,g,b,a).uv(1,1).uv2(light).endVertex();
        v.vertex(pose, x + width + 1, y - 1, .01f).color(r,g,b,a).uv(1,0).uv2(light).endVertex();
    }
    private static final class TintVertices implements VertexConsumer {
        private final VertexConsumer delegate;
        private final BossItemNameAnimation.Effect effect;
        private final int base;
        private final float originX, originY;
        private final double seconds;
        private double vx, vy;
        TintVertices(VertexConsumer delegate, BossItemNameAnimation.Effect effect, int base, float x, float y, double seconds) {
            this.delegate=delegate; this.effect=effect; this.base=base; originX=x; originY=y; this.seconds=seconds;
        }
        @Override public VertexConsumer vertex(Matrix4f pose, float x, float y, float z) { vx=x; vy=y; delegate.vertex(pose,x,y,z); return this; }
        @Override public VertexConsumer vertex(double x,double y,double z) { vx=x; vy=y; delegate.vertex(x,y,z); return this; }
        @Override public VertexConsumer color(int r,int g,int b,int a) {
            int rgb=BossItemNameAnimation.color(effect,base,vx-originX,vy-originY,seconds);
            float dim=Math.max(r,Math.max(g,b))/255f;
            delegate.color((int)((rgb>>16&255)*dim),(int)((rgb>>8&255)*dim),(int)((rgb&255)*dim),a); return this;
        }
        @Override public VertexConsumer uv(float u,float v) { delegate.uv(u,v); return this; }
        @Override public VertexConsumer overlayCoords(int u,int v) { delegate.overlayCoords(u,v); return this; }
        @Override public VertexConsumer uv2(int u,int v) { delegate.uv2(u,v); return this; }
        @Override public VertexConsumer normal(float x,float y,float z) { delegate.normal(x,y,z); return this; }
        @Override public VertexConsumer normal(Matrix3f pose,float x,float y,float z) { delegate.normal(pose,x,y,z); return this; }
        @Override public void endVertex() { delegate.endVertex(); }
        @Override public void defaultColor(int r,int g,int b,int a) { delegate.defaultColor(r,g,b,a); }
        @Override public void unsetDefaultColor() { delegate.unsetDefaultColor(); }
    }
    private BossItemNameRenderer() {}
}
