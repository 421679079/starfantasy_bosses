package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.library.vfx.client.StarFantasyVfxRenderTypes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class DeniaArenaBoundaryRenderer {
    private static final ResourceLocation TEXTURE =
            StarFantasyBossesMod.id("textures/entity/denia_laser_boundary.png");
    private static final int WALL_TILES = 10;

    void render(DeniaEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        if (!entity.isArenaActive()) {
            return;
        }

        Vec3 renderPosition = new Vec3(
                Mth.lerp(partialTick, entity.xo, entity.getX()),
                Mth.lerp(partialTick, entity.yo, entity.getY()),
                Mth.lerp(partialTick, entity.zo, entity.getZ())
        );
        Vec3 offset = entity.arenaHomePosition().subtract(renderPosition);
        double halfSize = DeniaEntity.ARENA_HALF_SIZE;
        VertexConsumer consumer = buffer.getBuffer(StarFantasyVfxRenderTypes.depthParticle(TEXTURE));

        poseStack.pushPose();
        poseStack.translate(offset.x, offset.y, offset.z);
        Matrix4f matrix = poseStack.last().pose();
        renderWall(consumer, matrix,
                new Vec3(-halfSize, 0.0D, -halfSize), new Vec3(halfSize, 0.0D, -halfSize));
        renderWall(consumer, matrix,
                new Vec3(halfSize, 0.0D, halfSize), new Vec3(-halfSize, 0.0D, halfSize));
        renderWall(consumer, matrix,
                new Vec3(halfSize, 0.0D, -halfSize), new Vec3(halfSize, 0.0D, halfSize));
        renderWall(consumer, matrix,
                new Vec3(-halfSize, 0.0D, halfSize), new Vec3(-halfSize, 0.0D, -halfSize));
        poseStack.popPose();
    }

    private static void renderWall(VertexConsumer consumer, Matrix4f matrix,
                                   Vec3 bottomStart, Vec3 bottomEnd) {
        Vec3 tileStep = bottomEnd.subtract(bottomStart).scale(1.0D / WALL_TILES);
        for (int tile = 0; tile < WALL_TILES; tile++) {
            Vec3 tileBottomStart = bottomStart.add(tileStep.scale(tile));
            Vec3 tileBottomEnd = bottomStart.add(tileStep.scale(tile + 1));
            Vec3 tileTopStart = tileBottomStart.add(0.0D, DeniaEntity.ARENA_VISUAL_HEIGHT, 0.0D);
            Vec3 tileTopEnd = tileBottomEnd.add(0.0D, DeniaEntity.ARENA_VISUAL_HEIGHT, 0.0D);
            vertex(consumer, matrix, tileBottomStart, 0.0F, 1.0F);
            vertex(consumer, matrix, tileBottomEnd, 1.0F, 1.0F);
            vertex(consumer, matrix, tileTopEnd, 1.0F, 0.0F);
            vertex(consumer, matrix, tileTopStart, 0.0F, 0.0F);
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vec3 point, float u, float v) {
        consumer.vertex(matrix, (float) point.x, (float) point.y, (float) point.z)
                .color(1.0F, 1.0F, 1.0F, DeniaEntity.ARENA_WALL_ALPHA)
                .uv(u, v)
                .uv2(LightTexture.FULL_BRIGHT)
                .endVertex();
    }
}
