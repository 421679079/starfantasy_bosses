package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.library.vfx.client.afterimage.StarFantasyAfterimageClient;
import com.starfantasy.library.vfx.client.afterimage.TintedMultiBufferSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class DeniaRenderer extends GeoEntityRenderer<DeniaEntity> {
    private static final float SCALE = 0.65F;
    private static final float FIXED_LONG_HAND_SCALE = 1.0F;
    private static final String ROOT_BONE = "Root";
    private final DeniaModel deniaModel;
    private final DeniaLongHandAttachmentRenderer longHandRenderer;
    private final DeniaAfterimageRenderer afterimageRenderer;
    private final DeniaArenaBoundaryRenderer arenaBoundaryRenderer;

    public DeniaRenderer(EntityRendererProvider.Context context) {
        super(context, new DeniaModel());
        this.deniaModel = (DeniaModel) this.getGeoModel();
        this.longHandRenderer = new DeniaLongHandAttachmentRenderer();
        this.afterimageRenderer = new DeniaAfterimageRenderer(context);
        this.arenaBoundaryRenderer = new DeniaArenaBoundaryRenderer();
        this.addRenderLayer(new DeniaHaloGlowLayer<>(this));
        this.addRenderLayer(new DeniaBubbleLayer<>(this));
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(DeniaEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        if (isIconPreview(entity)) {
            this.renderScaled(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
            return;
        }
        this.arenaBoundaryRenderer.render(entity, partialTick, poseStack, buffer);
        if (entity.isInvisible() || entity.isAltarSummonHidden()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        float scaleRoll = DeniaScaleClientState.rollOffset(
                minecraft.level, minecraft.player, partialTick,
                minecraft.gameRenderer.getMainCamera().getYRot());
        poseStack.pushPose();
        DeniaScaleClientState.applyCameraAlignedRoll(
                poseStack, minecraft.gameRenderer.getMainCamera(), scaleRoll);
        if (entity.shouldUseExactRenderYaw()) {
            float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
            poseStack.mulPose(Axis.YP.rotationDegrees(
                    Mth.wrapDegrees(bodyYaw - entity.exactRenderYaw())));
        }
        float renderYaw = entity.isLongHandFullScale()
                ? Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())
                : entityYaw;
        this.renderScaled(entity, renderYaw, partialTick, poseStack, buffer, packedLight);
        this.renderFixedLongHand(entity, partialTick, poseStack, buffer, packedLight);
        this.afterimageRenderer.copyCurrentPoseFrom(this.deniaModel, entity);
        this.renderAfterimages(entity, partialTick, poseStack, buffer);
        DeniaDeathLight.render(entity, partialTick, poseStack, buffer);
        poseStack.popPose();
    }

    @Override
    public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer vertexConsumer,
                                  int packedLight, int packedOverlay,
                                  float red, float green, float blue, float alpha) {
        if (bone.getName().startsWith("ysmGlow_Halo") || "Bubble".equals(bone.getName())) return;
        super.renderCubesOfBone(poseStack, bone, vertexConsumer, packedLight, packedOverlay,
                red, green, blue, alpha);
    }

    @Override
    public void renderRecursively(PoseStack poseStack, DeniaEntity entity, GeoBone bone,
                                  RenderType renderType, MultiBufferSource buffer,
                                  VertexConsumer vertexConsumer, boolean isReRender, float partialTick,
                                  int packedLight, int packedOverlay,
                                  float red, float green, float blue, float alpha) {
        if (!isReRender && ROOT_BONE.equals(bone.getName())
                && entity.shouldRenderLongHand() && !entity.isLongHandFixed()) {
            poseStack.pushPose();
            if (entity.isLongHandFullScale()) {
                float compensation = 1.0F / SCALE;
                poseStack.scale(compensation, compensation, compensation);
            }
            if (entity.isLongHandDoubleScale()) {
                poseStack.scale(2.0F, 2.0F, 2.0F);
            }
            this.longHandRenderer.renderFor(entity, poseStack, buffer, packedLight);
            poseStack.popPose();
        }
        super.renderRecursively(poseStack, entity, bone, renderType, buffer, vertexConsumer, isReRender,
                partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    private void renderScaled(DeniaEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                              MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(SCALE, SCALE, SCALE);
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        poseStack.popPose();
    }

    private void renderFixedLongHand(DeniaEntity entity, float partialTick, PoseStack poseStack,
                                     MultiBufferSource buffer, int packedLight) {
        if (!entity.shouldRenderLongHand() || !entity.isLongHandFixed()) {
            return;
        }

        Vec3 currentRenderPosition = renderPosition(entity, partialTick);
        Vec3 offset = entity.fixedLongHandPosition().subtract(currentRenderPosition);
        float baseScale = entity.isOpeningSlamAnimation() ? SCALE : FIXED_LONG_HAND_SCALE;
        float scale = entity.isLongHandDoubleScale() ? baseScale * 2.0F : baseScale;
        poseStack.pushPose();
        poseStack.translate(offset.x, offset.y, offset.z);
        poseStack.scale(scale, scale, scale);
        this.applyRotations(entity, poseStack, entity.tickCount + partialTick,
                entity.fixedLongHandYaw(), partialTick);
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.fixedLongHandPitch()));
        this.longHandRenderer.renderFor(entity, poseStack, buffer, packedLight);
        poseStack.popPose();
    }

    @Override
    protected float getDeathMaxRotation(DeniaEntity entity) {
        return 0.0F;
    }

    private void renderAfterimages(DeniaEntity entity, float partialTick, PoseStack poseStack,
                                   MultiBufferSource buffer) {
        Vec3 currentRenderPosition = renderPosition(entity, partialTick);

        for (StarFantasyAfterimageClient.Afterimage afterimage : StarFantasyAfterimageClient.snapshotsFor(entity)) {
            float alpha = afterimage.alpha(partialTick);
            if (alpha <= 0.01F) {
                continue;
            }

            Vec3 offset = afterimage.position().subtract(currentRenderPosition);
            poseStack.pushPose();
            poseStack.translate(offset.x, offset.y, offset.z);
            MultiBufferSource tintedBuffer = new TintedMultiBufferSource(
                    buffer,
                    afterimage.red(),
                    afterimage.green(),
                    afterimage.blue(),
                    alpha
            );
            this.afterimageRenderer.renderAfterimage(
                    entity, afterimage.yaw(), partialTick, poseStack, tintedBuffer);
            poseStack.popPose();
        }
    }

    private static Vec3 renderPosition(DeniaEntity entity, float partialTick) {
        return new Vec3(
                Mth.lerp(partialTick, entity.xo, entity.getX()),
                Mth.lerp(partialTick, entity.yo, entity.getY()),
                Mth.lerp(partialTick, entity.zo, entity.getZ())
        );
    }

    static boolean isIconPreview(DeniaEntity entity) {
        return entity.level().isClientSide && entity.level().getEntity(entity.getId()) != entity;
    }
}
