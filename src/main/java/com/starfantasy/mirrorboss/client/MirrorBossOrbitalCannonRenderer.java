package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.library.vfx.client.StarFantasyStarArrowVisualRenderer;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossOrbitalCannonEntity;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossOrbitalCannonTuning;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class MirrorBossOrbitalCannonRenderer extends EntityRenderer<MirrorBossOrbitalCannonEntity> {
    private static final float TAU = (float) (Math.PI * 2.0D);
    private static final ResourceLocation MAGIC_CIRCLE_TEXTURE =
            StarFantasyMirrorBossMod.id("textures/effect/orbital_magic_circle.png");
    private static final ResourceLocation BEAM_TEXTURE =
            StarFantasyMirrorBossMod.id("textures/effect/orbital_beam.png");
    private static final ResourceLocation GLOW_TEXTURE =
            StarFantasyMirrorBossMod.id("textures/effect/orbital_soft_glow.png");

    public MirrorBossOrbitalCannonRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MirrorBossOrbitalCannonEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        MirrorBossOrbitalCannonTuning.Snapshot tuning = MirrorBossOrbitalCannonTuning.current();
        Vec3 direction = entity.getBeamDirection();
        float age = entity.tickCount + partialTick;
        float deployProgress = Mth.clamp(age / Math.max(1.0F, tuning.deployTicks()), 0.0F, 1.0F);
        double groundDistance = Math.max(0.01D, entity.getGroundImpactDistance());
        int seed = entity.getVisualSeed();
        int sharedColor = age >= tuning.fireStartTick() ? tuning.colorBlue() : sharedAnimatedColor(age, tuning);
        float circleAlphaScale = age >= tuning.explosionStartTick()
                ? 1.0F - Mth.clamp((age - tuning.explosionStartTick()) / Math.max(1.0F, tuning.circleFadeTicks()),
                0.0F, 1.0F)
                : 1.0F;

        this.renderMagicCircles(poseStack, buffer, direction, sharedColor, age, deployProgress, circleAlphaScale,
                tuning);
        this.renderBeam(poseStack, buffer, direction, sharedColor, age, deployProgress, groundDistance, tuning);
        Vec3 cameraLocal = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .subtract(entity.getPosition(partialTick));
        this.renderReleaseBurstRings(poseStack, buffer, direction, sharedColor, age, groundDistance, cameraLocal,
                tuning);
        if (age >= tuning.deployTicks() && age < tuning.explosionStartTick()) {
            float coreScaleMultiplier = coreScaleMultiplier(age, tuning);
            float coreFade = coreFadeScale(age, tuning);
            this.renderLayeredCubeCore(poseStack, buffer, direction, seed, sharedColor, age, groundDistance,
                    coreScaleMultiplier, coreFade, tuning);
            this.renderStarArrowCore(poseStack, buffer, direction, seed, sharedColor, age, partialTick,
                    groundDistance, coreScaleMultiplier * coreFade, tuning);
            this.renderGatheringTrails(poseStack, buffer, direction, seed, sharedColor, age, partialTick, cameraLocal,
                    tuning);
        }
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private void renderMagicCircles(PoseStack poseStack, MultiBufferSource buffer, Vec3 direction, int sharedColor,
                                    float age, float deployProgress, float alphaScale,
                                    MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        if (alphaScale <= 0.01F) {
            return;
        }
        double[] distances = tuning.circleDistances();
        double[] scales = tuning.circleScales();
        int count = Math.min(distances.length, scales.length);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(MAGIC_CIRCLE_TEXTURE));
        Quaternionf beamRotation = rotationFromPositiveZ(direction);
        float rotationPerTick = (float) tuning.circleRotationDegreesPerSecond() / 20.0F;
        for (int i = 0; i < count; i++) {
            double size = scales[i] * deployProgress * circleScaleMultiplier(age, tuning);
            if (size <= 0.01D) {
                continue;
            }
            Vec3 local = direction.scale(distances[i] * deployProgress);
            float clockwiseSign = i % 2 == 0 ? -1.0F : 1.0F;
            float roll = clockwiseSign * age * rotationPerTick;
            poseStack.pushPose();
            poseStack.translate(local.x, local.y, local.z);
            poseStack.mulPose(beamRotation);
            poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
            renderQuad(consumer, poseStack.last(), (float) (size * tuning.glowScale()), sharedColor,
                    (float) (tuning.circleAlpha() * tuning.glowAlpha() * alphaScale));
            renderQuad(consumer, poseStack.last(), (float) size, sharedColor,
                    (float) (tuning.circleAlpha() * alphaScale));
            poseStack.popPose();
        }
    }

    private void renderBeam(PoseStack poseStack, MultiBufferSource buffer, Vec3 direction, int sharedColor,
                            float age, float deployProgress, double groundDistance,
                            MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        double length = beamLength(age, deployProgress, groundDistance, tuning);
        double radius = tuning.beamRadius() * deployProgress * beamRadiusMultiplier(age, tuning);
        float alphaScale = beamAlphaScale(age, tuning);
        if (length <= 0.01D || radius <= 0.001D) {
            return;
        }
        double startDistance = 0.0D;
        if (age >= tuning.explosionStartTick()) {
            float fade = Mth.clamp((age - tuning.explosionStartTick()) / Math.max(1.0F, tuning.beamFadeTicks()),
                    0.0F, 1.0F);
            startDistance = length * fade;
        }
        if (startDistance >= length - 0.01D || alphaScale <= 0.01F) {
            return;
        }
        Vec3 start = direction.scale(startDistance);
        Vec3 end = direction.scale(length);
        Vec3 right = perpendicularRight(direction);
        Vec3 up = right.cross(direction).normalize();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(BEAM_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        double glowRadius = radius * tuning.beamGlowRadiusMultiplier();
        float glowAlpha = (float) (tuning.beamAlpha() * tuning.glowAlpha() * alphaScale);
        renderTexturedStrip(consumer, pose, start, end, right.scale(glowRadius), sharedColor, glowAlpha);
        renderTexturedStrip(consumer, pose, start, end, up.scale(glowRadius), sharedColor, glowAlpha);
        renderTexturedStrip(consumer, pose, start, end, right.scale(radius), sharedColor,
                (float) (tuning.beamAlpha() * alphaScale));
        renderTexturedStrip(consumer, pose, start, end, up.scale(radius), sharedColor,
                (float) (tuning.beamAlpha() * alphaScale));
    }

    private void renderStarArrowCore(PoseStack poseStack, MultiBufferSource buffer, Vec3 direction, int seed,
                                     int sharedColor, float age, float partialTick,
                                     double groundDistance, float scaleMultiplier,
                                     MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        Vec3 local = direction.scale(coreDistance(age, groundDistance, tuning));
        float coreAge = Math.max(0.0F, age - tuning.deployTicks());
        float growth = Mth.clamp(coreAge / Math.max(1.0F, tuning.coreGrowthTicks()), 0.0F, 1.0F);
        float scale = Mth.lerp(growth, (float) tuning.coreStartScale(), (float) tuning.coreEndScale())
                * scaleMultiplier;
        if (scale <= 0.01F) {
            return;
        }
        StarFantasyStarArrowVisualRenderer.renderCenterStar(
                seed,
                Mth.floor(age),
                local,
                partialTick,
                Minecraft.getInstance().gameRenderer.getMainCamera(),
                poseStack,
                buffer,
                redFloat(sharedColor),
                greenFloat(sharedColor),
                blueFloat(sharedColor),
                scale,
                (float) tuning.coreRotationDegreesPerTick()
        );
    }

    private void renderLayeredCubeCore(PoseStack poseStack, MultiBufferSource buffer, Vec3 direction, int seed,
                                       int sharedColor, float age, double groundDistance, float scaleMultiplier,
                                       float fadeScale, MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        int layers = Math.max(0, tuning.coreCubeLayers());
        if (layers <= 0 || tuning.coreCubeAlpha() <= 0.0D || fadeScale <= 0.01F) {
            return;
        }
        Vec3 local = direction.scale(coreDistance(age, groundDistance, tuning));
        float coreAge = Math.max(0.0F, age - tuning.deployTicks());
        float growth = Mth.clamp(coreAge / Math.max(1.0F, tuning.coreGrowthTicks()), 0.0F, 1.0F);
        float baseScale = Mth.lerp(growth, (float) tuning.coreStartScale(), (float) tuning.coreEndScale())
                * scaleMultiplier * fadeScale;
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(GLOW_TEXTURE));
        for (int i = 0; i < layers; i++) {
            float layerScale = baseScale * (0.82F + i * 0.08F);
            float spin = age * (10.0F + i * 4.0F) + (seed & 0xFF) + i * 37.0F;
            float alpha = (float) tuning.coreCubeAlpha() * fadeScale / Math.max(1.0F, layers * 0.72F);
            poseStack.pushPose();
            poseStack.translate(local.x, local.y, local.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(spin));
            poseStack.mulPose(Axis.XP.rotationDegrees(spin * (0.63F + i * 0.04F)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(spin * (0.37F + i * 0.03F)));
            renderCube(consumer, poseStack.last(), layerScale, sharedColor, alpha);
            poseStack.popPose();
        }
    }

    private void renderGatheringTrails(PoseStack poseStack, MultiBufferSource buffer, Vec3 direction, int seed,
                                       int sharedColor, float age, float partialTick, Vec3 cameraLocal,
                                       MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        int chargeAge = Math.max(0, Mth.floor(age) - tuning.deployTicks());
        int lifetime = Math.max(1, tuning.trailLifetimeTicks());
        int firstSpawnTick = Math.max(0, chargeAge - lifetime);
        int lastSpawnTick = Math.min(chargeAge, tuning.chargeTicks());
        int particlesPerTick = Math.max(0, tuning.trailParticlesPerTick());
        if (particlesPerTick <= 0 || firstSpawnTick > lastSpawnTick) {
            return;
        }

        Vec3 center = direction.scale(tuning.beamLength());
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(BEAM_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        for (int spawnTick = firstSpawnTick; spawnTick <= lastSpawnTick; spawnTick++) {
            for (int i = 0; i < particlesPerTick; i++) {
                long particleSeed = mix(seed * 31L + spawnTick * 73856093L + i * 19349663L);
                double ageTicks = chargeAge - spawnTick + partialTick;
                double progress = Mth.clamp((float) (ageTicks / lifetime), 0.0F, 1.0F);
                double eased = 1.0D - Math.pow(1.0D - progress, 2.25D);
                double previousProgress = Math.max(0.0D, progress - 0.22D);
                double previousEased = 1.0D - Math.pow(1.0D - previousProgress, 2.25D);
                Vec3 start = center.add(randomUnit(particleSeed).scale(tuning.trailSpawnRadius()
                        * (0.45D + random01(particleSeed + 7L) * 0.65D)));
                Vec3 head = start.lerp(center, eased);
                Vec3 tail = start.lerp(center, previousEased);
                float alpha = (float) ((1.0D - progress) * tuning.trailAlpha());
                if (alpha <= 0.01F || head.distanceToSqr(tail) < 1.0E-5D) {
                    continue;
                }
                renderBillboardTrail(consumer, pose, tail, head, cameraLocal, tuning.trailWidth(), sharedColor, alpha);
            }
        }
    }

    private void renderReleaseBurstRings(PoseStack poseStack, MultiBufferSource buffer, Vec3 direction, int sharedColor,
                                         float age, double groundDistance, Vec3 cameraLocal,
                                         MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        float releaseAge = age - tuning.fireStartTick();
        int expandTicks = 30;
        int fadeStartTick = 25;
        int fadeEndTick = 30;
        if (releaseAge < 0.0F || releaseAge > fadeEndTick + 8) {
            return;
        }
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(GLOW_TEXTURE));
        Vec3 right = perpendicularRight(direction);
        Vec3 up = right.cross(direction);
        if (up.lengthSqr() < 1.0E-6D) {
            up = new Vec3(0.0D, 1.0D, 0.0D);
        } else {
            up = up.normalize();
        }

        PoseStack.Pose pose = poseStack.last();
        int particles = 60;
        int[] spawnTicks = {0, 2, 4, 6, 8};
        for (int spawnTick : spawnTicks) {
            float ringAge = releaseAge - spawnTick;
            if (ringAge < 0.0F || ringAge > fadeEndTick) {
                continue;
            }
            float moveProgress = easeOutCubic(Mth.clamp(ringAge / expandTicks, 0.0F, 1.0F));
            float fade = ringAge <= fadeStartTick
                    ? 1.0F
                    : 1.0F - Mth.clamp((ringAge - fadeStartTick) / (fadeEndTick - fadeStartTick), 0.0F, 1.0F);
            float ringRadius = (float) Mth.lerp(moveProgress, 1.2D, tuning.releaseRingSize());
            float alpha = (float) Math.min(1.0D, tuning.releaseRingAlpha() * 1.9D) * fade;
            if (alpha <= 0.01F || ringRadius <= 0.01F) {
                continue;
            }

            float beamProgress = smoothProgress(spawnTick, Math.max(1, tuning.releaseTicks()));
            double distance = Mth.lerp(beamProgress, tuning.beamLength(), groundDistance);
            Vec3 center = direction.scale(distance);
            for (int i = 0; i < particles; i++) {
                float angle = TAU * i / particles;
                Vec3 radial = right.scale(Mth.cos(angle)).add(up.scale(Mth.sin(angle)));
                Vec3 point = center.add(radial.scale(ringRadius));
                renderGlowParticleFacingCamera(consumer, pose, point, cameraLocal, 1.45F * fade, sharedColor, alpha);
            }
        }
    }

    private static void renderGlowParticleFacingCamera(VertexConsumer consumer, PoseStack.Pose pose, Vec3 center,
                                                       Vec3 cameraLocal, float size, int color, float alpha) {
        if (size <= 0.01F || alpha <= 0.01F) {
            return;
        }
        Vec3 toCamera = cameraLocal.subtract(center);
        if (toCamera.lengthSqr() < 1.0E-6D) {
            toCamera = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            toCamera = toCamera.normalize();
        }
        Vec3 worldUp = Math.abs(toCamera.y) > 0.96D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = worldUp.cross(toCamera);
        if (right.lengthSqr() < 1.0E-6D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }
        Vec3 up = toCamera.cross(right).normalize();
        Vec3 a = right.scale(size * 0.5D);
        Vec3 b = up.scale(size * 0.5D);
        putTexturedVertex(consumer, pose, center.subtract(a).subtract(b), 0.0F, 1.0F, color, alpha, toCamera);
        putTexturedVertex(consumer, pose, center.add(a).subtract(b), 1.0F, 1.0F, color, alpha, toCamera);
        putTexturedVertex(consumer, pose, center.add(a).add(b), 1.0F, 0.0F, color, alpha, toCamera);
        putTexturedVertex(consumer, pose, center.subtract(a).add(b), 0.0F, 0.0F, color, alpha, toCamera);
    }

    private static void renderQuad(VertexConsumer consumer, PoseStack.Pose pose, float size, int color, float alpha) {
        float half = size * 0.5F;
        putTexturedVertex(consumer, pose, -half, -half, 0.0F, 0.0F, 1.0F, color, alpha, 0.0F, 0.0F, 1.0F);
        putTexturedVertex(consumer, pose, half, -half, 0.0F, 1.0F, 1.0F, color, alpha, 0.0F, 0.0F, 1.0F);
        putTexturedVertex(consumer, pose, half, half, 0.0F, 1.0F, 0.0F, color, alpha, 0.0F, 0.0F, 1.0F);
        putTexturedVertex(consumer, pose, -half, half, 0.0F, 0.0F, 0.0F, color, alpha, 0.0F, 0.0F, 1.0F);
    }

    private static void renderCube(VertexConsumer consumer, PoseStack.Pose pose, float size, int color, float alpha) {
        float h = size * 0.5F;
        renderFace(consumer, pose, -h, -h, h, h, -h, h, h, h, h, -h, h, h, color, alpha, 0.0F, 0.0F, 1.0F);
        renderFace(consumer, pose, h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, color, alpha, 0.0F, 0.0F, -1.0F);
        renderFace(consumer, pose, h, -h, h, h, -h, -h, h, h, -h, h, h, h, color, alpha, 1.0F, 0.0F, 0.0F);
        renderFace(consumer, pose, -h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h, color, alpha, -1.0F, 0.0F, 0.0F);
        renderFace(consumer, pose, -h, h, h, h, h, h, h, h, -h, -h, h, -h, color, alpha, 0.0F, 1.0F, 0.0F);
        renderFace(consumer, pose, -h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, color, alpha, 0.0F, -1.0F, 0.0F);
    }

    private static void renderFace(VertexConsumer consumer, PoseStack.Pose pose,
                                   float x1, float y1, float z1,
                                   float x2, float y2, float z2,
                                   float x3, float y3, float z3,
                                   float x4, float y4, float z4,
                                   int color, float alpha,
                                   float nx, float ny, float nz) {
        putTexturedVertex(consumer, pose, x1, y1, z1, 0.0F, 1.0F, color, alpha, nx, ny, nz);
        putTexturedVertex(consumer, pose, x2, y2, z2, 1.0F, 1.0F, color, alpha, nx, ny, nz);
        putTexturedVertex(consumer, pose, x3, y3, z3, 1.0F, 0.0F, color, alpha, nx, ny, nz);
        putTexturedVertex(consumer, pose, x4, y4, z4, 0.0F, 0.0F, color, alpha, nx, ny, nz);
    }

    private static void renderTexturedStrip(VertexConsumer consumer, PoseStack.Pose pose, Vec3 start, Vec3 end,
                                            Vec3 side, int color, float alpha) {
        Vec3 a = start.subtract(side);
        Vec3 b = start.add(side);
        Vec3 c = end.add(side);
        Vec3 d = end.subtract(side);
        Vec3 normal = side.cross(end.subtract(start));
        if (normal.lengthSqr() < 1.0E-6D) {
            normal = new Vec3(0.0D, 1.0D, 0.0D);
        } else {
            normal = normal.normalize();
        }
        putTexturedVertex(consumer, pose, a, 0.0F, 1.0F, color, alpha, normal);
        putTexturedVertex(consumer, pose, b, 1.0F, 1.0F, color, alpha, normal);
        putTexturedVertex(consumer, pose, c, 1.0F, 0.0F, color, alpha, normal);
        putTexturedVertex(consumer, pose, d, 0.0F, 0.0F, color, alpha, normal);
    }

    private static void renderBillboardTrail(VertexConsumer consumer, PoseStack.Pose pose, Vec3 tail, Vec3 head,
                                             Vec3 cameraLocal, double width, int color, float alpha) {
        Vec3 line = head.subtract(tail);
        Vec3 mid = tail.add(head).scale(0.5D);
        Vec3 toCamera = cameraLocal.subtract(mid);
        Vec3 side = line.cross(toCamera);
        if (side.lengthSqr() < 1.0E-6D) {
            side = perpendicularRight(line.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : line.normalize());
        } else {
            side = side.normalize();
        }
        renderTexturedStrip(consumer, pose, tail, head, side.scale(width), color, alpha);
    }

    private static void putTexturedVertex(VertexConsumer consumer, PoseStack.Pose pose, Vec3 position,
                                          float u, float v, int color, float alpha, Vec3 normal) {
        putTexturedVertex(consumer, pose, (float) position.x, (float) position.y, (float) position.z, u, v,
                color, alpha, (float) normal.x, (float) normal.y, (float) normal.z);
    }

    private static void putTexturedVertex(VertexConsumer consumer, PoseStack.Pose pose,
                                          float x, float y, float z, float u, float v, int color, float alpha,
                                          float nx, float ny, float nz) {
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        consumer.vertex(matrix, x, y, z)
                .color(red(color), green(color), blue(color), Mth.clamp((int) (alpha * 255.0F), 0, 255))
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, nx, ny, nz)
                .endVertex();
    }

    private static Quaternionf rotationFromPositiveZ(Vec3 direction) {
        Vector3f from = new Vector3f(0.0F, 0.0F, 1.0F);
        Vector3f to = new Vector3f((float) direction.x, (float) direction.y, (float) direction.z);
        if (to.lengthSquared() < 1.0E-6F) {
            to.set(0.0F, -1.0F, 0.0F);
        } else {
            to.normalize();
        }
        return from.rotationTo(to, new Quaternionf());
    }

    private static Vec3 perpendicularRight(Vec3 direction) {
        Vec3 up = Math.abs(direction.y) > 0.92D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = direction.cross(up);
        return right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
    }

    private static Vec3 randomUnit(long seed) {
        double theta = random01(seed) * Math.PI * 2.0D;
        double z = random01(seed + 0x9E3779B97F4A7C15L) * 2.0D - 1.0D;
        double radius = Math.sqrt(Math.max(0.0D, 1.0D - z * z));
        return new Vec3(Math.cos(theta) * radius, z, Math.sin(theta) * radius);
    }

    private static double beamLength(float age, float deployProgress, double groundDistance,
                                     MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        if (age < tuning.fireStartTick()) {
            return tuning.beamLength() * deployProgress;
        }
        float releaseProgress = smoothProgress(age - tuning.fireStartTick(), Math.max(1, tuning.releaseTicks()));
        return Mth.lerp(releaseProgress, tuning.beamLength(), groundDistance);
    }

    private static double coreDistance(float age, double groundDistance, MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        if (age < tuning.fireStartTick()) {
            return tuning.beamLength();
        }
        float releaseProgress = smoothProgress(age - tuning.fireStartTick(), Math.max(1, tuning.releaseTicks()));
        return Mth.lerp(releaseProgress, tuning.beamLength(), groundDistance);
    }

    private static double beamRadiusMultiplier(float age, MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        if (age < tuning.fireStartTick()) {
            return 1.0D;
        }
        float releaseProgress = smoothProgress(age - tuning.fireStartTick(), Math.max(1, tuning.releaseTicks()));
        return Mth.lerp(releaseProgress, 1.0D, tuning.releaseBeamRadiusMultiplier());
    }

    private static double circleScaleMultiplier(float age, MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        if (age < tuning.fireStartTick()) {
            return 1.0D;
        }
        float releaseProgress = smoothProgress(age - tuning.fireStartTick(), Math.max(1, tuning.releaseTicks()));
        return Mth.lerp(releaseProgress, 1.0D, tuning.releaseCircleScaleMultiplier());
    }

    private static float beamAlphaScale(float age, MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        if (age < tuning.explosionStartTick()) {
            return 1.0F;
        }
        return 1.0F - Mth.clamp((age - tuning.explosionStartTick()) / Math.max(1.0F, tuning.beamFadeTicks()),
                0.0F, 1.0F);
    }

    private static float coreScaleMultiplier(float age, MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        if (age < tuning.fireStartTick()) {
            return 1.0F;
        }
        float releaseProgress = smoothProgress(age - tuning.fireStartTick(), Math.max(1, tuning.releaseTicks()));
        return Mth.lerp(releaseProgress, 1.0F, (float) tuning.releaseCoreScaleMultiplier());
    }

    private static float coreFadeScale(float age, MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        float fadeAge = age - tuning.fireStartTick() - tuning.releaseTicks();
        if (fadeAge <= 0.0F) {
            return 1.0F;
        }
        return 1.0F - Mth.clamp(fadeAge / 10.0F, 0.0F, 1.0F);
    }

    private static int sharedAnimatedColor(float age, MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        float colorAge = Math.max(0.0F, age - tuning.deployTicks());
        int pinkToYellow = Math.max(1, tuning.colorPinkToYellowTicks());
        int yellowToGreen = Math.max(1, tuning.colorYellowToGreenTicks());
        int greenToBlue = Math.max(1, tuning.colorGreenToBlueTicks());
        if (colorAge < pinkToYellow) {
            return lerpRgb(tuning.colorPink(), tuning.colorYellow(), smoothProgress(colorAge, pinkToYellow));
        }
        colorAge -= pinkToYellow;
        if (colorAge < yellowToGreen) {
            return lerpRgb(tuning.colorYellow(), tuning.colorGreen(), smoothProgress(colorAge, yellowToGreen));
        }
        colorAge -= yellowToGreen;
        if (colorAge < greenToBlue) {
            return lerpRgb(tuning.colorGreen(), tuning.colorBlue(), smoothProgress(colorAge, greenToBlue));
        }
        return tuning.colorBlue();
    }

    private static float smoothProgress(float age, int duration) {
        float progress = Mth.clamp(age / Math.max(1.0F, duration), 0.0F, 1.0F);
        return progress * progress * (3.0F - 2.0F * progress);
    }

    private static float easeOutCubic(float progress) {
        float inverse = 1.0F - Mth.clamp(progress, 0.0F, 1.0F);
        return 1.0F - inverse * inverse * inverse;
    }

    private static int lerpRgb(int from, int to, float progress) {
        int r = Mth.clamp(Math.round(Mth.lerp(progress, red(from), red(to))), 0, 255);
        int g = Mth.clamp(Math.round(Mth.lerp(progress, green(from), green(to))), 0, 255);
        int b = Mth.clamp(Math.round(Mth.lerp(progress, blue(from), blue(to))), 0, 255);
        return r << 16 | g << 8 | b;
    }

    private static float uv(float coordinate, float radius) {
        return coordinate / Math.max(0.01F, radius * 2.0F) + 0.5F;
    }

    private static double random01(long seed) {
        long mixed = mix(seed);
        return ((mixed >>> 11) & ((1L << 53) - 1)) * 0x1.0p-53;
    }

    private static long mix(long value) {
        long z = value + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static int red(int color) {
        return color >> 16 & 0xFF;
    }

    private static int green(int color) {
        return color >> 8 & 0xFF;
    }

    private static int blue(int color) {
        return color & 0xFF;
    }

    private static float redFloat(int color) {
        return red(color) / 255.0F;
    }

    private static float greenFloat(int color) {
        return green(color) / 255.0F;
    }

    private static float blueFloat(int color) {
        return blue(color) / 255.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorBossOrbitalCannonEntity entity) {
        return MAGIC_CIRCLE_TEXTURE;
    }

}
