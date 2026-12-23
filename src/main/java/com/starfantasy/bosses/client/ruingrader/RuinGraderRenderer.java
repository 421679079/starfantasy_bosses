package com.starfantasy.bosses.client.ruingrader;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.client.halo.CreationTransferEffect;
import com.starfantasy.bosses.client.halo.TransferPlayerMesh;
import com.starfantasy.bosses.entity.ruingrader.GraderMove;
import com.starfantasy.bosses.entity.ruingrader.RuinGraderEntity;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.GeoBone;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class RuinGraderRenderer extends GeoEntityRenderer<RuinGraderEntity> {
    private final GraderEffects effects = new GraderEffects();
    private final TransferPlayerMesh assembly = new TransferPlayerMesh();

    public RuinGraderRenderer(EntityRendererProvider.Context context) {
        super(context, new RuinGraderModel());
        withScale(RuinGraderEntity.SCALE);
        this.shadowRadius = 1.4F * RuinGraderEntity.SCALE;
    }

    @Override
    public void render(RuinGraderEntity entity, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        if (entity.state() == RuinGraderEntity.State.MATERIALIZING && entity.isAlive() && !entity.isInvisible()) {
            float progress = net.minecraft.util.Mth.clamp((entity.stateAge() + partial) / RuinGraderEntity.MATERIALIZATION_TICKS, 0, 1);
            super.render(entity, yaw, partial, pose, assembly.capture(pose, buffers, false), light);
            float bottom = assembly.bottom(), top = assembly.top();
            if (assembly.usable()) {
                float cut = net.minecraft.util.Mth.lerp(progress, top + .02F, bottom - .02F);
                assembly.render(pose, buffers, cut, true, 1);
            } else if (progress >= .9F) {
                super.render(entity, yaw, partial, pose, buffers, light);
            }
            if (!StarFantasyShaderCompat.isRenderingShaderShadowPass()) {
                boolean distant = entity.distanceToSqr(entityRenderDispatcher.camera.getPosition()) > 32 * 32;
                CreationTransferEffect.renderAssembly(pose, buffers, progress, bottom, top - bottom, entity.getBbWidth() * .65F, distant);
            }
            return;
        }
        super.render(entity,yaw,partial,pose,buffers,light);
        if (entity.isAlive() && !entity.isInvisible() && !StarFantasyShaderCompat.isRenderingShaderShadowPass())
            effects.render(entity,pose,buffers,partial);
    }

    @Override
    public void renderRecursively(PoseStack pose, RuinGraderEntity entity, GeoBone bone, RenderType type,
            MultiBufferSource buffers, VertexConsumer vertices, boolean reRender, float partial, int light,
            int overlay, float red, float green, float blue, float alpha) {
        boolean correct = bone.getName().equals("Bip001") && entity.isAlive()
                && (entity.move().tracking() || entity.move()==GraderMove.STOMP);
        try (var adjustment = correct ? new GraderArticulation(getGeoModel(),entity,partial) : null) {
            super.renderRecursively(pose,entity,bone,type,buffers,vertices,reRender,partial,
                    light,overlay,red,green,blue,alpha);
        }
    }

    @Override
    public int getPackedOverlay(RuinGraderEntity entity, float whiteOverlayProgress) {
        return OverlayTexture.NO_OVERLAY;
    }

    @Override
    protected float getDeathMaxRotation(RuinGraderEntity entity) {
        return 0.0F;
    }
}
