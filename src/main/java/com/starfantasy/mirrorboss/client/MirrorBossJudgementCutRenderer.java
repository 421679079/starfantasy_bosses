package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.library.StarFantasyLibraryMod;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossJudgementCutEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.awt.Color;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class MirrorBossJudgementCutRenderer extends EntityRenderer<MirrorBossJudgementCutEntity> {
    private static final int FRAME_COUNT = 12;
    private static final ResourceLocation[] FRAMES = createFrames();
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final float MAIN_HALF_SIZE = 0.5F;
    private static final long SHOCK_CACHE_TICKS = 120L;
    private static final Map<Integer, Long> SHOCKED_ENTITIES = new HashMap<>();

    public MirrorBossJudgementCutRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MirrorBossJudgementCutEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        MirrorBossSkillConfig.Combo3 config = MirrorBossSkillConfig.combo3();
        int lifetime = Math.max(1, entity.getLifetime());
        float age = entity.tickCount + partialTick;
        float progress = Mth.clamp(age / (float) lifetime, 0.0F, 1.0F);
        maybePlaySpawnShock(entity, config);

        int frame = Mth.clamp((int) (progress * FRAME_COUNT), 0, FRAME_COUNT - 1);
        float alpha = 1.0F - smoothstep((float) config.judgementCutVisualFadeStart, 1.0F, progress);
        if (alpha <= 0.0F) {
            return;
        }

        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        ResourceLocation texture = FRAMES[frame];
        VertexConsumer mainConsumer = buffer.getBuffer(MirrorBossEffectRenderTypes.depthParticle(texture));
        VertexConsumer lightConsumer = buffer.getBuffer(MirrorBossEffectRenderTypes.depthLightParticle(texture));
        float size = (float) config.judgementCutVisualBaseSize * Math.max(0.1F, entity.getScale());
        float seedRotation = entity.getSeed();
        float hue = (seedRotation / 360.0F + progress * 0.1F) % 1.0F;
        float[] hueRgb = hueToRgb(hue);
        Random random = new Random();
        float randomScale = size <= 0.0F ? 1.0F : 1.0F / size;

        poseStack.pushPose();
        poseStack.mulPose(camera.rotation());
        poseStack.mulPose(Axis.ZP.rotationDegrees(seedRotation));
        poseStack.scale(size, size, size);
        drawColorBillboards(poseStack, lightConsumer, random, hueRgb,
                alpha * (float) config.judgementCutVisualChromaticRgbAlpha,
                (float) config.judgementCutVisualChromaticRgbHalfSize,
                (float) config.judgementCutVisualChromaticRgbOffset * randomScale);
        drawBillboard(poseStack, mainConsumer, 1.0F, 1.0F, 1.0F, alpha, MAIN_HALF_SIZE,
                0.0F, 0.0F, 0.0F);
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorBossJudgementCutEntity entity) {
        int lifetime = Math.max(1, entity.getLifetime());
        int frame = Mth.clamp((int) ((entity.tickCount / (float) lifetime) * FRAME_COUNT), 0, FRAME_COUNT - 1);
        return FRAMES[frame];
    }

    private static ResourceLocation[] createFrames() {
        ResourceLocation[] frames = new ResourceLocation[FRAME_COUNT];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = StarFantasyLibraryMod.id(String.format(Locale.ROOT,
                    "textures/effect/judgement_cut/dimslash_sword_glow_%02d.png", i));
        }
        return frames;
    }

    private static void maybePlaySpawnShock(MirrorBossJudgementCutEntity entity, MirrorBossSkillConfig.Combo3 config) {
        if (config.judgementCutVisualAutoShockDistance <= 0.0D) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        long gameTime = minecraft.level.getGameTime();
        cleanupShockCache(gameTime);
        int entityId = entity.getId();
        if (SHOCKED_ENTITIES.containsKey(entityId)) {
            return;
        }

        SHOCKED_ENTITIES.put(entityId, gameTime);
        double distance = config.judgementCutVisualAutoShockDistance;
        if (minecraft.player.distanceToSqr(entity) <= distance * distance) {
            MirrorBossScreenEffects.playJudgementCutShockwave(
                    config.judgementCutVisualShockDurationTicks,
                    (float) config.judgementCutVisualShockScale,
                    (float) config.judgementCutVisualShockStrength
            );
        }
    }

    private static void cleanupShockCache(long gameTime) {
        if (SHOCKED_ENTITIES.size() <= 256) {
            return;
        }
        SHOCKED_ENTITIES.entrySet().removeIf(entry -> gameTime - entry.getValue() > SHOCK_CACHE_TICKS);
    }

    private static void drawColorBillboards(PoseStack poseStack, VertexConsumer consumer, Random random,
                                            float[] hueRgb, float alpha, float halfSize, float offset) {
        drawBillboard(poseStack, consumer, hueRgb[0], 0.0F, 0.0F, alpha, halfSize,
                randomOffset(random, offset), randomOffset(random, offset), randomOffset(random, offset));
        drawBillboard(poseStack, consumer, 0.0F, hueRgb[1], 0.0F, alpha, halfSize,
                randomOffset(random, offset), randomOffset(random, offset), randomOffset(random, offset));
        drawBillboard(poseStack, consumer, 0.0F, 0.0F, hueRgb[2], alpha, halfSize,
                randomOffset(random, offset), randomOffset(random, offset), randomOffset(random, offset));
    }

    private static float randomOffset(Random random, float offset) {
        return (random.nextFloat() * 2.0F - 1.0F) * offset;
    }

    private static float[] hueToRgb(float hue) {
        int rgb = Color.HSBtoRGB(hue, 1.0F, 1.0F);
        return new float[]{
                ((rgb >> 16) & 0xFF) / 255.0F,
                ((rgb >> 8) & 0xFF) / 255.0F,
                (rgb & 0xFF) / 255.0F
        };
    }

    private static void drawBillboard(PoseStack poseStack, VertexConsumer consumer,
                                      float red, float green, float blue, float alpha,
                                      float halfSize, float offsetX, float offsetY, float offsetZ) {
        Matrix4f matrix = poseStack.last().pose();
        vertex(consumer, matrix, -halfSize, -halfSize, 0.0F, 0.0F, 1.0F,
                red, green, blue, alpha, offsetX, offsetY, offsetZ);
        vertex(consumer, matrix, halfSize, -halfSize, 0.0F, 1.0F, 1.0F,
                red, green, blue, alpha, offsetX, offsetY, offsetZ);
        vertex(consumer, matrix, halfSize, halfSize, 0.0F, 1.0F, 0.0F,
                red, green, blue, alpha, offsetX, offsetY, offsetZ);
        vertex(consumer, matrix, -halfSize, halfSize, 0.0F, 0.0F, 0.0F,
                red, green, blue, alpha, offsetX, offsetY, offsetZ);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z,
                               float u, float v, float red, float green, float blue, float alpha,
                               float offsetX, float offsetY, float offsetZ) {
        consumer.vertex(matrix, x + offsetX, y + offsetY, z + offsetZ)
                .color(red, green, blue, alpha)
                .uv(u, v)
                .uv2(FULL_BRIGHT)
                .endVertex();
    }

    private static float smoothstep(float edge0, float edge1, float value) {
        float t = Mth.clamp((value - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
