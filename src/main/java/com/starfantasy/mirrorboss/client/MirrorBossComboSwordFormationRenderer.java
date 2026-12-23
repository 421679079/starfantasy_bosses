package com.starfantasy.mirrorboss.client;

import com.starfantasy.library.vfx.client.blade.DriveRibbonGeometry;
import com.starfantasy.library.vfx.client.blade.DriveRibbonMeshRenderer;
import com.starfantasy.library.vfx.client.blade.PhantomSwordGeometry;
import com.starfantasy.library.vfx.client.blade.PhantomSwordMeshRenderer;
import com.starfantasy.library.vfx.client.blade.SwordEffectRenderTypes;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.library.vfx.StarFantasyVfxTextures;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossComboSwordFormationEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class MirrorBossComboSwordFormationRenderer
        extends EntityRenderer<MirrorBossComboSwordFormationEntity> {
    private static final ResourceLocation ORBITAL_GLOW_TEXTURE = StarFantasyVfxTextures.HIGH_RANK_STAR;
    private final PhantomSwordMeshRenderer swordMeshRenderer = new PhantomSwordMeshRenderer();
    private final DriveRibbonMeshRenderer driveMeshRenderer = new DriveRibbonMeshRenderer();
    private static final int X_DRIVE_BLADE_COLOR = 0x0053FF;
    private static final int RING_EXPAND_TICKS = 30;
    private static final int RING_FADE_START_TICK = 25;
    private static final int RING_FADE_END_TICK = 30;
    private static final int RING_PARTICLE_COUNT = 40;
    private static final double RING_START_RADIUS = 1.2D;
    private static final double RING_MAX_RADIUS = 20.0D;
    private static final float RING_PARTICLE_SIZE = 3.0F;
    private static final float TAU = (float) (Math.PI * 2.0D);

    public MirrorBossComboSwordFormationRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MirrorBossComboSwordFormationEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Vec3 visualAnchorOffset = entity.visualAnchorRenderOffset(partialTick);
        poseStack.pushPose();
        poseStack.translate(visualAnchorOffset.x, visualAnchorOffset.y, visualAnchorOffset.z);
        boolean giantXDrive = entity.getFormationType() == MirrorBossComboSwordFormationEntity.TYPE_GIANT_X_DRIVE;
        VertexConsumer drives = giantXDrive ? buffer.getBuffer(
                SwordEffectRenderTypes.slashRibbon(DriveRibbonMeshRenderer.TEXTURE)) : null;
        VertexConsumer swords = giantXDrive ? null : buffer.getBuffer(
                SwordEffectRenderTypes.phantomSwordMesh(PhantomSwordMeshRenderer.TEXTURE));
        Vec3 cameraLocal = this.entityRenderDispatcher.camera.getPosition()
                .subtract(entity.getPosition(partialTick)).subtract(visualAnchorOffset);
        float actionAge = entity.tickCount + partialTick - entity.getActionStartTick();
        int state = entity.getFormationState();
        float trail = entity.getActionStartTick() >= 0
                && (state == MirrorBossComboSwordFormationEntity.STATE_LAUNCHED
                || state == MirrorBossComboSwordFormationEntity.STATE_DROPPING)
                ? Mth.clamp(actionAge, 0, 1) * Mth.clamp((entity.getActionTicks() + 2 - actionAge) / 2, 0, 1) : 0;
        int count = entity.getSwordCount();
        for (int index = 0; index < count; index++) {
            MirrorBossComboSwordFormationEntity.SwordRenderInfo info = entity.renderInfo(index, partialTick);
            if (giantXDrive) {
                float wake = DriveRibbonGeometry.motionWakeStrength(
                        state == MirrorBossComboSwordFormationEntity.STATE_DROPPING
                                && entity.getActionStartTick() >= 0, actionAge, entity.getActionTicks());
                this.renderXDriveBlade(info, poseStack, drives, wake, actionAge,
                        entity.tickCount + partialTick, (entity.getId() * .618034F + index * .5F) % 1);
            } else {
                this.renderSword(info, poseStack, swords, info.offset().distanceToSqr(cameraLocal) < 32 * 32,
                        trail, entity.tickCount + partialTick);
            }
        }
        if (giantXDrive) {
            this.renderXDriveTravelRings(entity, partialTick, poseStack, buffer);
        }
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private void renderSword(MirrorBossComboSwordFormationEntity.SwordRenderInfo info,
                             PoseStack poseStack,
                             VertexConsumer consumer, boolean near, float trail, float age) {
        if (info.alpha() <= 0.01F || info.scale() <= 0.001F) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(info.offset().x, info.offset().y, info.offset().z);
        PhantomSwordGeometry.applyTransform(poseStack.last().pose(), info.yaw(), info.pitch(), info.roll(),
                Math.max(.1F, info.scale()));
        poseStack.translate(0, 0, PhantomSwordGeometry.FORMATION_ANCHOR);
        this.swordMeshRenderer.render(consumer, poseStack.last().pose(), info.color(), info.alpha(), near, trail, age);
        poseStack.popPose();
    }

    private void renderXDriveBlade(MirrorBossComboSwordFormationEntity.SwordRenderInfo info,
                                   PoseStack poseStack,
                                   VertexConsumer consumer, float wake, float actionAge, float age, float phase) {
        if (info.alpha() <= 0.01F || info.scale() <= 0.001F) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(info.offset().x, info.offset().y, info.offset().z);
        DriveRibbonGeometry.applyGiantTransform(poseStack.last().pose(), info.yaw(), info.pitch(), info.roll(), info.scale());
        this.driveMeshRenderer.render(consumer, poseStack.last().pose(), X_DRIVE_BLADE_COLOR, true,
                age + 4, Float.MAX_VALUE, phase, info.alpha(), wake, Math.max(0, actionAge) * 2);
        poseStack.popPose();
    }

    private void renderXDriveTravelRings(MirrorBossComboSwordFormationEntity entity,
                                         float partialTick,
                                         PoseStack poseStack,
                                         MultiBufferSource buffer) {
        if (entity.getFormationState() != MirrorBossComboSwordFormationEntity.STATE_DROPPING
                || entity.getActionStartTick() < 0) {
            return;
        }
        float fallAge = entity.tickCount + partialTick - entity.getActionStartTick();
        if (fallAge < 0.0F || fallAge > entity.getActionTicks() + RING_FADE_END_TICK) {
            return;
        }

        Vec3 direction = entity.giantTravelDirection();
        Vec3 right = perpendicularRight(direction);
        Vec3 up = right.cross(direction);
        up = up.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : up.normalize();
        Vec3 cameraLocal = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .subtract(entity.getPosition(partialTick));
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(ORBITAL_GLOW_TEXTURE));
        int color = entity.renderInfo(0, partialTick).color();
        int lastSpawnTick = Math.min(entity.getActionTicks() - 1, Mth.floor(fallAge));
        for (int spawnTick = 0; spawnTick <= lastSpawnTick; spawnTick++) {
            float ringAge = fallAge - spawnTick;
            if (ringAge < 0.0F || ringAge > RING_FADE_END_TICK) {
                continue;
            }
            float moveProgress = easeOutCubic(Mth.clamp(ringAge / RING_EXPAND_TICKS, 0.0F, 1.0F));
            float fade = ringAge <= RING_FADE_START_TICK
                    ? 1.0F
                    : 1.0F - Mth.clamp((ringAge - RING_FADE_START_TICK)
                    / (RING_FADE_END_TICK - RING_FADE_START_TICK), 0.0F, 1.0F);
            float ringRadius = (float) Mth.lerp(moveProgress, RING_START_RADIUS, RING_MAX_RADIUS);
            Vec3 ringCenter = entity.giantTravelOffsetAt(spawnTick);
            float angleOffset = (float) Math.toRadians((entity.getId() * 137 + spawnTick * 47) % 360);
            for (int i = 0; i < RING_PARTICLE_COUNT; i++) {
                float angle = TAU * i / RING_PARTICLE_COUNT + angleOffset;
                Vec3 radial = right.scale(Mth.cos(angle)).add(up.scale(Mth.sin(angle)));
                Vec3 point = ringCenter.add(radial.scale(ringRadius));
                float rotation = (entity.getId() * 137 + spawnTick * 47 + i * 67) % 360;
                renderGlowParticleFacingCamera(consumer, pose, point, cameraLocal,
                        RING_PARTICLE_SIZE * fade, color, fade, rotation);
            }
        }
    }

    private static void renderGlowParticleFacingCamera(VertexConsumer consumer,
                                                       PoseStack.Pose pose,
                                                       Vec3 center,
                                                       Vec3 cameraLocal,
                                                       float size,
                                                       int color,
                                                       float alpha,
                                                       float rotationDegrees) {
        if (size <= 0.01F || alpha <= 0.01F) {
            return;
        }
        Vec3 toCamera = cameraLocal.subtract(center);
        toCamera = toCamera.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : toCamera.normalize();
        Vec3 worldUp = Math.abs(toCamera.y) > 0.96D
                ? new Vec3(1.0D, 0.0D, 0.0D)
                : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = worldUp.cross(toCamera);
        right = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        Vec3 up = toCamera.cross(right).normalize();
        Vec3 a = right.scale(size * 0.5F);
        Vec3 b = up.scale(size * 0.5F);
        double radians = Math.toRadians(rotationDegrees);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        Vec3 rotatedA = a.scale(cos).add(b.scale(sin));
        Vec3 rotatedB = a.scale(-sin).add(b.scale(cos));
        putTexturedVertex(consumer, pose, center.subtract(rotatedA).subtract(rotatedB),
                0.0F, 1.0F, color, alpha, toCamera);
        putTexturedVertex(consumer, pose, center.add(rotatedA).subtract(rotatedB),
                1.0F, 1.0F, color, alpha, toCamera);
        putTexturedVertex(consumer, pose, center.add(rotatedA).add(rotatedB),
                1.0F, 0.0F, color, alpha, toCamera);
        putTexturedVertex(consumer, pose, center.subtract(rotatedA).add(rotatedB),
                0.0F, 0.0F, color, alpha, toCamera);
    }

    private static void putTexturedVertex(VertexConsumer consumer,
                                          PoseStack.Pose pose,
                                          Vec3 position,
                                          float u,
                                          float v,
                                          int color,
                                          float alpha,
                                          Vec3 normal) {
        Matrix4f matrix = pose.pose();
        Matrix3f normalMatrix = pose.normal();
        consumer.vertex(matrix, (float) position.x, (float) position.y, (float) position.z)
                .color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF,
                        Mth.clamp(Math.round(alpha * 255.0F), 0, 255))
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normalMatrix, (float) normal.x, (float) normal.y, (float) normal.z)
                .endVertex();
    }

    private static Vec3 perpendicularRight(Vec3 direction) {
        Vec3 up = Math.abs(direction.y) > 0.92D
                ? new Vec3(1.0D, 0.0D, 0.0D)
                : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = direction.cross(up);
        return right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
    }

    private static float easeOutCubic(float progress) {
        float inverse = 1.0F - Mth.clamp(progress, 0.0F, 1.0F);
        return 1.0F - inverse * inverse * inverse;
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorBossComboSwordFormationEntity entity) {
        return entity.getFormationType() == MirrorBossComboSwordFormationEntity.TYPE_GIANT_X_DRIVE
                ? DriveRibbonMeshRenderer.TEXTURE : PhantomSwordMeshRenderer.TEXTURE;
    }
}
