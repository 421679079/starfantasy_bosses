package com.starfantasy.bosses.client.corruptedhero;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.library.vfx.client.afterimage.StarFantasyAfterimageClient;
import com.starfantasy.library.vfx.client.afterimage.TintedMultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CorruptedHeroRenderer extends GeoEntityRenderer<CorruptedHeroEntity> {
    private boolean renderingMainBody;
    private HeroAttackEffects.Frame attackFrame;

    void trackBlade(PoseStack pose) {
        if (attackFrame != null) attackFrame.trackBlade(pose);
    }

    public CorruptedHeroRenderer(EntityRendererProvider.Context context) {
        super(context, new CorruptedHeroModel());
        addRenderLayer(new CrownlessSpearFlame(this));
        this.shadowRadius = 0.7F;
    }

    @Override
    public void render(CorruptedHeroEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        this.renderAfterimages(entity, partialTick, poseStack, buffer, packedLight);
        float summonIntroAlpha = entity.summonIntroAlpha(partialTick);
        if (summonIntroAlpha <= 0.01F) {
            return;
        }

        MultiBufferSource mainBuffer = summonIntroAlpha < 0.99F
                ? new TintedMultiBufferSource(buffer, 1.0F, 1.0F, 1.0F, summonIntroAlpha)
                : buffer;
        attackFrame = HeroAttackEffects.prepare(entity, entity.getActiveAttackName(), entity.attackStartTime(),
                entity.isFourthPhase(), Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot), poseStack, partialTick);
        renderingMainBody = true;
        try {
            super.render(entity, entityYaw, partialTick, poseStack, mainBuffer, packedLight);
        } finally {
            renderingMainBody = false;
            attackFrame = null;
        }
        if (summonIntroAlpha >= 0.99F) {
            CorruptedHeroDeathLight.render(entity, partialTick, poseStack, buffer);
        }
    }

    boolean isRenderingMainBody() {
        return renderingMainBody;
    }

    @Override
    protected float getDeathMaxRotation(CorruptedHeroEntity entity) {
        return 0.0F;
    }

    private void renderAfterimages(CorruptedHeroEntity entity, float partialTick, PoseStack poseStack,
                                   MultiBufferSource buffer, int packedLight) {
        Vec3 currentRenderPosition = new Vec3(
                Mth.lerp(partialTick, entity.xo, entity.getX()),
                Mth.lerp(partialTick, entity.yo, entity.getY()),
                Mth.lerp(partialTick, entity.zo, entity.getZ())
        );

        float originalYRot = entity.getYRot();
        float originalYRotO = entity.yRotO;
        float originalBodyRot = entity.yBodyRot;
        float originalBodyRotO = entity.yBodyRotO;
        float originalHeadRot = entity.yHeadRot;
        float originalHeadRotO = entity.yHeadRotO;
        float originalXRot = entity.getXRot();
        float originalXRotO = entity.xRotO;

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
            this.applyAfterimageRotation(entity, afterimage);
            super.render(entity, afterimage.yaw(), partialTick, poseStack, tintedBuffer, packedLight);
            poseStack.popPose();
        }

        entity.setYRot(originalYRot);
        entity.yRotO = originalYRotO;
        entity.yBodyRot = originalBodyRot;
        entity.yBodyRotO = originalBodyRotO;
        entity.yHeadRot = originalHeadRot;
        entity.yHeadRotO = originalHeadRotO;
        entity.setXRot(originalXRot);
        entity.xRotO = originalXRotO;
    }

    private void applyAfterimageRotation(CorruptedHeroEntity entity, StarFantasyAfterimageClient.Afterimage afterimage) {
        entity.setYRot(afterimage.yaw());
        entity.yRotO = afterimage.yaw();
        entity.yBodyRot = afterimage.bodyYaw();
        entity.yBodyRotO = afterimage.bodyYaw();
        entity.yHeadRot = afterimage.headYaw();
        entity.yHeadRotO = afterimage.headYaw();
        entity.setXRot(afterimage.xRot());
        entity.xRotO = afterimage.xRot();
    }
}
