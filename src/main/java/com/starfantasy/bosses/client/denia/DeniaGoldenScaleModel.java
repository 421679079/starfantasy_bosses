package com.starfantasy.bosses.client.denia;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaGoldenScaleEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class DeniaGoldenScaleModel extends GeoModel<DeniaGoldenScaleEntity> {
    @Override
    public ResourceLocation getModelResource(DeniaGoldenScaleEntity entity) {
        return StarFantasyBossesMod.id("geo/entity/golden_scale.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(DeniaGoldenScaleEntity entity) {
        return StarFantasyBossesMod.id("textures/entity/golden_scale.png");
    }

    @Override
    public ResourceLocation getAnimationResource(DeniaGoldenScaleEntity entity) {
        return StarFantasyBossesMod.id("animations/entity/golden_scale.animation.json");
    }
}
