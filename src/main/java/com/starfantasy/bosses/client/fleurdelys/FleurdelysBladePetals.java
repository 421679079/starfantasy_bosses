package com.starfantasy.bosses.client.fleurdelys;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;

final class FleurdelysBladePetals {
    private static VertexBuffer opening, upper;

    static void close() {
        if (opening != null) opening.close();
        if (upper != null) upper.close();
        opening = upper = null;
    }

    static void draw(Matrix4f pose, MultiBufferSource.BufferSource batches, double time, float motionScale) {
        if (FleurdelysBladeMaterials.ribbon == null) return;
        double compress = FleurdelysBladeRenderer.smooth(2.83, 3.34, time);
        double gone = 1 - FleurdelysBladeRenderer.smooth(3.64, 3.71, time);
        batches.endBatch();
        for (int group = 0; group < 2; group++) {
            boolean first = group == 0;
            double appear = first ? FleurdelysBladeRenderer.smooth(.58, .98, time) : FleurdelysBladeRenderer.smooth(.78, 1.38, time);
            double dissolve = first ? FleurdelysBladeRenderer.smooth(1.20, 1.80, time) : FleurdelysBladeRenderer.smooth(.72, 1, compress);
            float opacity = (float)(appear * (1 - dissolve) * gone * .78);
            if (opacity <= .001f) continue;
            if (first && opening == null) opening = build(12);
            if (!first && upper == null) upper = build(18);
            var buffer = first ? opening : upper;
            var type = FleurdelysBladeMaterials.type("ribbon", "orbital_soft_glow");
            var shader = FleurdelysBladeMaterials.ribbon;
            type.setupRenderState();
            try {
                shader.safeGetUniform("uTime").set((float)time);
                shader.safeGetUniform("uOpening").set(first ? 1f : 0f);
                shader.safeGetUniform("uAppear").set((float)appear);
                shader.safeGetUniform("uCompress").set((float)compress);
                shader.safeGetUniform("uMotion").set(motionScale);
                shader.safeGetUniform("uOpacity").set(opacity);
                shader.safeGetUniform("uDissolve").set((float)dissolve);
                buffer.bind();
                buffer.drawWithShader(pose, RenderSystem.getProjectionMatrix(), shader);
            } finally {
                VertexBuffer.unbind();
                type.clearRenderState();
            }
        }
    }

    private static VertexBuffer build(int sheets) {
        var b = new BufferBuilder(sheets * 40 * 4 * 4 * 24);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int sheet = 0; sheet < sheets; sheet++)
            for (int row = 0; row < 40; row++)
                for (int col = 0; col < 4; col++)
                    for (int corner = 0; corner < 4; corner++) {
                        int r = row + (corner >= 2 ? 1 : 0);
                        int c = col + (corner == 1 || corner == 2 ? 1 : 0);
                        b.vertex(sheet, 0, 0).uv(c / 4f, r / 40f).color(255, 255, 255, 255).endVertex();
                    }
        var result = new VertexBuffer(VertexBuffer.Usage.STATIC);
        result.bind();
        try { result.upload(b.end()); } finally { VertexBuffer.unbind(); }
        return result;
    }
}
