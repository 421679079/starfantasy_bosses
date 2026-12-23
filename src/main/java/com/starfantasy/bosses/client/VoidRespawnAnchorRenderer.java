package com.starfantasy.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.block.VoidRespawnAnchorBlockEntity;
import com.starfantasy.library.vfx.client.StarFantasyDeferredWorldRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.joml.Matrix4f;

public final class VoidRespawnAnchorRenderer implements BlockEntityRenderer<VoidRespawnAnchorBlockEntity> {
    public VoidRespawnAnchorRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(VoidRespawnAnchorBlockEntity anchor, float partialTick, PoseStack stack,
                       MultiBufferSource buffers, int light, int overlay) {
        if (StarFantasyShaderCompat.isRenderingShaderShadowPass()) {
            return;
        }
        if (StarFantasyDeferredWorldRenderer.shouldDefer()) {
            StarFantasyDeferredWorldRenderer.defer(stack, (pose, deferredBuffers) -> {
                drawPortal(pose, deferredBuffers);
                deferredBuffers.endBatch(RenderType.endPortal());
            });
        } else {
            drawPortal(stack, buffers);
        }
    }

    private static void drawPortal(PoseStack stack, MultiBufferSource buffers) {
        Matrix4f pose = stack.last().pose();
        VertexConsumer vertices = buffers.getBuffer(RenderType.endPortal());
        float near = 2 / 16F, far = 14 / 16F, height = 12 / 16F;
        vertices.vertex(pose, near, height, near).endVertex();
        vertices.vertex(pose, near, height, far).endVertex();
        vertices.vertex(pose, far, height, far).endVertex();
        vertices.vertex(pose, far, height, near).endVertex();
    }
}
