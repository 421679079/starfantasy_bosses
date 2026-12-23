package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormTuning;
import com.starfantasy.bosses.entity.voidworm.VoidWormIdleMotion;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public final class VoidWormRenderer extends GeoEntityRenderer<VoidWormEntity> {
    private static final ResourceLocation GLOW = StarFantasyBossesMod.id("textures/entity/void_worm/xudan_emissive.png");
    public VoidWormRenderer(EntityRendererProvider.Context context) {
        super(context, new VoidWormModel());
        shadowRadius = 0;
        addRenderLayer(new GeoRenderLayer<VoidWormEntity>(this) {
            @Override public void render(PoseStack pose, VoidWormEntity entity, BakedGeoModel model, RenderType type,
                                         MultiBufferSource buffers, VertexConsumer consumer, float partialTick, int light, int overlay) {
                RenderType glow = RenderType.eyes(GLOW);
                getRenderer().reRender(model, pose, buffers, entity, glow, buffers.getBuffer(glow), partialTick,
                        0xF000F0, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            }
        });
    }
    @Override public void render(VoidWormEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (entity.isDying()) {
            if (!entity.emerged()) return;
            if (!entity.isHead() || entity.deathAge() < entity.headChargeStartTick())
            com.starfantasy.bosses.client.vfx.BossDeathLight.render(entity.deathAge(), entity.isHead() ? entity.headChargeStartTick() : entity.explosionTick(), partialTick,
                    pose, buffers, 0, entity.isHead() ? 1.5F : com.starfantasy.bosses.entity.voidworm.VoidWormTuning.BODY_DEATH_LIGHT_SCALE, 731L + entity.bodyIndex(),
                    new int[]{210,248,255}, new int[]{76,184,255}, new int[]{24,92,224}, new int[]{2,24,88},
                    entity.isHead() ? 1F : 0.5F);
        }
        if (entity.isCoreSegment()) {
            if (entity.isCoreCenter()) {
                VoidWormCoreRenderer.render(entity, partialTick, pose, buffers, entityRenderDispatcher.cameraOrientation(), light);
                return;
            }
            if (entity.isDying()) return;
            VoidWormEntity core = entity.coreAnchor();
            if (core != null) {
                float scale = core.coreScale(partialTick);
                if (scale > 0.95F) return;
            }
        }
        if (!entity.emerged()) return;
        pose.pushPose();
        var motion=VoidWormIdleMotion.sample(entity.isHead()?0:entity.bodyIndex(),entity.finalIdleAge(partialTick));
        double yawRadians=Math.toRadians(entity.renderYaw(partialTick));
        pose.translate(Math.cos(yawRadians)*motion.sideways(),motion.lift(),Math.sin(yawRadians)*motion.sideways());
        pose.scale(motion.scale(),motion.scale(),motion.scale());
        pose.scale(VoidWormTuning.MODEL_SCALE, VoidWormTuning.MODEL_SCALE, VoidWormTuning.MODEL_SCALE);
        super.render(entity, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }
    @Override protected void applyRotations(VoidWormEntity entity, PoseStack pose, float age, float yaw, float partialTick) {
        var motion=VoidWormIdleMotion.sample(entity.isHead()?0:entity.bodyIndex(),entity.finalIdleAge(partialTick));
        pose.mulPose(Axis.YP.rotationDegrees(180 - entity.renderYaw(partialTick)-motion.yaw()));
        pose.mulPose(Axis.XP.rotationDegrees(-entity.renderPitch(partialTick)));
    }
    @Override public boolean shouldShowName(VoidWormEntity entity) { return false; }
    @Override public int getPackedOverlay(VoidWormEntity entity, float whiteOverlayProgress) {
        return OverlayTexture.NO_OVERLAY;
    }
}
