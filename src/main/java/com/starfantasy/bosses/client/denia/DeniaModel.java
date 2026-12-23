package com.starfantasy.bosses.client.denia;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public final class DeniaModel extends GeoModel<DeniaEntity> {
    @Override
    public void setCustomAnimations(DeniaEntity entity, long instanceId, AnimationState<DeniaEntity> state) {
        animateHalo(this, (entity.tickCount + state.getPartialTick()) / 20.0F);
    }

    static void animateHalo(GeoModel<?> model, float seconds) {
        model.getBone("ysmGlow_Halo").ifPresent(bone -> {
            bone.setScaleX(0.9F);
            bone.setScaleY(0.9F);
            bone.setScaleZ(0.9F);
        });
        model.getBone("ysmGlow_Halo2").ifPresent(bone -> bone.setRotY(
                bone.getInitialSnapshot().getRotY() - (seconds % 8.0F) * 45.0F * Mth.DEG_TO_RAD));
        model.getBone("ysmGlow_Halo_Black").ifPresent(bone -> {
            float pulse = 1.0F + Mth.sin(seconds * 1750.0F * Mth.DEG_TO_RAD) * 0.075F;
            bone.setScaleX(pulse);
            bone.setScaleY(pulse);
            bone.setScaleZ(pulse);
        });
        model.getBone("ysmGlow_Halo_I").ifPresent(bone -> {
            bone.setScaleX(0.25F);
            bone.setScaleY(3.5F + Mth.sin(seconds * 2500.0F * Mth.DEG_TO_RAD) * 2.0F);
        });
        model.getBone("ysmGlow_Halo_II").ifPresent(bone -> {
            bone.setScaleX(6.0F);
            bone.setScaleY(0.3F);
        });
    }

    @Override
    public ResourceLocation getModelResource(DeniaEntity entity) {
        return StarFantasyBossesMod.id("geo/entity/denia.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(DeniaEntity entity) {
        return StarFantasyBossesMod.id("textures/entity/denia.png");
    }

    @Override
    public ResourceLocation getAnimationResource(DeniaEntity entity) {
        return StarFantasyBossesMod.id("animations/entity/denia.animation.json");
    }
}
