package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.library.vfx.client.blade.SlashRibbonGeometry;
import com.starfantasy.library.vfx.client.blade.SlashRibbonMeshRenderer;
import com.starfantasy.library.vfx.client.blade.SwordEffectRenderTypes;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossSlashVisualEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class MirrorBossSlashVisualRenderer extends EntityRenderer<MirrorBossSlashVisualEntity> {
    private final SlashRibbonMeshRenderer meshRenderer = new SlashRibbonMeshRenderer();

    public MirrorBossSlashVisualRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(MirrorBossSlashVisualEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        float progress = Mth.clamp((entity.tickCount + partialTick) / MirrorBossSlashVisualEntity.LIFETIME, 0, 1);
        if (SlashRibbonGeometry.opacity(progress) <= 0.001F) return;
        boolean near = entity.distanceToSqr(this.entityRenderDispatcher.camera.getPosition()) <= 32.0D * 32.0D;
        poseStack.pushPose();
        SlashRibbonGeometry.applyTransform(poseStack.last().pose(), entity.getYRot(), entity.getRoll(),
                progress, entity.getScale());
        this.meshRenderer.render(buffers.getBuffer(SwordEffectRenderTypes.slashRibbon(SlashRibbonMeshRenderer.TEXTURE)),
                poseStack.last().pose(), entity.getColor(), near, progress);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorBossSlashVisualEntity entity) {
        return SlashRibbonMeshRenderer.TEXTURE;
    }
}
