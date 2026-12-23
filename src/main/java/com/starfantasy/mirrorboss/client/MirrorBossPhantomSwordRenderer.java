package com.starfantasy.mirrorboss.client;

import com.starfantasy.library.vfx.client.blade.PhantomSwordGeometry;
import com.starfantasy.library.vfx.client.blade.PhantomSwordMeshRenderer;
import com.starfantasy.library.vfx.client.blade.SwordEffectRenderTypes;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossPhantomSwordEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class MirrorBossPhantomSwordRenderer extends EntityRenderer<MirrorBossPhantomSwordEntity> {
    private final PhantomSwordMeshRenderer meshRenderer = new PhantomSwordMeshRenderer();

    public MirrorBossPhantomSwordRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0;
    }

    @Override
    public void render(MirrorBossPhantomSwordEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        int growTicks = entity.getStandbyGrowTicks();
        float grow = growTicks <= 0 ? 1.0F : Mth.clamp((entity.tickCount + partialTick) / growTicks, 0.0F, 1.0F);
        float scale = Math.max(0.1F, entity.getVisualScale()) * grow;
        float renderAlpha = entity.getRenderAlpha(partialTick);
        if (scale <= .0001F || renderAlpha <= .001F) return;
        poseStack.pushPose();
        net.minecraft.world.phys.Vec3 attachedOffset = entity.attachedRenderOffset(partialTick);
        poseStack.translate(attachedOffset.x, attachedOffset.y, attachedOffset.z);
        PhantomSwordGeometry.applyTransform(poseStack.last().pose(), entity.renderYaw(partialTick),
                entity.renderPitch(partialTick), entity.getRoll(), scale);
        boolean near = entity.getPosition(partialTick).add(attachedOffset)
                .distanceToSqr(this.entityRenderDispatcher.camera.getPosition()) < 32 * 32;
        this.meshRenderer.render(buffer.getBuffer(SwordEffectRenderTypes.phantomSwordMesh(PhantomSwordMeshRenderer.TEXTURE)),
                poseStack.last().pose(), entity.getColor(), renderAlpha, near,
                entity.getRenderTrailStrength(partialTick), entity.tickCount + partialTick);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorBossPhantomSwordEntity entity) {
        return PhantomSwordMeshRenderer.TEXTURE;
    }
}
