package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.mirrorboss.entity.MirrorBossWorldWillEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

public class MirrorBossWorldWillRenderer extends EntityRenderer<MirrorBossWorldWillEntity> {
    private static final float BASE_SCALE = 1.5F;
    private static final float SPAWN_ANIMATION_TICKS = 10.0F;

    public MirrorBossWorldWillRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(MirrorBossWorldWillEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float spawnProgress = Mth.clamp((entity.tickCount + partialTick) / SPAWN_ANIMATION_TICKS, 0.0F, 1.0F);
        float easedSpawnProgress = smooth(spawnProgress);
        float scale = BASE_SCALE * easedSpawnProgress;
        double yOffset = 0.1D;
        if (entity.deathTime > 0) {
            float deathProgress = Mth.clamp((entity.deathTime + partialTick) / MirrorBossWorldWillEntity.DEATH_ANIMATION_TICKS,
                    0.0F, 1.0F);
            float easedDeathProgress = smooth(deathProgress);
            float flare = 1.0F + 0.22F * Mth.sin(Mth.clamp(deathProgress * 4.0F, 0.0F, 1.0F) * (float) Math.PI);
            scale *= (1.0F - easedDeathProgress) * flare;
            yOffset += easedDeathProgress * 0.55D;
        }
        if (scale <= 0.01F) {
            poseStack.popPose();
            super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
            return;
        }
        poseStack.translate(0.0D, yOffset, 0.0D);
        poseStack.scale(scale, scale, scale);
        poseStack.translate(-0.5D, 0.0D, -0.5D);
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        dispatcher.renderSingleBlock(Blocks.COMMAND_BLOCK.defaultBlockState(), poseStack, buffer,
                0x00F000F0, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorBossWorldWillEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    private static float smooth(float value) {
        return value * value * (3.0F - 2.0F * value);
    }
}
