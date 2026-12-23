package com.starfantasy.bosses.client.denia;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaIllusionEntity;
import com.starfantasy.library.vfx.api.LongHandAttack;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.core.animation.AnimationState;

public final class DeniaIllusionModel extends GeoModel<DeniaIllusionEntity> {
    @Override
    public void setCustomAnimations(DeniaIllusionEntity entity, long instanceId, AnimationState<DeniaIllusionEntity> state) {
        if (entity.usesSlamAnimation()) DeniaModel.animateHalo(this, (entity.tickCount + state.getPartialTick()) / 20.0F);
    }

    @Override
    public ResourceLocation getModelResource(DeniaIllusionEntity entity) {
        return entity.usesSlamAnimation() ? StarFantasyBossesMod.id("geo/entity/denia.geo.json") : LongHandAttack.MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(DeniaIllusionEntity entity) {
        return entity.usesSlamAnimation() ? StarFantasyBossesMod.id("textures/entity/denia.png") : LongHandAttack.TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(DeniaIllusionEntity entity) {
        return entity.usesSlamAnimation() ? StarFantasyBossesMod.id("animations/entity/denia.animation.json") : LongHandAttack.ANIMATIONS;
    }
}
