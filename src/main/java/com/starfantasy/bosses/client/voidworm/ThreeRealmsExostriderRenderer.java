package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.ThreeRealmsExostriderEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.core.object.Color;

public final class ThreeRealmsExostriderRenderer extends GeoEntityRenderer<ThreeRealmsExostriderEntity> {
    public ThreeRealmsExostriderRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override public ResourceLocation getModelResource(ThreeRealmsExostriderEntity entity) { return StarFantasyBossesMod.id("geo/block/exostrider_upperbody.geo.json"); }
            @Override public ResourceLocation getTextureResource(ThreeRealmsExostriderEntity entity) { return StarFantasyBossesMod.id("textures/block/exostrider_upperbody.png"); }
            @Override public ResourceLocation getAnimationResource(ThreeRealmsExostriderEntity entity) { return StarFantasyBossesMod.id("animations/block/exostrider_upperbody.animation.json"); }
        });
        withScale(ThreeRealmsExostriderEntity.SCALE); shadowRadius = 0;
    }
    @Override public Vec3 getRenderOffset(ThreeRealmsExostriderEntity entity, float partialTick) {
        return new Vec3(0, ThreeRealmsExostriderEntity.RENDER_Y_OFFSET, 0);
    }
    @Override public RenderType getRenderType(ThreeRealmsExostriderEntity entity, ResourceLocation texture,
                                              MultiBufferSource buffers, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }
    @Override public Color getRenderColor(ThreeRealmsExostriderEntity entity, float partialTick, int packedLight) {
        return Color.ofRGBA(1F, 1F, 1F, entity.opacity(partialTick));
    }
    @Override
    protected void applyRotations(ThreeRealmsExostriderEntity entity, PoseStack poseStack, float age, float bodyYaw, float partialTick) {
        super.applyRotations(entity, poseStack, age, Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot()), partialTick);
    }
}
