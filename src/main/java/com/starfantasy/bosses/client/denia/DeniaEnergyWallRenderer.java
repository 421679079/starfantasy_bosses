package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaEnergyWallEntity;
import com.starfantasy.library.StarFantasyLibraryMod;
import com.starfantasy.library.vfx.client.StarFantasyDeferredWorldRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyVfxRenderTypes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class DeniaEnergyWallRenderer extends EntityRenderer<DeniaEnergyWallEntity> {
    private static final ResourceLocation CURTAIN_TEXTURE =
            StarFantasyBossesMod.id("textures/effect/denia_energy_wall_body.png");
    private static final ResourceLocation FIGURES_TEXTURE =
            StarFantasyBossesMod.id("textures/effect/denia_energy_wall_figures.png");
    private static final ResourceLocation SMOKE_TEXTURE =
            new ResourceLocation("minecraft", "textures/particle/big_smoke_4.png");
    private static final ResourceLocation WHITE_TEXTURE =
            StarFantasyLibraryMod.id("textures/cil_particle/white.png");
    private static final int WALL_SEGMENTS = DeniaEnergyWallEntity.CURVE_SEGMENTS;
    private static final int BEAM_COUNT = 14;
    private static final int MOTE_COUNT = 26;
    private static final int WISP_COUNT = 30;
    private static final float FIGURE_LAYER_HEIGHT = 3.2F;
    private static final float FIGURE_TEXTURE_TOP_V = 0.56F;
    private static final float SCAR_DRAW_TICKS = 10.0F;
    private static final float WALL_ERUPT_TICK = 20.0F;
    private static final float WALL_RISE_TICKS = 4.0F;
    private static final float WALL_FADE_IN_TICKS = 0.8F;
    private static final float FADE_OUT_START = 42.0F;

    public DeniaEnergyWallRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(DeniaEnergyWallEntity entity, Frustum frustum,
                                double cameraX, double cameraY, double cameraZ) {
        return entity.distanceToSqr(cameraX, cameraY, cameraZ) < 256.0D * 256.0D;
    }

    @Override
    public void render(DeniaEnergyWallEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTick;
        if (age >= DeniaEnergyWallEntity.LIFETIME_TICKS
                || StarFantasyShaderCompat.isRenderingShaderShadowPass()) {
            return;
        }

        if (StarFantasyDeferredWorldRenderer.shouldDefer()) {
            StarFantasyDeferredWorldRenderer.defer(poseStack, (restored, deferredBuffer) ->
                    renderImmediate(entityYaw, age, restored, deferredBuffer));
            return;
        }
        renderImmediate(entityYaw, age, poseStack, buffer);
    }

    private static void renderImmediate(float entityYaw, float age, PoseStack poseStack, MultiBufferSource buffer) {
        float fadeOut = fadeOutAlpha(age);
        if (fadeOut <= 0.001F) {
            return;
        }
        float scarReveal = easeOutCubic(Mth.clamp(age / SCAR_DRAW_TICKS, 0.0F, 1.0F));
        float scarAlpha = smoothstep(0.0F, 0.55F, age) * fadeOut;
        float charge = smoothstep(SCAR_DRAW_TICKS, WALL_ERUPT_TICK, age);
        float wallAge = age - WALL_ERUPT_TICK;
        float openingFlash = wallAge >= 0.0F ? impactEnvelope(wallAge) : 0.0F;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entityYaw));

        VertexConsumer white = buffer.getBuffer(DeniaEnergyWallRenderTypes.curtain(WHITE_TEXTURE));
        renderGroundScar(poseStack.last(), white, scarReveal, scarAlpha, charge, openingFlash);

        if (wallAge < 0.0F) {
            VertexConsumer scarLight = buffer.getBuffer(StarFantasyVfxRenderTypes.depthLightParticle(WHITE_TEXTURE));
            renderScarGlow(poseStack.last(), scarLight, age, scarReveal, scarAlpha, charge);
            poseStack.popPose();
            return;
        }

        float wallAlpha = smoothstep(0.0F, WALL_FADE_IN_TICKS, wallAge) * fadeOut;
        float growth = easeOutBack(Mth.clamp(wallAge / WALL_RISE_TICKS, 0.0F, 1.0F));
        float visibleHeight = DeniaEnergyWallEntity.HEIGHT * growth;

        VertexConsumer smoke = buffer.getBuffer(DeniaEnergyWallRenderTypes.curtain(SMOKE_TEXTURE));
        renderSmokeWisps(poseStack.last(), smoke, wallAge, visibleHeight, wallAlpha, openingFlash);

        VertexConsumer curtain = buffer.getBuffer(DeniaEnergyWallRenderTypes.curtain(CURTAIN_TEXTURE));
        renderCurtainLayer(poseStack.last(), curtain, visibleHeight,
                wallAge * 0.015F, 0.0F, wallAge, 0.0F, 0.10F,
                0.54F, 0.76F, 1.0F, wallAlpha * (0.060F + openingFlash * 0.025F));
        renderCurtainLayer(poseStack.last(), curtain, visibleHeight,
                -wallAge * 0.011F, 0.16F, wallAge, 1.8F, 0.18F,
                0.82F, 0.42F, 1.0F, wallAlpha * (0.038F + openingFlash * 0.018F));
        renderCurtainLayer(poseStack.last(), curtain, visibleHeight,
                wallAge * 0.007F, -0.20F, wallAge, 3.4F, 0.24F,
                0.34F, 0.62F, 1.0F, wallAlpha * 0.026F);

        VertexConsumer figures = buffer.getBuffer(DeniaEnergyWallRenderTypes.curtain(FIGURES_TEXTURE));
        renderFigureLayer(poseStack.last(), figures, visibleHeight,
                wallAge * 0.0018F, wallAlpha * 0.78F);

        VertexConsumer light = buffer.getBuffer(StarFantasyVfxRenderTypes.depthLightParticle(WHITE_TEXTURE));
        renderScarGlow(poseStack.last(), light, age, scarReveal, scarAlpha, charge);
        renderScarExplosion(poseStack.last(), light, wallAge, fadeOut);
        renderImpactGroundWave(poseStack.last(), light, wallAge, wallAlpha);
        renderFlowingBeams(poseStack.last(), light, wallAge, visibleHeight, wallAlpha, openingFlash);
        renderTravelingPulses(poseStack.last(), light, wallAge, visibleHeight, wallAlpha, openingFlash);
        renderHorizontalMotes(poseStack.last(), light, wallAge, visibleHeight, wallAlpha);
        renderLuminousBase(poseStack.last(), light, visibleHeight, wallAlpha, openingFlash);

        renderBaseRibbon(poseStack.last(), white, visibleHeight, wallAlpha, openingFlash);
        poseStack.popPose();
    }

    private static void renderCurtainLayer(PoseStack.Pose pose, VertexConsumer consumer, float height,
                                           float uOffset, float zOffset, float age,
                                           float wavePhase, float waveAmplitude,
                                           float red, float green, float blue, float alpha) {
        if (height <= 0.01F || alpha <= 0.001F) {
            return;
        }
        float halfWidth = DeniaEnergyWallEntity.WIDTH * 0.5F;
        float topV = 1.0F - height / DeniaEnergyWallEntity.HEIGHT;
        float bottomV = 1.0F;
        for (int segment = 0; segment < WALL_SEGMENTS; segment++) {
            float fraction0 = segment / (float) WALL_SEGMENTS;
            float fraction1 = (segment + 1) / (float) WALL_SEGMENTS;
            float x0 = Mth.lerp(fraction0, -halfWidth, halfWidth);
            float x1 = Mth.lerp(fraction1, -halfWidth, halfWidth);
            float z0 = curveZ(x0) + zOffset + curtainWave(fraction0, age, wavePhase, waveAmplitude);
            float z1 = curveZ(x1) + zOffset + curtainWave(fraction1, age, wavePhase, waveAmplitude);
            float alpha0 = alpha * curtainDensity(fraction0, age, wavePhase);
            float alpha1 = alpha * curtainDensity(fraction1, age, wavePhase);
            curtainVertex(consumer, pose, x0, 0.04F, z0, fraction0 + uOffset, bottomV,
                    red, green, blue, alpha0);
            curtainVertex(consumer, pose, x1, 0.04F, z1, fraction1 + uOffset, bottomV,
                    red, green, blue, alpha1);
            curtainVertex(consumer, pose, x1, height, z1, fraction1 + uOffset, topV,
                    red, green, blue, alpha1 * 0.72F);
            curtainVertex(consumer, pose, x0, height, z0, fraction0 + uOffset, topV,
                    red, green, blue, alpha0 * 0.72F);
        }
    }

    private static void renderSmokeWisps(PoseStack.Pose pose, VertexConsumer consumer,
                                         float wallAge, float visibleHeight, float alpha,
                                         float openingFlash) {
        if (visibleHeight <= 0.05F || alpha <= 0.001F) {
            return;
        }
        float halfWallWidth = DeniaEnergyWallEntity.WIDTH * 0.5F;
        for (int wisp = 0; wisp < WISP_COUNT; wisp++) {
            float seed = hash01(wisp * 83 + 17);
            float secondary = hash01(wisp * 43 + 31);
            float baseFraction = (wisp + 0.35F + seed * 0.30F) / WISP_COUNT;
            float drift = wallAge * (0.0018F + secondary * 0.0024F);
            float fraction = fract(baseFraction + ((wisp & 1) == 0 ? drift : -drift));
            float centerX = Mth.lerp(fraction, -halfWallWidth, halfWallWidth);
            float halfWidth = 1.15F + seed * 1.25F;
            float x0 = Math.max(-halfWallWidth, centerX - halfWidth);
            float x1 = Math.min(halfWallWidth, centerX + halfWidth);
            if (x1 - x0 <= 0.05F) {
                continue;
            }

            float heightSeed = hash01(wisp * 59 + 9);
            float centerY = visibleHeight * (0.16F + heightSeed * 0.68F);
            float halfHeight = 1.25F + secondary * 1.95F;
            float y0 = Math.max(0.02F, centerY - halfHeight);
            float y1 = Math.min(visibleHeight, centerY + halfHeight);
            if (y1 - y0 <= 0.05F) {
                continue;
            }

            float depth = (wisp % 5 - 2) * 0.105F
                    + Mth.sin(wallAge * 0.055F + wisp * 1.27F) * 0.11F;
            float z0 = curveZ(x0) + depth;
            float z1 = curveZ(x1) + depth;
            float pulse = Mth.sin(wallAge * (0.085F + seed * 0.055F) + wisp * 2.11F) * 0.5F + 0.5F;
            float wispAlpha = alpha * (0.055F + pulse * 0.085F + openingFlash * 0.045F);
            float red = wisp % 3 == 0 ? 0.76F : 0.34F;
            float green = wisp % 3 == 0 ? 0.38F : 0.72F;
            float blue = 1.0F;

            curtainVertex(consumer, pose, x0, y0, z0, 0.0F, 1.0F,
                    red, green, blue, wispAlpha * 0.62F);
            curtainVertex(consumer, pose, x1, y0, z1, 1.0F, 1.0F,
                    red, green, blue, wispAlpha * 0.62F);
            curtainVertex(consumer, pose, x1, y1, z1, 1.0F, 0.0F,
                    red, green, blue, wispAlpha);
            curtainVertex(consumer, pose, x0, y1, z0, 0.0F, 0.0F,
                    red, green, blue, wispAlpha);
        }
    }

    private static void renderFigureLayer(PoseStack.Pose pose, VertexConsumer consumer,
                                          float visibleHeight, float uOffset, float alpha) {
        float height = Math.min(visibleHeight, FIGURE_LAYER_HEIGHT);
        if (height <= 0.01F || alpha <= 0.001F) {
            return;
        }
        float halfWidth = DeniaEnergyWallEntity.WIDTH * 0.5F;
        float revealed = height / FIGURE_LAYER_HEIGHT;
        float topV = 1.0F - revealed * (1.0F - FIGURE_TEXTURE_TOP_V);
        for (int segment = 0; segment < WALL_SEGMENTS; segment++) {
            float fraction0 = segment / (float) WALL_SEGMENTS;
            float fraction1 = (segment + 1) / (float) WALL_SEGMENTS;
            float x0 = Mth.lerp(fraction0, -halfWidth, halfWidth);
            float x1 = Mth.lerp(fraction1, -halfWidth, halfWidth);
            float z0 = curveZ(x0) - 0.025F;
            float z1 = curveZ(x1) - 0.025F;
            curtainVertex(consumer, pose, x0, 0.04F, z0, fraction0 + uOffset, 1.0F,
                    0.78F, 0.72F, 1.0F, alpha);
            curtainVertex(consumer, pose, x1, 0.04F, z1, fraction1 + uOffset, 1.0F,
                    0.78F, 0.72F, 1.0F, alpha);
            curtainVertex(consumer, pose, x1, height, z1, fraction1 + uOffset, topV,
                    0.78F, 0.72F, 1.0F, alpha);
            curtainVertex(consumer, pose, x0, height, z0, fraction0 + uOffset, topV,
                    0.78F, 0.72F, 1.0F, alpha);
        }
    }

    private static void renderFlowingBeams(PoseStack.Pose pose, VertexConsumer consumer,
                                           float age, float visibleHeight, float alpha,
                                           float openingFlash) {
        if (visibleHeight <= 0.1F) {
            return;
        }
        float halfWidth = DeniaEnergyWallEntity.WIDTH * 0.5F;
        float beamFadeIn = Mth.clamp(age / 2.5F, 0.0F, 1.0F);
        for (int beam = 0; beam < BEAM_COUNT; beam++) {
            float seed = hash01(beam * 47 + 13);
            float fraction = (beam + 0.5F) / BEAM_COUNT;
            float drift = Mth.sin(age * (0.035F + seed * 0.02F) + beam * 1.37F) * 0.34F;
            float x = Mth.lerp(fraction, -halfWidth, halfWidth) + drift;
            float pulse = Mth.sin(age * (0.18F + seed * 0.08F) + beam * 2.17F) * 0.5F + 0.5F;
            pulse = 0.18F + 0.82F * pulse * pulse * pulse;
            float beamHeight = visibleHeight * (0.52F + seed * 0.48F);
            float width = 0.08F + seed * 0.11F;
            float beamAlpha = alpha * beamFadeIn * Mth.clamp(pulse + openingFlash * 0.82F, 0.0F, 1.0F);

            float red;
            float green;
            float blue;
            if (beam % 3 == 0) {
                red = 1.0F;
                green = 0.28F;
                blue = 0.92F;
            } else if (beam % 3 == 1) {
                red = 0.24F;
                green = 0.86F;
                blue = 1.0F;
            } else {
                red = 0.55F;
                green = 0.42F;
                blue = 1.0F;
            }

            float z = curveZ(x) - 0.035F;
            renderBeam(consumer, pose, x, z, beamHeight, width * 3.2F,
                    red, green, blue, beamAlpha * 0.18F);
            renderBeam(consumer, pose, x, z - 0.012F, beamHeight, width,
                    Mth.lerp(0.58F, red, 1.0F),
                    Mth.lerp(0.58F, green, 1.0F),
                    1.0F, beamAlpha * 0.56F);
        }
    }

    private static void renderBeam(VertexConsumer consumer, PoseStack.Pose pose,
                                   float x, float z, float height, float halfWidth,
                                   float red, float green, float blue, float alpha) {
        if (alpha <= 0.001F || height <= 0.01F) {
            return;
        }
        particleVertex(consumer, pose, x - halfWidth, 0.05F, z, 0.0F, 1.0F,
                red, green, blue, alpha);
        particleVertex(consumer, pose, x + halfWidth, 0.05F, z, 1.0F, 1.0F,
                red, green, blue, alpha);
        particleVertex(consumer, pose, x + halfWidth, height, z, 1.0F, 0.0F,
                red, green, blue, 0.0F);
        particleVertex(consumer, pose, x - halfWidth, height, z, 0.0F, 0.0F,
                red, green, blue, 0.0F);
    }

    private static void renderScarGlow(PoseStack.Pose pose, VertexConsumer consumer,
                                       float age, float reveal, float alpha, float charge) {
        if (reveal <= 0.001F || alpha <= 0.001F) {
            return;
        }
        float warningPulse = 0.72F + 0.28F * Mth.sin(age * 0.34F);
        float glowAlpha = alpha * warningPulse * (0.20F + charge * 0.34F);
        float coreAlpha = alpha * warningPulse * (0.62F + charge * 0.34F);
        float halfWidth = DeniaEnergyWallEntity.WIDTH * 0.5F;
        float revealStart = 1.0F - reveal;
        for (int segment = 0; segment < WALL_SEGMENTS; segment++) {
            float fraction0 = segment / (float) WALL_SEGMENTS;
            float fraction1 = (segment + 1) / (float) WALL_SEGMENTS;
            if (fraction1 <= revealStart) {
                continue;
            }
            fraction0 = Math.max(fraction0, revealStart);
            float x0 = Mth.lerp(fraction0, -halfWidth, halfWidth);
            float x1 = Mth.lerp(fraction1, -halfWidth, halfWidth);
            float z0 = curveZ(x0) - 0.06F;
            float z1 = curveZ(x1) - 0.06F;
            lightGroundGlow(consumer, pose, x0, z0, x1, z1, 0.042F,
                    0.88F + charge * 0.28F, 0.90F, 0.97F, 1.0F, glowAlpha);
            lightGroundSolid(consumer, pose, x0, z0, x1, z1, 0.047F,
                    0.075F + charge * 0.035F, 1.0F, 1.0F, 1.0F, coreAlpha);
        }
    }

    private static void renderScarExplosion(PoseStack.Pose pose, VertexConsumer consumer,
                                            float wallAge, float alpha) {
        float burst = laserBurstPulse(wallAge);
        if (burst <= 0.001F || alpha <= 0.001F) {
            return;
        }
        float halfWidth = DeniaEnergyWallEntity.WIDTH * 0.5F;
        for (int segment = 0; segment < WALL_SEGMENTS; segment++) {
            float fraction0 = segment / (float) WALL_SEGMENTS;
            float fraction1 = (segment + 1) / (float) WALL_SEGMENTS;
            float x0 = Mth.lerp(fraction0, -halfWidth, halfWidth);
            float x1 = Mth.lerp(fraction1, -halfWidth, halfWidth);
            float z0 = curveZ(x0) - 0.075F;
            float z1 = curveZ(x1) - 0.075F;

            lightGroundGlow(consumer, pose, x0, z0, x1, z1, 0.052F,
                    2.15F, 1.0F, 1.0F, 1.0F, alpha * burst * 0.78F);
            lightGroundSolid(consumer, pose, x0, z0, x1, z1, 0.058F,
                    0.28F, 1.0F, 1.0F, 1.0F, alpha * burst);
            lightRibbonQuad(consumer, pose, x0, z0, x1, z1, 0.02F,
                    3.7F + burst * 1.7F, 1.0F, 1.0F, 1.0F,
                    alpha * burst * 0.40F);
            lightRibbonQuad(consumer, pose, x0, z0 - 0.018F, x1, z1 - 0.018F, 0.04F,
                    1.35F + burst * 0.65F, 1.0F, 1.0F, 1.0F,
                    alpha * burst * 0.92F);
        }

        for (int beam = 0; beam < 18; beam++) {
            float fraction = (beam + 0.5F) / 18.0F;
            float x = Mth.lerp(fraction, -halfWidth, halfWidth);
            float seed = hash01(beam * 97 + 41);
            float height = 1.9F + seed * 4.8F;
            float z = curveZ(x) - 0.11F;
            float width = 0.10F + seed * 0.09F;
            renderBeam(consumer, pose, x, z, height, width * 4.6F,
                    1.0F, 1.0F, 1.0F, alpha * burst * 0.20F);
            renderBeam(consumer, pose, x, z - 0.012F, height, width * 2.0F,
                    1.0F, 1.0F, 1.0F, alpha * burst * 0.54F);
            renderBeam(consumer, pose, x, z - 0.024F, height * 0.88F, width * 0.52F,
                    1.0F, 1.0F, 1.0F, alpha * burst);
        }
    }

    private static void lightGroundGlow(VertexConsumer consumer, PoseStack.Pose pose,
                                        float x0, float z0, float x1, float z1, float y,
                                        float halfDepth, float red, float green, float blue, float alpha) {
        particleVertex(consumer, pose, x0, y, z0 - halfDepth, 0.0F, 1.0F,
                red, green, blue, 0.0F);
        particleVertex(consumer, pose, x0, y, z0, 0.0F, 0.5F,
                red, green, blue, alpha);
        particleVertex(consumer, pose, x1, y, z1, 1.0F, 0.5F,
                red, green, blue, alpha);
        particleVertex(consumer, pose, x1, y, z1 - halfDepth, 1.0F, 1.0F,
                red, green, blue, 0.0F);

        particleVertex(consumer, pose, x0, y, z0, 0.0F, 0.5F,
                red, green, blue, alpha);
        particleVertex(consumer, pose, x0, y, z0 + halfDepth, 0.0F, 0.0F,
                red, green, blue, 0.0F);
        particleVertex(consumer, pose, x1, y, z1 + halfDepth, 1.0F, 0.0F,
                red, green, blue, 0.0F);
        particleVertex(consumer, pose, x1, y, z1, 1.0F, 0.5F,
                red, green, blue, alpha);
    }

    private static void lightGroundSolid(VertexConsumer consumer, PoseStack.Pose pose,
                                         float x0, float z0, float x1, float z1, float y,
                                         float halfDepth, float red, float green, float blue, float alpha) {
        particleVertex(consumer, pose, x0, y, z0 - halfDepth, 0.0F, 1.0F,
                red, green, blue, alpha);
        particleVertex(consumer, pose, x0, y, z0 + halfDepth, 0.0F, 0.0F,
                red, green, blue, alpha);
        particleVertex(consumer, pose, x1, y, z1 + halfDepth, 1.0F, 0.0F,
                red, green, blue, alpha);
        particleVertex(consumer, pose, x1, y, z1 - halfDepth, 1.0F, 1.0F,
                red, green, blue, alpha);
    }

    private static void renderImpactGroundWave(PoseStack.Pose pose, VertexConsumer consumer,
                                               float age, float alpha) {
        float impact = impactEnvelope(age);
        if (impact <= 0.001F) {
            return;
        }
        float expansion = easeOutCubic(Mth.clamp(age / 8.0F, 0.0F, 1.0F));
        float halfDepth = Mth.lerp(expansion, 0.32F, 2.55F);
        float halfWidth = DeniaEnergyWallEntity.WIDTH * 0.5F;
        for (int segment = 0; segment < WALL_SEGMENTS; segment++) {
            float fraction0 = segment / (float) WALL_SEGMENTS;
            float fraction1 = (segment + 1) / (float) WALL_SEGMENTS;
            float x0 = Mth.lerp(fraction0, -halfWidth, halfWidth);
            float x1 = Mth.lerp(fraction1, -halfWidth, halfWidth);
            float z0 = curveZ(x0);
            float z1 = curveZ(x1);
            lightGroundStrip(consumer, pose, x0, z0, x1, z1, 0.034F,
                    0.0F, halfDepth, 0.30F, 0.22F, 1.0F, alpha * impact * 0.13F);
            lightGroundStrip(consumer, pose, x0, z0, x1, z1, 0.039F,
                    -halfDepth * 0.72F, 0.12F + impact * 0.10F,
                    0.88F, 0.56F, 1.0F, alpha * impact * 0.52F);
            lightGroundStrip(consumer, pose, x0, z0, x1, z1, 0.038F,
                    halfDepth * 0.72F, 0.10F + impact * 0.08F,
                    0.20F, 0.82F, 1.0F, alpha * impact * 0.42F);
        }
    }

    private static void renderTravelingPulses(PoseStack.Pose pose, VertexConsumer consumer,
                                              float age, float visibleHeight, float alpha,
                                              float openingFlash) {
        if (visibleHeight <= 0.4F || alpha <= 0.001F) {
            return;
        }
        for (int track = 0; track < 4; track++) {
            float center = fract(age * (0.017F + track * 0.0025F) + track * 0.29F);
            if ((track & 1) != 0) {
                center = 1.0F - center;
            }
            float y = visibleHeight * (0.20F + track * 0.19F);
            float red = (track & 1) == 0 ? 0.32F : 1.0F;
            float green = (track & 1) == 0 ? 0.86F : 0.34F;
            float blue = 1.0F;
            renderPulseBand(pose, consumer, center, y, 0.24F, 0.17F,
                    red, green, blue, alpha * (0.16F + openingFlash * 0.10F), -0.10F);
            renderPulseBand(pose, consumer, center, y, 0.095F, 0.105F,
                    Mth.lerp(0.62F, red, 1.0F), Mth.lerp(0.62F, green, 1.0F), 1.0F,
                    alpha * (0.58F + openingFlash * 0.18F), -0.122F);
        }
    }

    private static void renderPulseBand(PoseStack.Pose pose, VertexConsumer consumer,
                                        float center, float y, float halfHeight, float halfTravelWidth,
                                        float red, float green, float blue, float alpha, float zOffset) {
        float halfWidth = DeniaEnergyWallEntity.WIDTH * 0.5F;
        for (int segment = 0; segment < WALL_SEGMENTS; segment++) {
            float fraction0 = segment / (float) WALL_SEGMENTS;
            float fraction1 = (segment + 1) / (float) WALL_SEGMENTS;
            float intensity0 = pulseIntensity(fraction0, center, halfTravelWidth);
            float intensity1 = pulseIntensity(fraction1, center, halfTravelWidth);
            if (intensity0 <= 0.001F && intensity1 <= 0.001F) {
                continue;
            }
            float x0 = Mth.lerp(fraction0, -halfWidth, halfWidth);
            float x1 = Mth.lerp(fraction1, -halfWidth, halfWidth);
            float z0 = curveZ(x0) + zOffset;
            float z1 = curveZ(x1) + zOffset;
            particleVertex(consumer, pose, x0, y - halfHeight, z0, 0.0F, 1.0F,
                    red, green, blue, alpha * intensity0);
            particleVertex(consumer, pose, x1, y - halfHeight, z1, 1.0F, 1.0F,
                    red, green, blue, alpha * intensity1);
            particleVertex(consumer, pose, x1, y + halfHeight, z1, 1.0F, 0.0F,
                    red, green, blue, alpha * intensity1);
            particleVertex(consumer, pose, x0, y + halfHeight, z0, 0.0F, 0.0F,
                    red, green, blue, alpha * intensity0);
        }
    }

    private static void renderHorizontalMotes(PoseStack.Pose pose, VertexConsumer consumer,
                                              float age, float visibleHeight, float alpha) {
        if (visibleHeight <= 0.6F || alpha <= 0.001F) {
            return;
        }
        float halfWidth = DeniaEnergyWallEntity.WIDTH * 0.5F;
        for (int mote = 0; mote < MOTE_COUNT; mote++) {
            float seed = hash01(mote * 71 + 29);
            float speed = 0.0038F + hash01(mote * 31 + 7) * 0.0065F;
            float fraction = fract(seed + age * speed);
            if ((mote & 1) != 0) {
                fraction = 1.0F - fraction;
            }
            float x = Mth.lerp(fraction, -halfWidth, halfWidth);
            float y = Mth.lerp(hash01(mote * 53 + 11), 0.38F, Math.max(0.40F, visibleHeight - 0.24F));
            float pulse = Mth.sin(age * 0.22F + mote * 1.91F) * 0.5F + 0.5F;
            float size = 0.035F + hash01(mote * 19 + 5) * 0.075F;
            float z = curveZ(x) - 0.145F;
            float moteAlpha = alpha * (0.10F + pulse * pulse * 0.54F);
            float red = mote % 3 == 0 ? 1.0F : 0.40F;
            float green = mote % 3 == 0 ? 0.46F : 0.84F;
            renderMote(consumer, pose, x, y, z, size, red, green, 1.0F, moteAlpha);
        }
    }

    private static void renderMote(VertexConsumer consumer, PoseStack.Pose pose,
                                   float x, float y, float z, float size,
                                   float red, float green, float blue, float alpha) {
        particleVertex(consumer, pose, x - size, y, z, 0.0F, 0.5F,
                red, green, blue, 0.0F);
        particleVertex(consumer, pose, x, y - size, z, 0.5F, 1.0F,
                red, green, blue, alpha);
        particleVertex(consumer, pose, x + size, y, z, 1.0F, 0.5F,
                red, green, blue, 0.0F);
        particleVertex(consumer, pose, x, y + size, z, 0.5F, 0.0F,
                red, green, blue, alpha);
    }

    private static void renderLuminousBase(PoseStack.Pose pose, VertexConsumer consumer,
                                           float visibleHeight, float alpha, float openingFlash) {
        if (visibleHeight <= 0.01F || alpha <= 0.001F) {
            return;
        }
        float halfWidth = DeniaEnergyWallEntity.WIDTH * 0.5F;
        for (int segment = 0; segment < WALL_SEGMENTS; segment++) {
            float fraction0 = segment / (float) WALL_SEGMENTS;
            float fraction1 = (segment + 1) / (float) WALL_SEGMENTS;
            float x0 = Mth.lerp(fraction0, -halfWidth, halfWidth);
            float x1 = Mth.lerp(fraction1, -halfWidth, halfWidth);
            float z0 = curveZ(x0) - 0.095F;
            float z1 = curveZ(x1) - 0.095F;
            lightRibbonQuad(consumer, pose, x0, z0, x1, z1, 0.02F,
                    0.74F + openingFlash * 0.34F, 0.48F, 0.38F, 1.0F,
                    alpha * (0.16F + openingFlash * 0.14F));
            lightRibbonQuad(consumer, pose, x0, z0 - 0.018F, x1, z1 - 0.018F, 0.06F,
                    0.27F + openingFlash * 0.10F, 0.82F, 0.92F, 1.0F,
                    alpha * (0.62F + openingFlash * 0.24F));
        }
    }

    private static void lightRibbonQuad(VertexConsumer consumer, PoseStack.Pose pose,
                                        float x0, float z0, float x1, float z1,
                                        float y0, float y1,
                                        float red, float green, float blue, float alpha) {
        particleVertex(consumer, pose, x0, y0, z0, 0.0F, 1.0F, red, green, blue, alpha);
        particleVertex(consumer, pose, x1, y0, z1, 1.0F, 1.0F, red, green, blue, alpha);
        particleVertex(consumer, pose, x1, y1, z1, 1.0F, 0.0F, red, green, blue, 0.0F);
        particleVertex(consumer, pose, x0, y1, z0, 0.0F, 0.0F, red, green, blue, 0.0F);
    }

    private static void lightGroundStrip(VertexConsumer consumer, PoseStack.Pose pose,
                                         float x0, float z0, float x1, float z1, float y,
                                         float centerOffset, float halfDepth,
                                         float red, float green, float blue, float alpha) {
        particleVertex(consumer, pose, x0, y, z0 + centerOffset - halfDepth, 0.0F, 1.0F,
                red, green, blue, 0.0F);
        particleVertex(consumer, pose, x0, y, z0 + centerOffset + halfDepth, 0.0F, 0.0F,
                red, green, blue, alpha);
        particleVertex(consumer, pose, x1, y, z1 + centerOffset + halfDepth, 1.0F, 0.0F,
                red, green, blue, alpha);
        particleVertex(consumer, pose, x1, y, z1 + centerOffset - halfDepth, 1.0F, 1.0F,
                red, green, blue, 0.0F);
    }

    private static void renderGroundScar(PoseStack.Pose pose, VertexConsumer consumer,
                                         float reveal, float alpha, float charge,
                                         float openingFlash) {
        if (reveal <= 0.001F || alpha <= 0.001F) {
            return;
        }
        float halfWidth = DeniaEnergyWallEntity.WIDTH * 0.5F;
        float revealStart = 1.0F - reveal;
        for (int segment = 0; segment < WALL_SEGMENTS; segment++) {
            float fraction0 = segment / (float) WALL_SEGMENTS;
            float fraction1 = (segment + 1) / (float) WALL_SEGMENTS;
            if (fraction1 <= revealStart) {
                continue;
            }
            fraction0 = Math.max(fraction0, revealStart);
            float x0 = Mth.lerp(fraction0, -halfWidth, halfWidth);
            float x1 = Mth.lerp(fraction1, -halfWidth, halfWidth);
            float z0 = curveZ(x0);
            float z1 = curveZ(x1);

            groundStrip(consumer, pose, x0, z0, x1, z1, 0.011F,
                    0.0F, 0.82F + openingFlash * 0.22F,
                    0.018F, 0.004F, 0.052F, alpha * 0.82F);
            groundStrip(consumer, pose, x0, z0, x1, z1, 0.016F,
                    0.0F, 0.61F + charge * 0.12F + openingFlash * 0.17F,
                    0.78F, 0.90F, 1.0F,
                    alpha * (0.32F + charge * 0.28F + openingFlash * 0.18F));
            groundStrip(consumer, pose, x0, z0, x1, z1, 0.021F,
                    0.0F, 0.37F + openingFlash * 0.08F,
                    0.025F, 0.005F, 0.075F, alpha * 0.90F);
            groundStrip(consumer, pose, x0, z0, x1, z1, 0.026F,
                    -0.47F, 0.11F + openingFlash * 0.035F,
                    1.0F, 1.0F, 1.0F,
                    alpha * (0.62F + charge * 0.28F + openingFlash * 0.20F));
            groundStrip(consumer, pose, x0, z0, x1, z1, 0.025F,
                    0.47F, 0.10F + openingFlash * 0.03F,
                    0.82F, 0.94F, 1.0F,
                    alpha * (0.54F + charge * 0.26F + openingFlash * 0.18F));
        }
    }

    private static void groundStrip(VertexConsumer consumer, PoseStack.Pose pose,
                                    float x0, float z0, float x1, float z1, float y,
                                    float centerOffset, float halfDepth,
                                    float red, float green, float blue, float alpha) {
        groundVertex(consumer, pose, x0, y, z0 + centerOffset - halfDepth, 0.0F, 1.0F,
                red, green, blue, alpha);
        groundVertex(consumer, pose, x0, y, z0 + centerOffset + halfDepth, 0.0F, 0.0F,
                red, green, blue, alpha);
        groundVertex(consumer, pose, x1, y, z1 + centerOffset + halfDepth, 1.0F, 0.0F,
                red, green, blue, alpha);
        groundVertex(consumer, pose, x1, y, z1 + centerOffset - halfDepth, 1.0F, 1.0F,
                red, green, blue, alpha);
    }

    private static void renderBaseRibbon(PoseStack.Pose pose, VertexConsumer consumer,
                                         float visibleHeight, float alpha, float openingFlash) {
        if (visibleHeight <= 0.01F) {
            return;
        }
        float halfWidth = DeniaEnergyWallEntity.WIDTH * 0.5F;
        float outerAlpha = alpha * (0.34F + openingFlash * 0.30F);
        float coreAlpha = alpha * (0.78F + openingFlash * 0.22F);
        for (int segment = 0; segment < WALL_SEGMENTS; segment++) {
            float fraction0 = segment / (float) WALL_SEGMENTS;
            float fraction1 = (segment + 1) / (float) WALL_SEGMENTS;
            float x0 = Mth.lerp(fraction0, -halfWidth, halfWidth);
            float x1 = Mth.lerp(fraction1, -halfWidth, halfWidth);
            float z0 = curveZ(x0) - 0.07F;
            float z1 = curveZ(x1) - 0.07F;

            ribbonQuad(consumer, pose, x0, z0, x1, z1, 0.02F, 0.56F + openingFlash * 0.22F,
                    0.46F, 0.36F, 1.0F, outerAlpha);
            ribbonQuad(consumer, pose, x0, z0 - 0.018F, x1, z1 - 0.018F, 0.07F, 0.24F,
                    0.76F, 0.90F, 1.0F, coreAlpha);
        }
    }

    private static void ribbonQuad(VertexConsumer consumer, PoseStack.Pose pose,
                                   float x0, float z0, float x1, float z1,
                                   float y0, float y1,
                                   float red, float green, float blue, float alpha) {
        curtainVertex(consumer, pose, x0, y0, z0, 0.0F, 1.0F, red, green, blue, alpha);
        curtainVertex(consumer, pose, x1, y0, z1, 1.0F, 1.0F, red, green, blue, alpha);
        curtainVertex(consumer, pose, x1, y1, z1, 1.0F, 0.0F, red, green, blue, alpha);
        curtainVertex(consumer, pose, x0, y1, z0, 0.0F, 0.0F, red, green, blue, alpha);
    }

    private static void curtainVertex(VertexConsumer consumer, PoseStack.Pose pose,
                                      float x, float y, float z, float u, float v,
                                      float red, float green, float blue, float alpha) {
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        consumer.vertex(matrix, x, y, z)
                .color(red, green, blue, Mth.clamp(alpha, 0.0F, 1.0F))
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 0.0F, 1.0F)
                .endVertex();
    }

    private static void groundVertex(VertexConsumer consumer, PoseStack.Pose pose,
                                     float x, float y, float z, float u, float v,
                                     float red, float green, float blue, float alpha) {
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        consumer.vertex(matrix, x, y, z)
                .color(red, green, blue, Mth.clamp(alpha, 0.0F, 1.0F))
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    private static void particleVertex(VertexConsumer consumer, PoseStack.Pose pose,
                                       float x, float y, float z, float u, float v,
                                       float red, float green, float blue, float alpha) {
        consumer.vertex(pose.pose(), x, y, z)
                .color(red, green, blue, Mth.clamp(alpha, 0.0F, 1.0F))
                .uv(u, v)
                .uv2(LightTexture.FULL_BRIGHT)
                .endVertex();
    }

    private static float curveZ(float x) {
        float normalized = x / (DeniaEnergyWallEntity.WIDTH * 0.5F);
        return normalized * normalized * DeniaEnergyWallEntity.CURVE_DEPTH;
    }

    private static float curtainWave(float fraction, float age, float phase, float amplitude) {
        float primary = Mth.sin(fraction * Mth.TWO_PI * 2.4F - age * 0.20F + phase);
        float secondary = Mth.sin(fraction * Mth.TWO_PI * 5.2F + age * 0.11F + phase * 0.63F);
        return (primary * 0.68F + secondary * 0.32F) * amplitude;
    }

    private static float curtainDensity(float fraction, float age, float phase) {
        float broad = Mth.sin(fraction * Mth.TWO_PI * 1.65F - age * 0.095F + phase) * 0.5F + 0.5F;
        float fine = Mth.sin(fraction * Mth.TWO_PI * 4.7F + age * 0.065F + phase * 0.41F) * 0.5F + 0.5F;
        return 0.08F + broad * broad * (0.56F + fine * 0.36F);
    }

    private static float pulseIntensity(float fraction, float center, float halfWidth) {
        float distance = Math.abs(fraction - center);
        float value = 1.0F - Mth.clamp(distance / halfWidth, 0.0F, 1.0F);
        return value * value * (3.0F - 2.0F * value);
    }

    private static float fract(float value) {
        return value - Mth.floor(value);
    }

    private static float impactEnvelope(float age) {
        float attack = smoothstep(0.0F, 0.8F, age);
        float decay = 1.0F - smoothstep(1.5F, 10.0F, age);
        return attack * decay;
    }

    private static float laserBurstPulse(float wallAge) {
        if (wallAge < 0.0F || wallAge >= 6.0F) {
            return 0.0F;
        }
        float progress = Mth.clamp(wallAge / 6.0F, 0.0F, 1.0F);
        return Mth.sin(progress * Mth.PI);
    }

    private static float fadeOutAlpha(float age) {
        return 1.0F - smoothstep(FADE_OUT_START, DeniaEnergyWallEntity.LIFETIME_TICKS, age);
    }

    private static float easeOutCubic(float value) {
        float inverse = 1.0F - value;
        return 1.0F - inverse * inverse * inverse;
    }

    private static float easeOutBack(float value) {
        float shifted = value - 1.0F;
        return 1.0F + 2.70158F * shifted * shifted * shifted
                + 1.70158F * shifted * shifted;
    }

    private static float smoothstep(float edge0, float edge1, float value) {
        float t = Mth.clamp((value - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static float hash01(int value) {
        int hash = value;
        hash ^= hash << 13;
        hash ^= hash >>> 17;
        hash ^= hash << 5;
        return (hash & 0x7FFFFFFF) / (float) Integer.MAX_VALUE;
    }

    @Override
    public ResourceLocation getTextureLocation(DeniaEnergyWallEntity entity) {
        return CURTAIN_TEXTURE;
    }
}
