package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.entity.denia.DeniaLaserNetEntity;
import com.starfantasy.library.vfx.client.StarFantasyVfxRenderTypes;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class DeniaLaserNetRenderer extends EntityRenderer<DeniaLaserNetEntity> {
    private static final ResourceLocation WHITE_TEXTURE =
            new ResourceLocation("minecraft", "textures/block/white_concrete.png");
    private static final int PARALLEL_GLOW_COLOR = 0x911CFF;
    private static final int PARALLEL_SHELL_COLOR = 0xFF2DCD;
    private static final int DARK_CORE_COLOR = 0x1A0024;
    private static final float WARNING_WIDTH = 0.03F;
    private static final float BURST_WIDTH = 0.055F;
    private static final float WARNING_ALPHA = 0.32F;
    private static final float BURST_ALPHA = 0.475F;
    private static final float DARK_CORE_ALPHA = 0.72F;

    public DeniaLaserNetRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(DeniaLaserNetEntity entity, Frustum frustum,
                                double camX, double camY, double camZ) {
        return entity.distanceToSqr(camX, camY, camZ)
                < DeniaLaserNetEntity.RENDER_DISTANCE * DeniaLaserNetEntity.RENDER_DISTANCE;
    }

    @Override
    public void render(DeniaLaserNetEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTick;
        if (age >= entity.durationTicks()) {
            return;
        }

        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        VertexConsumer glowConsumer = buffer.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
        VertexConsumer coreConsumer = buffer.getBuffer(StarFantasyVfxRenderTypes.translucentPositionColor());
        BeamPalette parallelPalette = new BeamPalette(PARALLEL_GLOW_COLOR, PARALLEL_SHELL_COLOR);
        BeamPalette scatterPalette = parallelPalette;
        BeamPalette verticalPalette = parallelPalette;

        BeamFrame fanFrame = beamFrame(age, 0, entity.fanBurstTicks(), entity.burstTicks());
        if (fanFrame.visible()) {
            this.renderFanNet(entity, poseStack, glowConsumer, coreConsumer, camera, fanFrame.width(),
                    fanFrame.glowAlpha(), fanFrame.shellAlpha(), fanFrame.coreAlpha(), scatterPalette);
        }

        BeamFrame primaryParallelFrame = beamFrame(age, 0, entity.parallelBurstTicks(), entity.burstTicks());
        if (primaryParallelFrame.visible()) {
            this.renderParallelNet(entity, poseStack, glowConsumer, coreConsumer, camera,
                    entity.primaryParallelYawDegrees(),
                    primaryParallelFrame.width(), primaryParallelFrame.glowAlpha(),
                    primaryParallelFrame.shellAlpha(), primaryParallelFrame.coreAlpha(), parallelPalette);
        }
        if (entity.hasSecondaryParallel()) {
            BeamFrame secondaryParallelFrame = beamFrame(age, entity.secondaryParallelDelayTicks(),
                    entity.parallelBurstTicks(), entity.burstTicks());
            if (secondaryParallelFrame.visible()) {
                this.renderParallelNet(entity, poseStack, glowConsumer, coreConsumer, camera,
                        entity.secondaryParallelYawDegrees(),
                        secondaryParallelFrame.width(), secondaryParallelFrame.glowAlpha(),
                        secondaryParallelFrame.shellAlpha(), secondaryParallelFrame.coreAlpha(), parallelPalette);
            }
        }
        if (entity.hasVerticalParallelLasers()) {
            BeamFrame verticalParallelFrame = beamFrame(age, entity.verticalParallelDelayTicks(),
                    entity.verticalParallelBurstTicks(), entity.burstTicks());
            if (verticalParallelFrame.visible()) {
                this.renderVerticalParallelNet(entity, poseStack, glowConsumer, coreConsumer, camera,
                        verticalParallelFrame.width(), verticalParallelFrame.glowAlpha(),
                        verticalParallelFrame.shellAlpha(), verticalParallelFrame.coreAlpha(), verticalPalette);
            }
        }
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(DeniaLaserNetEntity entity) {
        return WHITE_TEXTURE;
    }

    private void renderParallelNet(DeniaLaserNetEntity entity, PoseStack poseStack, VertexConsumer glowConsumer,
                                   VertexConsumer coreConsumer, Camera camera, float yawDegrees, float width,
                                   float glowAlpha, float shellAlpha, float coreAlpha, BeamPalette palette) {
        Vec3 forward = DeniaLaserNetEntity.horizontalForward(yawDegrees);
        Vec3 right = DeniaLaserNetEntity.horizontalRight(forward);
        int visualLayerCount = entity.parallelVisualLayerCount();
        double visualVerticalSpacing = visualLayerCount <= 1
                ? 0.0D
                : (entity.parallelLayerCount() - 1) * entity.parallelVerticalSpacing()
                / (visualLayerCount - 1);
        for (int layer = 0; layer < visualLayerCount; layer++) {
            double y = DeniaLaserNetEntity.BASE_Y_OFFSET + layer * visualVerticalSpacing;
            for (int line = 0; line < entity.parallelLineCount(); line++) {
                double sideOffset = parallelOffset(entity, line);
                Vec3 lineCenter = right.scale(sideOffset).add(0.0D, y, 0.0D);
                renderLayeredBeam(entity, poseStack, glowConsumer, coreConsumer, camera, lineCenter, forward,
                        (float) DeniaLaserNetEntity.PARALLEL_LENGTH, width, glowAlpha, shellAlpha, coreAlpha,
                        palette);
            }
        }
    }

    private void renderVerticalParallelNet(DeniaLaserNetEntity entity, PoseStack poseStack,
                                           VertexConsumer glowConsumer, VertexConsumer coreConsumer, Camera camera,
                                           float width, float glowAlpha, float shellAlpha, float coreAlpha,
                                           BeamPalette palette) {
        Vec3 primaryForward = DeniaLaserNetEntity.horizontalForward(entity.primaryParallelYawDegrees());
        Vec3 secondaryForward = DeniaLaserNetEntity.horizontalForward(entity.secondaryParallelYawDegrees());
        Vec3 primaryRight = DeniaLaserNetEntity.horizontalRight(primaryForward);
        Vec3 secondaryRight = DeniaLaserNetEntity.horizontalRight(secondaryForward);
        Vec3 upward = new Vec3(0.0D, 1.0D, 0.0D);
        for (int primaryLine = 0; primaryLine < entity.parallelLineCount(); primaryLine++) {
            double primaryOffset = parallelOffset(entity, primaryLine);
            for (int secondaryLine = 0; secondaryLine < entity.parallelLineCount(); secondaryLine++) {
                double secondaryOffset = parallelOffset(entity, secondaryLine);
                Vec3 intersection = DeniaLaserNetEntity.horizontalIntersectionForOffsets(
                        primaryOffset, secondaryOffset, primaryRight, secondaryRight);
                if (intersection == null
                        || Math.abs(intersection.dot(primaryForward))
                        > DeniaLaserNetEntity.PARALLEL_LENGTH * 0.5D
                        || Math.abs(intersection.dot(secondaryForward))
                        > DeniaLaserNetEntity.PARALLEL_LENGTH * 0.5D) {
                    continue;
                }

                Vec3 beamCenter = intersection.add(
                        0.0D,
                        DeniaLaserNetEntity.VERTICAL_PARALLEL_BASE_Y_OFFSET
                                + DeniaLaserNetEntity.VERTICAL_PARALLEL_LENGTH * 0.5D,
                        0.0D
                );
                renderLayeredBeam(entity, poseStack, glowConsumer, coreConsumer, camera, beamCenter, upward,
                        (float) DeniaLaserNetEntity.VERTICAL_PARALLEL_LENGTH, width, glowAlpha, shellAlpha,
                        coreAlpha, palette);
            }
        }
    }

    private static double parallelOffset(DeniaLaserNetEntity entity, int lineIndex) {
        return (lineIndex - (entity.parallelLineCount() - 1) * 0.5D)
                * entity.parallelHorizontalSpacing();
    }

    private static BeamFrame beamFrame(float age, int startTick, int burstTick, int burstTicks) {
        if (age < startTick || age >= burstTick + burstTicks) {
            return BeamFrame.HIDDEN;
        }

        float localAge = age - startTick;
        float warningPulse = 0.72F + 0.28F * Mth.sin(localAge * 0.34F);
        float burstProgress = Mth.clamp((age - burstTick) / Math.max(1.0F, burstTicks), 0.0F, 1.0F);
        float burstPulse = Mth.sin(burstProgress * Mth.PI);
        float width = WARNING_WIDTH * warningPulse + BURST_WIDTH * burstPulse;
        float warningAlpha = WARNING_ALPHA * warningPulse;
        float glowAlpha = warningAlpha + BURST_ALPHA * burstPulse;
        float coreAlpha = DARK_CORE_ALPHA * burstPulse;
        return new BeamFrame(width, glowAlpha, warningAlpha, coreAlpha);
    }

    private void renderFanNet(DeniaLaserNetEntity entity, PoseStack poseStack, VertexConsumer glowConsumer,
                              VertexConsumer coreConsumer, Camera camera, float width, float glowAlpha,
                              float shellAlpha, float coreAlpha, BeamPalette palette) {
        Vec3 fanCenter = new Vec3(0.0D, DeniaLaserNetEntity.FAN_BASE_Y_OFFSET, 0.0D);
        for (int pitchIndex = 0; pitchIndex < DeniaLaserNetEntity.FAN_PITCH_STEPS; pitchIndex++) {
            double pitchRadians = Math.toRadians(pitchIndex * DeniaLaserNetEntity.FAN_PITCH_STEP_DEGREES);
            double horizontalScale = Math.cos(pitchRadians);
            double verticalScale = Math.sin(pitchRadians);
            for (int line = 0; line < DeniaLaserNetEntity.FAN_LINE_COUNT; line++) {
                double yaw = entity.baseYawDegrees()
                        + (line - (DeniaLaserNetEntity.FAN_LINE_COUNT - 1) * 0.5D)
                        * DeniaLaserNetEntity.FAN_ANGLE_STEP_DEGREES;
                Vec3 horizontal = DeniaLaserNetEntity.horizontalForward((float) yaw);
                Vec3 direction = new Vec3(
                        horizontal.x * horizontalScale,
                        verticalScale,
                        horizontal.z * horizontalScale
                );
                renderLayeredBeam(entity, poseStack, glowConsumer, coreConsumer, camera, fanCenter, direction,
                        (float) DeniaLaserNetEntity.FAN_LENGTH, width, glowAlpha, shellAlpha, coreAlpha, palette);
            }
        }
    }

    private static void renderLayeredBeam(DeniaLaserNetEntity entity, PoseStack poseStack, VertexConsumer consumer,
                                          VertexConsumer coreConsumer, Camera camera, Vec3 center, Vec3 direction,
                                          float length, float width, float glowAlpha, float shellAlpha,
                                          float coreAlpha, BeamPalette palette) {
        if (direction.lengthSqr() <= 1.0E-6D || length <= 0.0F || width <= 0.0F
                || (glowAlpha <= 0.0F && shellAlpha <= 0.0F && coreAlpha <= 0.0F)) {
            return;
        }

        Vec3 normalized = direction.normalize();
        Vec3 beamRight = cameraFacingRight(entity.position().add(center), normalized, camera.getPosition());
        Matrix4f matrix = poseStack.last().pose();
        renderBeamLayer(consumer, matrix, center, normalized, beamRight, length * 0.5F,
                width * 3.8F, width * 1.3F, palette.glowColor(), glowAlpha * 0.58F);
        renderBeamLayer(consumer, matrix, center, normalized, beamRight, length * 0.5F,
                width * 1.8F, width * 0.75F, palette.shellColor(), shellAlpha * 0.76F);
        renderBeamLayer(coreConsumer, matrix, center, normalized, beamRight, length * 0.5F,
                width * 0.55F, width * 0.28F, DARK_CORE_COLOR, coreAlpha);
    }

    private static Vec3 cameraFacingRight(Vec3 worldCenter, Vec3 direction, Vec3 cameraPosition) {
        Vec3 view = worldCenter.subtract(cameraPosition);
        Vec3 right = view.cross(direction);
        if (right.lengthSqr() <= 1.0E-6D) {
            right = new Vec3(0.0D, 1.0D, 0.0D).cross(direction);
        }
        if (right.lengthSqr() <= 1.0E-6D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        }
        return right.normalize();
    }

    private static void renderBeamLayer(VertexConsumer consumer, Matrix4f matrix, Vec3 center,
                                        Vec3 direction, Vec3 right, float halfLength,
                                        float centerWidth, float endWidth, int color, float alpha) {
        if (alpha <= 0.0F || centerWidth <= 0.0F || endWidth <= 0.0F) {
            return;
        }

        Vec3 forwardEnd = center.add(direction.scale(halfLength));
        Vec3 backEnd = center.subtract(direction.scale(halfLength));
        renderTaperedQuad(consumer, matrix, center, forwardEnd, right, centerWidth, endWidth, color, alpha);
        renderTaperedQuad(consumer, matrix, center, backEnd, right, centerWidth, endWidth, color, alpha);
    }

    private static void renderTaperedQuad(VertexConsumer consumer, Matrix4f matrix, Vec3 start, Vec3 end,
                                          Vec3 right, float startWidth, float endWidth,
                                          int color, float alpha) {
        Vec3 startRight = right.scale(startWidth);
        Vec3 endRight = right.scale(endWidth);
        vertex(consumer, matrix, start.add(startRight), color, alpha);
        vertex(consumer, matrix, start.subtract(startRight), color, alpha);
        vertex(consumer, matrix, end.subtract(endRight), color, alpha);
        vertex(consumer, matrix, end.add(endRight), color, alpha);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vec3 point, int color, float alpha) {
        float red = ((color >> 16) & 0xFF) / 255.0F;
        float green = ((color >> 8) & 0xFF) / 255.0F;
        float blue = (color & 0xFF) / 255.0F;
        consumer.vertex(matrix, (float) point.x, (float) point.y, (float) point.z)
                .color(red, green, blue, Mth.clamp(alpha, 0.0F, 1.0F))
                .endVertex();
    }

    private record BeamPalette(int glowColor, int shellColor) {
    }

    private record BeamFrame(float width, float glowAlpha, float shellAlpha, float coreAlpha) {
        private static final BeamFrame HIDDEN = new BeamFrame(0.0F, 0.0F, 0.0F, 0.0F);

        private boolean visible() {
            return this.width > 0.001F
                    && (this.glowAlpha > 0.001F || this.shellAlpha > 0.001F || this.coreAlpha > 0.001F);
        }
    }
}
