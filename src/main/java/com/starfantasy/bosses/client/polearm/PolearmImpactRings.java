package com.starfantasy.bosses.client.polearm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.library.StarFantasyLibraryMod;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class PolearmImpactRings {
    private PolearmImpactRings() {}

    private static final RenderType[] RING_FRAMES = new RenderType[8];
    static {
        for (int i = 0; i < RING_FRAMES.length; ++i) {
            RING_FRAMES[i] = RenderType.entityTranslucent(StarFantasyLibraryMod.id(
                    "textures/particle/white_ring/white_ring_0" + i + ".png"));
        }
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, int age, int color) {
        ring(pose, buffers, color, age, .59375F, 1.275F);
        ring(pose, buffers, color, age - 1, 1.0625F, 1.02F);
        ring(pose, buffers, color, age - 2, 1.625F, .765F);
    }

    private static void ring(PoseStack pose, MultiBufferSource buffers, int color, int index, float distance, float r) {
        if (index < 0 || index >= RING_FRAMES.length) return;
        VertexConsumer out = buffers.getBuffer(RING_FRAMES[index]);
        vertex(out, pose, color, -r, -r, -distance, 0, 1);
        vertex(out, pose, color, -r, r, -distance, 0, 0);
        vertex(out, pose, color, r, r, -distance, 1, 0);
        vertex(out, pose, color, r, -r, -distance, 1, 1);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, int color, float x, float y, float z, float u, float v) {
        out.vertex(pose.last().pose(), x, y, z).color(0xff000000 | color).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.last().normal(), 0, 0, -1).endVertex();
    }
}
