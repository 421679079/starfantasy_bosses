package com.starfantasy.bosses.client.corruptedhero;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroSk4EchoEntity;
import com.starfantasy.library.vfx.client.afterimage.TintedMultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CorruptedHeroSk4EchoRenderer extends GeoEntityRenderer<CorruptedHeroSk4EchoEntity> {
    public CorruptedHeroSk4EchoRenderer(EntityRendererProvider.Context context) {
        super(context, new CorruptedHeroSk4EchoModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(CorruptedHeroSk4EchoEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float alpha = entity.renderAlpha(partialTick);
        if (alpha <= 0.01F) {
            return;
        }

        MultiBufferSource tintedBuffer = new TintedMultiBufferSource(buffer, 1.0F, 1.0F, 1.0F, alpha);
        float yaw = entity.syncedYaw();
        entity.setYRot(yaw);
        entity.yRotO = yaw;
        super.render(entity, yaw, partialTick, poseStack, tintedBuffer, packedLight);
        HeroAttackEffects.prepare(entity, "sk2", entity.level().getGameTime() - entity.tickCount,
                entity.isFourthPhase(), yaw, poseStack, partialTick);
    }

    @Override
    protected void applyRotations(CorruptedHeroSk4EchoEntity entity, PoseStack poseStack, float ageInTicks,
                                  float rotationYaw, float partialTick) {
        super.applyRotations(entity, poseStack, ageInTicks, entity.syncedYaw(), partialTick);
    }

    @Override
    protected float getDeathMaxRotation(CorruptedHeroSk4EchoEntity entity) {
        return 0.0F;
    }
}
