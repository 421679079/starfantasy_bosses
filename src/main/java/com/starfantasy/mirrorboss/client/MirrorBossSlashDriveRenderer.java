package com.starfantasy.mirrorboss.client;

import com.starfantasy.library.vfx.client.blade.DriveRibbonGeometry;
import com.starfantasy.library.vfx.client.blade.DriveRibbonMeshRenderer;
import com.starfantasy.library.vfx.client.blade.SwordEffectRenderTypes;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossSlashDriveEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class MirrorBossSlashDriveRenderer extends EntityRenderer<MirrorBossSlashDriveEntity> {
    private final DriveRibbonMeshRenderer meshRenderer = new DriveRibbonMeshRenderer();

    public MirrorBossSlashDriveRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0;
    }

    @Override
    public void render(MirrorBossSlashDriveEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTick, lifetime = entity.getLifetime();
        if (DriveRibbonGeometry.opacity(age, lifetime) <= .001F) return;
        boolean near = entity.distanceToSqr(this.entityRenderDispatcher.camera.getPosition()) < 32 * 32;
        float phase = (entity.getId() * .618034F) % 1;
        poseStack.pushPose();
        DriveRibbonGeometry.applyTransform(poseStack.last().pose(),
                Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot()),
                Mth.lerp(partialTick, entity.xRotO, entity.getXRot()), entity.getRoll(), entity.getVisualScale());
        this.meshRenderer.render(buffer.getBuffer(SwordEffectRenderTypes.slashRibbon(DriveRibbonMeshRenderer.TEXTURE)),
                poseStack.last().pose(), entity.getColor(), near, age, lifetime, phase, 1, 1, age);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorBossSlashDriveEntity entity) { return DriveRibbonMeshRenderer.TEXTURE; }
}
