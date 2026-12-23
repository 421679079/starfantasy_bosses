package com.starfantasy.bosses.client.denia;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

final class DeniaAfterimageModel extends GeoModel<DeniaEntity> {
    @Override
    public ResourceLocation getModelResource(DeniaEntity entity) {
        return StarFantasyBossesMod.id("geo/entity/denia_afterimage.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(DeniaEntity entity) {
        return StarFantasyBossesMod.id("textures/entity/denia_black_hole_starfield.png");
    }

    @Override
    public ResourceLocation getAnimationResource(DeniaEntity entity) {
        return StarFantasyBossesMod.id("animations/entity/denia.animation.json");
    }

    @Override
    public void handleAnimations(DeniaEntity entity, long instanceId, AnimationState<DeniaEntity> animationState) {
    }

    void copyCurrentPoseFrom(DeniaModel sourceModel, DeniaEntity entity) {
        BakedGeoModel source = sourceModel.getBakedModel(sourceModel.getModelResource(entity));
        BakedGeoModel target = this.getBakedModel(this.getModelResource(entity));
        for (GeoBone targetBone : target.topLevelBones()) {
            copyBonePose(source, targetBone);
        }
    }

    private static void copyBonePose(BakedGeoModel sourceModel, GeoBone targetBone) {
        sourceModel.getBone(targetBone.getName()).ifPresent(sourceBone -> {
            targetBone.setRotX(sourceBone.getRotX());
            targetBone.setRotY(sourceBone.getRotY());
            targetBone.setRotZ(sourceBone.getRotZ());
            targetBone.setPosX(sourceBone.getPosX());
            targetBone.setPosY(sourceBone.getPosY());
            targetBone.setPosZ(sourceBone.getPosZ());
            targetBone.setScaleX(sourceBone.getScaleX());
            targetBone.setScaleY(sourceBone.getScaleY());
            targetBone.setScaleZ(sourceBone.getScaleZ());
            targetBone.setHidden(sourceBone.isHidden());
            targetBone.setChildrenHidden(sourceBone.isHidingChildren());
        });
        for (GeoBone child : targetBone.getChildBones()) {
            copyBonePose(sourceModel, child);
        }
    }
}
