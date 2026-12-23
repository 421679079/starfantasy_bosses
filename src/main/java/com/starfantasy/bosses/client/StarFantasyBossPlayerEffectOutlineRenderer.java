package com.starfantasy.bosses.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

public final class StarFantasyBossPlayerEffectOutlineRenderer {
    private static final int SEGMENTS = 72;
    private static final float TAU = Mth.TWO_PI;
    private static final int WORLD_BLESSING_COLOR = 0x75E8FF;
    private static final float WORLD_BLESSING_ALPHA = 0.42F;
    private static final float WORLD_BLESSING_RADIUS_PADDING = 0.48F;
    private static final float WORLD_BLESSING_THICKNESS = 0.045F;

    private StarFantasyBossPlayerEffectOutlineRenderer() {
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            return;
        }

        renderWorldBlessingShields(event, minecraft, level);
    }

    private static void renderWorldBlessingShields(RenderLevelStageEvent event, Minecraft minecraft,
                                                   ClientLevel level) {
        MultiBufferSource.BufferSource buffer = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffer.getBuffer(StarFantasyBossEffectRenderTypes.playerAuraShell());
        PoseStack poseStack = event.getPoseStack();
        Vec3 cameraPosition = event.getCamera().getPosition();
        boolean renderedAny = false;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        poseStack.pushPose();
        poseStack.translate(-cameraPosition.x, -cameraPosition.y, -cameraPosition.z);
        for (AbstractClientPlayer player : level.players()) {
            if (!shouldRenderFor(minecraft, player)
                    || !player.hasEffect(StarFantasyBossMobEffectRegistry.WORLD_BLESSING.get())) {
                continue;
            }

            double x = Mth.lerp(event.getPartialTick(), player.xo, player.getX());
            double y = Mth.lerp(event.getPartialTick(), player.yo, player.getY());
            double z = Mth.lerp(event.getPartialTick(), player.zo, player.getZ());
            poseStack.pushPose();
            poseStack.translate(x, y, z);
            renderWorldBlessingShield(poseStack, consumer, player, event.getPartialTick());
            poseStack.popPose();
            renderedAny = true;
        }
        poseStack.popPose();
        if (renderedAny) {
            buffer.endBatch(StarFantasyBossEffectRenderTypes.playerAuraShell());
        }
        RenderSystem.defaultBlendFunc();
    }

    private static boolean shouldRenderFor(Minecraft minecraft, AbstractClientPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator() || player.isInvisible()) {
            return false;
        }
        if (!player.hasEffect(StarFantasyBossMobEffectRegistry.WORLD_BLESSING.get())) {
            return false;
        }
        return player != minecraft.player || !minecraft.options.getCameraType().isFirstPerson();
    }

    private static void renderWorldBlessingShield(PoseStack poseStack, VertexConsumer consumer,
                                                  AbstractClientPlayer player, float partialTick) {
        float age = player.tickCount + partialTick;
        float pulse = 0.9F + 0.1F * Mth.sin(age * 0.16F);
        float alpha = Mth.clamp(WORLD_BLESSING_ALPHA * pulse, 0.0F, 1.0F);
        if (alpha <= 0.01F) {
            return;
        }

        float radius = Math.max(1.05F, player.getBbHeight() * 0.56F + WORLD_BLESSING_RADIUS_PADDING);
        float centerY = player.getBbHeight() * 0.5F;

        renderShieldRing(poseStack, consumer, centerY, radius, WORLD_BLESSING_THICKNESS,
                Axis.YP.rotationDegrees(age * 2.0F),
                Axis.XP.rotationDegrees(0.0F), alpha * 0.72F);
        renderShieldRing(poseStack, consumer, centerY, radius, WORLD_BLESSING_THICKNESS,
                Axis.YP.rotationDegrees(age * 1.6F),
                Axis.XP.rotationDegrees(90.0F), alpha);
        renderShieldRing(poseStack, consumer, centerY, radius, WORLD_BLESSING_THICKNESS,
                Axis.YP.rotationDegrees(-age * 1.4F + 60.0F),
                Axis.ZP.rotationDegrees(90.0F), alpha * 0.9F);
        renderShieldRing(poseStack, consumer, centerY, radius, WORLD_BLESSING_THICKNESS,
                Axis.YP.rotationDegrees(age * 2.4F + 120.0F),
                Axis.XP.rotationDegrees(55.0F), alpha * 0.78F);
        renderShieldRing(poseStack, consumer, centerY, radius, WORLD_BLESSING_THICKNESS,
                Axis.YP.rotationDegrees(-age * 2.1F + 210.0F),
                Axis.XP.rotationDegrees(-55.0F), alpha * 0.78F);
    }

    private static void renderShieldRing(PoseStack poseStack, VertexConsumer consumer, float centerY,
                                         float radius, float thickness,
                                         org.joml.Quaternionf firstRotation,
                                         org.joml.Quaternionf secondRotation, float alpha) {
        poseStack.pushPose();
        poseStack.translate(0.0F, centerY, 0.0F);
        poseStack.mulPose(firstRotation);
        poseStack.mulPose(secondRotation);
        renderLocalCircleRing(consumer, poseStack.last().pose(), radius, thickness, WORLD_BLESSING_COLOR, alpha);
        poseStack.popPose();
    }

    private static void renderLocalCircleRing(VertexConsumer consumer, Matrix4f matrix, float radius,
                                              float thickness, int color, float alpha) {
        float outer = radius + thickness;
        float inner = Math.max(0.01F, radius - thickness);
        for (int i = 0; i < SEGMENTS; i++) {
            float a0 = TAU * i / SEGMENTS;
            float a1 = TAU * (i + 1) / SEGMENTS;
            putVertex(consumer, matrix, Mth.cos(a0) * outer, 0.0F, Mth.sin(a0) * outer, color, alpha);
            putVertex(consumer, matrix, Mth.cos(a1) * outer, 0.0F, Mth.sin(a1) * outer, color, alpha);
            putVertex(consumer, matrix, Mth.cos(a1) * inner, 0.0F, Mth.sin(a1) * inner, color, alpha);
            putVertex(consumer, matrix, Mth.cos(a0) * inner, 0.0F, Mth.sin(a0) * inner, color, alpha);
        }
    }

    private static void putVertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z,
                                  int color, float alpha) {
        consumer.vertex(matrix, x, y, z)
                .color(red(color), green(color), blue(color), alpha)
                .endVertex();
    }

    private static int redInt(int color) {
        return (color >> 16) & 0xFF;
    }

    private static int greenInt(int color) {
        return (color >> 8) & 0xFF;
    }

    private static int blueInt(int color) {
        return color & 0xFF;
    }

    private static float red(int color) {
        return redInt(color) / 255.0F;
    }

    private static float green(int color) {
        return greenInt(color) / 255.0F;
    }

    private static float blue(int color) {
        return blueInt(color) / 255.0F;
    }
}
